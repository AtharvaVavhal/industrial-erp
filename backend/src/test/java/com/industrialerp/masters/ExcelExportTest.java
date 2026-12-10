package com.industrialerp.masters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.industrialerp.masters.dto.ExportTable;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.export.XlsxWorkbook;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Uses the configured local MySQL database; every fixture is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(CsrfByDefault.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class ExcelExportTest {
    private static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final Path OUTPUT = Path.of("target", "export-verification");
    private final String run = "ZZT-export-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @Test
    void exportsAllMatchingRecordsWithExactFieldsAndMappings() throws Exception {
        int category = lookup("category", "Category");
        int manufacturer = lookup("manufacturer", "Manufacturer");
        int type = lookup("customer_type", "Customer Type");
        int supplierType = lookup("supplier_type", "Supplier Type");
        int consignee = lookup("consignee", "Consignee");
        for (int n = 0; n < 105; n++) {
            String code = run + "-" + String.format("%03d", n);
            String name = n == 0 ? "=1+1" : "Export fixture " + n;
            jdbc.sql("""
                    insert into customer_master (cust_code, cust_name, mobile, pin_code, telephone,
                        remarks, customer_type_id, consignee_id, address1, email_id, gstin)
                    values (?, ?, '0001234567', '001234', '000123', '+SUM(1,1)', ?, ?, 'Pune & Mumbai <MH>', 'demo@example.com', '001GST')
                    """).param(code).param(name).param(type).param(consignee).update();
            jdbc.sql("""
                    insert into supplier_master (supp_code, supp_name, mobile, pin_code, telephone,
                        remarks, supp_type_id, address2, website)
                    values (?, ?, '0001234567', '001234', '000123', '@SUM(1,1)', ?, 'मराठी & 日本語', 'https://example.com')
                    """).param(code).param(name).param(supplierType).update();
            jdbc.sql("""
                    insert into item_master (item_code, item_name, purchase_cost, selling_price, gst_rate,
                        category_id, manufacturer_id, drawing_no, specification, material, raw_material)
                    values (?, ?, 999999999999999999.99, 1234.50, 18.00, ?, ?, '00007', '-1+1', 'Steel', 'Rod')
                    """).param(code).param(name).param(category).param(manufacturer).update();
            jdbc.sql("""
                    insert into item_customer_mapping (item_id, customer_id)
                    select i.id, p.id from item_master i join customer_master p on p.cust_code = i.item_code
                    where i.item_code = ?
                    """).param(code).update();
            jdbc.sql("""
                    insert into item_supplier_mapping (item_id, supplier_id)
                    select i.id, p.id from item_master i join supplier_master p on p.supp_code = i.item_code
                    where i.item_code = ?
                    """).param(code).update();
        }
        // Multiple mappings on the same item must survive; a partner name alone must not select an item.
        jdbc.sql("""
                insert into item_customer_mapping (item_id, customer_id)
                select i.id, p.id from item_master i join customer_master p on p.cust_code = ? where i.item_code = ?
                """).param(run + "-001").param(run + "-000").update();
        jdbc.sql("""
                insert into item_supplier_mapping (item_id, supplier_id)
                select i.id, p.id from item_master i join supplier_master p on p.supp_code = ? where i.item_code = ?
                """).param(run + "-001").param(run + "-000").update();

        for (String route : List.of("items", "customers", "suppliers")) {
            byte[] bytes = export(route, "  " + run.toUpperCase() + "  ");
            save(route + ".xlsx", bytes);
            Map<String, Document> book = unzip(bytes);
            Document sheet = book.get("xl/worksheets/sheet1.xml");
            assertThat(sheet.getElementsByTagName("row").getLength()).isEqualTo(106);
            assertThat(sheet.getElementsByTagName("f").getLength()).isZero();
            assertThat(sheet.getElementsByTagName("col").getLength()).isGreaterThan(20);
            assertThat(sheet.getElementsByTagName("pane").item(0).getAttributes().getNamedItem("state").getNodeValue()).isEqualTo("frozen");
            assertThat(cell(sheet, 2, route.equals("items") ? "Item Name" : route.equals("customers") ? "Customer Name" : "Supplier Name").getAttribute("t"))
                    .isEqualTo("inlineStr");
            if (route.equals("items")) {
                assertValue(sheet, 2, "Purchase Cost", "999999999999999999.99", "inlineStr");
                assertValue(sheet, 2, "Selling Price", "1234.50", "n");
                assertValue(sheet, 2, "GST Rate (%)", "18.00", "n");
                assertValue(sheet, 2, "Drawing No", "00007", "inlineStr");
                assertValue(sheet, 2, "Specification", "-1+1", "inlineStr");
                assertValue(sheet, 2, "Category", run + "-Category", "inlineStr");
                assertValue(sheet, 2, "Manufacturer", run + "-Manufacturer", "inlineStr");
                assertThat(book.get("xl/workbook.xml").getElementsByTagName("sheet").getLength()).isEqualTo(3);
                assertMappings(book.get("xl/worksheets/sheet2.xml"), "Customer Code");
                assertMappings(book.get("xl/worksheets/sheet3.xml"), "Supplier Code");
            } else {
                assertValue(sheet, 2, "Mobile", "0001234567", "inlineStr");
                assertValue(sheet, 2, "PIN Code", "001234", "inlineStr");
                assertValue(sheet, 2, "Telephone", "000123", "inlineStr");
                String label = route.equals("customers") ? "Customer" : "Supplier";
                assertValue(sheet, 2, label + " Type", run + "-" + label + " Type", "inlineStr");
                assertValue(sheet, 2, "Remarks", route.equals("customers") ? "+SUM(1,1)" : "@SUM(1,1)", "inlineStr");
                if (route.equals("customers")) assertValue(sheet, 2, "Consignee", run + "-Consignee", "inlineStr");
            }
            // Name search and empty result retain the same headers; pagination parameters do not truncate exports.
            Document one = unzip(export(route, "Export fixture 104")).get("xl/worksheets/sheet1.xml");
            assertThat(one.getElementsByTagName("row").getLength()).isEqualTo(2);
            byte[] empty = export(route, run + "%_\\' OR 1=1 --");
            save(route + "-empty.xlsx", empty);
            for (var entry : unzip(empty).entrySet()) {
                if (entry.getKey().startsWith("xl/worksheets/")) {
                    assertThat(entry.getValue().getElementsByTagName("row").getLength()).isEqualTo(1);
                }
            }
            Document all = unzip(export(route, "")).get("xl/worksheets/sheet1.xml");
            String table = route.equals("items") ? "item_master" : route.equals("customers") ? "customer_master" : "supplier_master";
            assertThat(all.getElementsByTagName("row").getLength() - 1)
                    .isEqualTo(jdbc.sql("select count(*) from " + table).query(Integer.class).single());
        }
        // The mapping query must filter by item code/name only, just as the master list does.
        jdbc.sql("update customer_master set cust_name = ? where cust_code = ?")
                .param(run + "-partner-only").param(run + "-000").update();
        Map<String, Document> partnerOnly = unzip(export("items", run + "-partner-only"));
        for (int n = 1; n <= 3; n++) assertThat(partnerOnly.get("xl/worksheets/sheet" + n + ".xml")
                .getElementsByTagName("row").getLength()).isEqualTo(1);
    }

    @Test
    void stringsCannotBecomeFormulasAndNumericCodesKeepZeros() throws Exception {
        var table = new ExportTable(List.of("Code", "Amount", "Unicode", "Formula-like text"), List.of(
                List.of("0000123", new BigDecimal("999999999999999999.99"), "मराठी & 日本語 < > \"", "=HYPERLINK(\"https://example.com\")"),
                List.of("1E10", new BigDecimal("0.10"), "line 1\nline 2\tend", "+1+1"),
                List.of("01-02", new BigDecimal("10000000000000.00"), "_x0041_", "\t=1+1"),
                List.of("000", new BigDecimal("1234.50"), "plain", "@SUM(1,1)")));
        byte[] bytes = XlsxWorkbook.write(List.of(new XlsxWorkbook.Sheet("Safety", table)));
        save("safety.xlsx", bytes);
        var book = unzip(bytes);
        var sheet = book.get("xl/worksheets/sheet1.xml");
        assertValue(sheet, 2, "Code", "0000123", "inlineStr");
        assertValue(sheet, 2, "Amount", "999999999999999999.99", "inlineStr");
        assertValue(sheet, 3, "Amount", "0.10", "n");
        assertValue(sheet, 4, "Amount", "10000000000000.00", "inlineStr");
        assertThat(sheet.getElementsByTagName("f").getLength()).isZero();
        assertThat(sheet.getElementsByTagName("hyperlink").getLength()).isZero();
        assertThat(book.get("xl/styles.xml").getElementsByTagName("b").getLength()).isEqualTo(1);
        assertThatThrownBy(() -> XlsxWorkbook.write(List.of(new XlsxWorkbook.Sheet("Too long",
                new ExportTable(List.of("Text"), List.of(List.of("x".repeat(32_768))))))))
                .isInstanceOf(BadRequestException.class);
    }

    private byte[] export(String route, String q) throws Exception {
        return mvc.perform(get("/api/" + route + "/export").param("q", q).param("page", "4").param("size", "1"))
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", MIME))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn().getResponse().getContentAsByteArray();
    }

    private int lookup(String table, String label) {
        jdbc.sql("insert into " + table + " (name) values (?)").param(run + "-" + label).update();
        return jdbc.sql("select id from " + table + " where name = ?").param(run + "-" + label).query(Integer.class).single();
    }

    private void assertMappings(Document sheet, String partner) {
        assertThat(sheet.getElementsByTagName("row").getLength()).isEqualTo(107);
        assertValue(sheet, 2, "Item Code", run + "-000", "inlineStr");
        assertValue(sheet, 2, partner, run + "-000", "inlineStr");
        assertValue(sheet, 3, "Item Code", run + "-000", "inlineStr");
        assertValue(sheet, 3, partner, run + "-001", "inlineStr");
        assertValue(sheet, 107, "Item Code", run + "-104", "inlineStr");
    }

    private static void save(String name, byte[] bytes) throws Exception {
        Files.createDirectories(OUTPUT);
        Files.write(OUTPUT.resolve(name), bytes);
    }

    private static Map<String, Document> unzip(byte[] bytes) throws Exception {
        var result = new LinkedHashMap<String, Document>();
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                result.put(entry.getName(), factory.newDocumentBuilder().parse(new ByteArrayInputStream(zip.readAllBytes())));
            }
        }
        return result;
    }

    private static Element cell(Document sheet, int row, String heading) {
        var headerCells = ((Element) sheet.getElementsByTagName("row").item(0)).getElementsByTagName("c");
        String ref = null;
        for (int i = 0; i < headerCells.getLength(); i++) {
            var cell = (Element) headerCells.item(i);
            if (cell.getTextContent().equals(heading)) ref = cell.getAttribute("r").replace("1", "") + row;
        }
        assertThat(ref).as("Column %s", heading).isNotNull();
        var cells = sheet.getElementsByTagName("c");
        for (int i = 0; i < cells.getLength(); i++) {
            var cell = (Element) cells.item(i);
            if (cell.getAttribute("r").equals(ref)) return cell;
        }
        throw new AssertionError("Missing cell " + ref);
    }

    private static void assertValue(Document sheet, int row, String heading, String value, String type) {
        Element cell = cell(sheet, row, heading);
        assertThat(cell.getTextContent()).as("%s row %d", heading, row).isEqualTo(value);
        assertThat(cell.getAttribute("t")).isEqualTo(type);
    }
}
