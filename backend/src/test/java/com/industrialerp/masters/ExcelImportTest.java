package com.industrialerp.masters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Uses the configured local MySQL database; fixtures are rolled back or removed. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(CsrfByDefault.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class ExcelImportTest {
    private final String run = "ZZT-imp-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @Test
    void importsItemsWithDropdownNamesAndMappings() throws Exception {
        int category = lookup("category", "name", run + "-Cat", null, null);
        lookup("sub_category", "name", run + "-Sub", "category_id", category);
        upload("customers", workbook(sheet("Customer Master",
                row("Customer Code", "Customer Name", "Mobile", "PIN Code", "Country", "State"),
                row(run + "-C1", "Customer one", "0001234567", 411001, "India", "maharashtra"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        upload("suppliers", workbook(sheet("Supplier Master",
                row("Supplier Code", "Supplier Name"), row(run + "-S1", "Supplier one"))))
                .andExpect(status().isOk());

        upload("items", workbook(
                sheet("Item Master",
                        row("ID", "Item Code", "Item Name", "Purchase Cost", "Selling Price", "Drawing No", "Sub Category"),
                        row(1, run + "-I1", "Item one", 4.1, "1234.50", "00007", run + "-Sub"),
                        row(null, run + "-I2", "Item two")),
                sheet("Customer Mappings", row("Item Code", "Customer Code"), row(run + "-I1", run + "-c1")),
                sheet("Supplier Mappings", row("Item Code", "Supplier Code"), row(run + "-I1", run + "-S1"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.customerMappings").value(1)).andExpect(jsonPath("$.supplierMappings").value(1));

        var item = jdbc.sql("select * from item_master where item_code = ?").param(run + "-I1").query().singleRow();
        assertThat(item.get("purchase_cost").toString()).isEqualTo("4.10");
        assertThat(item.get("selling_price").toString()).isEqualTo("1234.50");
        assertThat(item.get("drawing_no")).isEqualTo("00007");
        assertThat(item.get("category_id")).isEqualTo(category);
        var customer = jdbc.sql("select * from customer_master where cust_code = ?").param(run + "-C1")
                .query().singleRow();
        assertThat(customer.get("mobile")).isEqualTo("0001234567");
        assertThat(customer.get("pin_code")).isEqualTo("411001");
        assertThat(customer.get("state")).isEqualTo("Maharashtra");
        assertThat(customer.get("state_id")).isNotNull();
    }

    @Test
    void anExportedFileImportsAgainWithTheSameValues() throws Exception {
        int type = lookup("supplier_type", "name", run + "-Type", null, null);
        jdbc.sql("""
                insert into supplier_master (supp_code, supp_name, remarks, telephone, address1, supp_type_id)
                values (?, 'मराठी & <Co>', ?, '000123', '_x0041_ =1+1', ?)
                """).param(run + "-S").param("line one\nline two").param(type).update();
        byte[] exported = mvc.perform(get("/api/suppliers/export").param("q", run))
                .andReturn().getResponse().getContentAsByteArray();
        var before = supplier(run + "-S");
        jdbc.sql("delete from supplier_master where supp_code = ?").param(run + "-S").update();

        upload("suppliers", exported).andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));

        assertThat(supplier(run + "-S")).isEqualTo(before);
    }

    @Test
    void reportsEveryBadRowAndSavesNothing() throws Exception {
        upload("items", workbook(sheet("Item Master",
                row("Item Code", "Item Name", "GST Rate (%)", "Colour"),
                row(run + "-ok", "Good row"),
                row(run + "-bad", null, 101, "No such colour"),
                row(run + "-OK", "Same code", "18%"),
                row("DEMO-ITEM-001", "Existing"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['Item Master row 3']").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("Item Name"),
                        org.hamcrest.Matchers.containsString("GST Rate (%)"),
                        org.hamcrest.Matchers.containsString("No such colour"))))
                .andExpect(jsonPath("$.errors['Item Master row 4']").exists());
        assertThat(count("item_master", "item_code")).isZero();
    }

    @Test
    void refusesFilesItCannotReadCompletely() throws Exception {
        upload("items", workbook(sheet("Item Master", row("Item Code", "Item Name", "Weight"),
                row(run, "x", 1)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Weight")));
        upload("items", "not a workbook".getBytes()).andExpect(status().isBadRequest());
        upload("items", workbook(sheet("Item Master", row("Item Code", "Item Name"))))
                .andExpect(status().isBadRequest());
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            Sheet sheet = book.createSheet("Item Master");
            sheet.createRow(0).createCell(0).setCellValue("Item Code");
            sheet.createRow(1).createCell(0).setCellFormula("1+1");
            book.write(out);
            upload("items", out.toByteArray()).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("formula")));
        }
    }

    @Test
    void templateHasNoRowsSoImportAsksForSome() throws Exception {
        for (String master : List.of("items", "customers", "suppliers")) {
            byte[] template = mvc.perform(get("/api/" + master + "/import/template"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
            upload(master, template).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("no rows")));
        }
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewersCannotImport() throws Exception {
        upload("items", workbook(sheet("Item Master", row("Item Code", "Item Name"), row(run, "x"))))
                .andExpect(status().isForbidden());
    }

    /** The database treats e and é as the same code, which only shows while saving the second row. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void aFailureWhileSavingRollsBackEarlierRows() throws Exception {
        try {
            upload("customers", workbook(sheet("Customer Master", row("Customer Code", "Customer Name"),
                    row(run + "-e", "first"), row(run + "-é", "second"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors['Customer Master row 3']").exists());
            assertThat(count("customer_master", "cust_code")).isZero();
        } finally {
            jdbc.sql("delete from customer_master where cust_code like ?").param(run + "%").update();
        }
    }

    private long count(String table, String column) {
        return jdbc.sql("select count(*) from " + table + " where " + column + " like ?")
                .param(run + "%").query(Long.class).single();
    }

    private Object supplier(String code) {
        var row = jdbc.sql("select * from supplier_master where supp_code = ?").param(code).query().singleRow();
        row.keySet().removeAll(List.of("id", "system_entry_date", "version"));
        return row;
    }

    private int lookup(String table, String nameColumn, String name, String parentColumn, Integer parent) {
        if (parentColumn == null) {
            jdbc.sql("insert into " + table + " (" + nameColumn + ") values (?)").param(name).update();
        } else {
            jdbc.sql("insert into " + table + " (" + nameColumn + ", " + parentColumn + ") values (?, ?)")
                    .param(name).param(parent).update();
        }
        return jdbc.sql("select id from " + table + " where " + nameColumn + " = ?").param(name)
                .query(Integer.class).single();
    }

    private ResultActions upload(String master, byte[] bytes) throws Exception {
        return mvc.perform(multipart("/api/" + master + "/import")
                .file(new MockMultipartFile("file", "data.xlsx", null, new ByteArrayInputStream(bytes))));
    }

    private record Content(String name, Object[][] rows) { }

    private static Content sheet(String name, Object[]... rows) {
        return new Content(name, rows);
    }

    private static Object[] row(Object... cells) {
        return cells;
    }

    private static byte[] workbook(Content... sheets) throws IOException {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            for (Content content : sheets) {
                Sheet sheet = book.createSheet(content.name());
                for (int r = 0; r < content.rows().length; r++) {
                    Row row = sheet.createRow(r);
                    for (int c = 0; c < content.rows()[r].length; c++) {
                        Object value = content.rows()[r][c];
                        if (value instanceof Number number) row.createCell(c).setCellValue(number.doubleValue());
                        else if (value != null) row.createCell(c).setCellValue(value.toString());
                    }
                }
            }
            book.write(out);
            return out.toByteArray();
        }
    }
}
