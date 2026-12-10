package com.industrialerp.masters.export;

import com.industrialerp.masters.dto.ExportTable;
import com.industrialerp.masters.exception.BadRequestException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Minimal Office Open XML writer for plain master data. No formulas, macros or external links. */
public final class XlsxWorkbook {
    private static final String NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";

    public record Sheet(String name, ExportTable table) { }

    private XlsxWorkbook() { }

    public static byte[] write(List<Sheet> sheets) {
        try {
            var bytes = new ByteArrayOutputStream();
            try (var zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
                StringBuilder types = new StringBuilder(XML + """
                        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                        <Default Extension="xml" ContentType="application/xml"/>
                        <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                        <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                        """);
                StringBuilder workbook = new StringBuilder(XML + "<workbook xmlns=\"" + NS
                        + "\" xmlns:r=\"" + REL + "\"><sheets>");
                StringBuilder rels = new StringBuilder(XML
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
                for (int i = 0; i < sheets.size(); i++) {
                    int id = i + 1;
                    Sheet sheet = sheets.get(i);
                    workbook.append("<sheet name=\"").append(xml(sheet.name())).append("\" sheetId=\"")
                            .append(id).append("\" r:id=\"rId").append(id).append("\"/>");
                    rels.append("<Relationship Id=\"rId").append(id).append("\" Type=\"").append(REL)
                            .append("/worksheet\" Target=\"worksheets/sheet").append(id).append(".xml\"/>");
                    types.append("<Override PartName=\"/xl/worksheets/sheet").append(id)
                            .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                    entry(zip, "xl/worksheets/sheet" + id + ".xml", worksheet(sheet.table()));
                }
                rels.append("<Relationship Id=\"styles\" Type=\"").append(REL)
                        .append("/styles\" Target=\"styles.xml\"/></Relationships>");
                entry(zip, "[Content_Types].xml", types.append("</Types>").toString());
                entry(zip, "xl/workbook.xml", workbook.append("</sheets></workbook>").toString());
                entry(zip, "xl/_rels/workbook.xml.rels", rels.toString());
                entry(zip, "_rels/.rels", XML
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"" + REL
                        + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
                entry(zip, "xl/styles.xml", styles());
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not generate Excel export.", e);
        }
    }

    private static String worksheet(ExportTable table) {
        if (table.rows().size() >= 1_048_576) {
            throw new BadRequestException("Too many records for an Excel worksheet. Narrow your search and export again.");
        }
        int columns = table.headings().size();
        String range = "A1:" + column(columns - 1) + (table.rows().size() + 1);
        var xml = new StringBuilder(XML + "<worksheet xmlns=\"" + NS + "\"><dimension ref=\"" + range + "\"/>"
                + "<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\""
                + " activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><cols>");
        for (int c = 0; c < columns; c++) {
            int width = table.headings().get(c).length();
            for (List<Object> row : table.rows()) {
                if (row.get(c) != null) width = Math.max(width, row.get(c).toString().length());
            }
            xml.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1)
                    .append("\" width=\"").append(Math.min(50, Math.max(14, width + 2))).append("\" customWidth=\"1\"");
            // An empty sheet is a template: format its columns as text so Excel keeps leading zeros.
            xml.append(table.rows().isEmpty() ? " style=\"2\"/>" : "/>");
        }
        xml.append("</cols><sheetData>");
        row(xml, 1, table.headings(), true);
        for (int r = 0; r < table.rows().size(); r++) row(xml, r + 2, table.rows().get(r), false);
        return xml.append("</sheetData><autoFilter ref=\"").append(range).append("\"/></worksheet>").toString();
    }

    private static void row(StringBuilder xml, int index, List<?> values, boolean header) {
        xml.append("<row r=\"").append(index).append("\">");
        for (int c = 0; c < values.size(); c++) {
            Object value = values.get(c);
            if (value == null) continue;
            xml.append("<c r=\"").append(column(c)).append(index).append("\"");
            if (!header && value instanceof BigDecimal decimal && decimal.precision() <= 15) {
                xml.append(" t=\"n\" s=\"3\"><v>").append(decimal.toPlainString()).append("</v></c>");
            } else if (!header && (value instanceof Integer || value instanceof Long || value instanceof Short)) {
                xml.append(" t=\"n\"><v>").append(value).append("</v></c>");
            } else {
                // Excel numbers have only 15 digits of precision. Larger decimals must stay exact text.
                String text = value instanceof BigDecimal decimal ? decimal.toPlainString() : value.toString();
                if (text.length() > 32_767) {
                    throw new BadRequestException("A field exceeds Excel's text limit. Shorten it before exporting.");
                }
                // Explicit inline strings prevent =, +, -, @, tabs etc. from becoming formulas.
                xml.append(" t=\"inlineStr\" s=\"").append(header ? 1 : 2)
                        .append("\"><is><t xml:space=\"preserve\">").append(xml(text)).append("</t></is></c>");
            }
        }
        xml.append("</row>");
    }

    private static String column(int index) {
        var name = new StringBuilder();
        for (int n = index + 1; n > 0; n = (n - 1) / 26) name.append((char) ('A' + (n - 1) % 26));
        return name.reverse().toString();
    }

    private static String xml(String text) {
        // Protect literal OOXML escape sequences before encoding XML-forbidden control characters.
        String escaped = text.replaceAll("_x([0-9a-fA-F]{4})_", "_x005F_x$1_");
        var out = new StringBuilder();
        escaped.codePoints().forEach(cp -> {
            switch (cp) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\r' -> out.append("_x000D_");
                default -> {
                    if (cp < 32 && cp != '\n' && cp != '\t') out.append(String.format("_x%04X_", cp));
                    else if (cp == 0xFFFE || cp == 0xFFFF || cp >= 0xD800 && cp <= 0xDFFF) out.append('\uFFFD');
                    else out.appendCodePoint(cp);
                }
            }
        });
        return out.toString();
    }

    private static void entry(ZipOutputStream zip, String path, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String styles() {
        return XML + "<styleSheet xmlns=\"" + NS + "\">" + """
                <fonts count="2">
                  <font><sz val="11"/><name val="Calibri"/></font>
                  <font><b/><color rgb="FF171338"/><sz val="11"/><name val="Calibri"/></font>
                </fonts>
                <fills count="3"><fill><patternFill patternType="none"/></fill>
                  <fill><patternFill patternType="gray125"/></fill>
                  <fill><patternFill patternType="solid"><fgColor rgb="FFF1EEFE"/><bgColor indexed="64"/></patternFill></fill>
                </fills>
                <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                <cellXfs count="4">
                  <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                  <xf numFmtId="49" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
                  <xf numFmtId="49" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                  <xf numFmtId="4" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                </cellXfs>
                <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
                </styleSheet>
                """;
    }
}
