package com.industrialerp.masters.export;

import com.industrialerp.masters.exception.BadRequestException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Reads the first row of each sheet as headings and the other rows as records. Formulas are refused. */
public final class XlsxReader {

    public static final int MAX_ROWS = 2000;

    /** A filled cell. {@code number} is set only for numeric cells. */
    public record Value(String text, BigDecimal number) { }

    /** A non-blank row. {@code number} is the row number Excel shows; keys of {@code cells} are headings. */
    public record Record(int number, Map<String, Value> cells) { }

    public record Table(String name, List<String> headings, List<Record> rows) { }

    private XlsxReader() { }

    public static List<Table> read(InputStream in) {
        try (var workbook = new XSSFWorkbook(in)) {
            var tables = new ArrayList<Table>();
            for (Sheet sheet : workbook) {
                tables.add(table(sheet));
            }
            return tables;
        } catch (BadRequestException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            // POI reports damaged, encrypted and non-xlsx files with many different exception types.
            throw new BadRequestException("The file is not a readable Excel (.xlsx) workbook.");
        }
    }

    private static Table table(Sheet sheet) {
        var formatter = new DataFormatter(Locale.ROOT);
        var columns = new LinkedHashMap<Integer, String>();
        Row first = sheet.getRow(0);
        if (first != null) {
            for (Cell cell : first) {
                Value value = value(sheet, cell, formatter);
                if (value == null) continue;
                if (columns.containsValue(value.text())) {
                    throw new BadRequestException("Sheet '" + sheet.getSheetName() + "' has the column '"
                            + value.text() + "' twice.");
                }
                columns.put(cell.getColumnIndex(), value.text());
            }
        }
        var rows = new ArrayList<Record>();
        for (Row row : sheet) {
            if (row.getRowNum() == 0) continue;
            var cells = new LinkedHashMap<String, Value>();
            for (Cell cell : row) {
                Value value = value(sheet, cell, formatter);
                if (value == null) continue;
                String heading = columns.get(cell.getColumnIndex());
                if (heading == null) {
                    throw new BadRequestException("Cell " + cell.getAddress() + " on sheet '" + sheet.getSheetName()
                            + "' has a value but its column has no heading.");
                }
                cells.put(heading, value);
            }
            if (cells.isEmpty()) continue;
            if (rows.size() == MAX_ROWS) {
                throw new BadRequestException("Sheet '" + sheet.getSheetName() + "' has more than " + MAX_ROWS
                        + " rows. Split the file.");
            }
            rows.add(new Record(row.getRowNum() + 1, cells));
        }
        return new Table(sheet.getSheetName(), List.copyOf(columns.values()), rows);
    }

    private static Value value(Sheet sheet, Cell cell, DataFormatter formatter) {
        return switch (cell.getCellType()) {
            case BLANK -> null;
            case STRING -> {
                String text = cell.getStringCellValue().strip();
                yield text.isEmpty() ? null : new Value(text, null);
            }
            case NUMERIC -> {
                BigDecimal number = BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros();
                // A custom format such as 000000 is part of what the user sees, so keep it for text fields.
                String format = cell.getCellStyle().getDataFormatString();
                boolean plain = format == null || format.equals("General") || format.equals("@");
                yield new Value(plain ? number.toPlainString() : formatter.formatCellValue(cell).strip(), number);
            }
            case BOOLEAN -> new Value(String.valueOf(cell.getBooleanCellValue()).toUpperCase(Locale.ROOT), null);
            default -> throw new BadRequestException("Cell " + cell.getAddress() + " on sheet '" + sheet.getSheetName()
                    + (cell.getCellType() == CellType.FORMULA ? "' contains a formula. Paste it as a value."
                            : "' contains an Excel error."));
        };
    }
}
