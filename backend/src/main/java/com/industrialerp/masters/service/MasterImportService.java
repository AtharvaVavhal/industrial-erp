package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.CustomerRequest;
import com.industrialerp.masters.dto.ExportTable;
import com.industrialerp.masters.dto.ImportResult;
import com.industrialerp.masters.dto.ItemRequest;
import com.industrialerp.masters.dto.LookupResponse;
import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.dto.SupplierRequest;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.ImportException;
import com.industrialerp.masters.export.XlsxReader;
import com.industrialerp.masters.export.XlsxReader.Record;
import com.industrialerp.masters.export.XlsxReader.Table;
import com.industrialerp.masters.export.XlsxReader.Value;
import com.industrialerp.masters.export.XlsxWorkbook;
import com.industrialerp.masters.export.XlsxWorkbook.Sheet;
import com.industrialerp.masters.repository.LookupRepository;
import com.industrialerp.masters.repository.LookupType;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adds new masters from a workbook laid out like the export. Existing records are never changed.
 * The whole file is checked first, then saved in one transaction: all rows or none.
 */
@Service
public class MasterImportService {

    private static final int MAX_ERRORS = 50;

    /** One import column. {@code lookup} columns hold a dropdown name; the rest are copied to {@code property}. */
    private record Column(String heading, String property, boolean decimal, LookupType lookup, String idHeading) { }

    private record Layout(String sheet, Class<?> request, List<Column> columns) { }

    /** A checked row, ready to save. */
    private record Pending<T>(String where, T request) { }

    /** Headings in an exported file that the server assigns itself. */
    private static final Set<String> ASSIGNED = Set.of("ID", "System Entry Date");

    private static final Map<String, Layout> LAYOUTS = Map.of(
            "items", new Layout("Item Master", ItemRequest.class, List.of(
                    text("Item Code", "itemCode"), text("Item Name", "itemName"), text("Material", "material"),
                    text("Item Type", "itemType"), text("Item Sub Type", "itemSubType"),
                    lookup("Colour", "colourId", LookupType.COLOURS, "Colour ID"),
                    lookup("Unit (UOM)", "unitId", LookupType.UNITS, "Unit ID"),
                    text("HSN Code", "hsnCode"), decimal("GST Rate (%)", "gstRate"),
                    decimal("Purchase Cost", "purchaseCost"), decimal("Selling Price", "sellingPrice"),
                    lookup("User", "userId", LookupType.USERS, "User ID"),
                    lookup("Login Branch", "branchId", LookupType.BRANCHES, "Login Branch ID"),
                    text("Raw Material", "rawMaterial"), text("Drawing No", "drawingNo"),
                    text("Specification", "specification"),
                    lookup("Category", "categoryId", LookupType.CATEGORIES, "Category ID"),
                    lookup("Sub Category", "subCategoryId", LookupType.SUB_CATEGORIES, "Sub Category ID"),
                    lookup("Manufacturer", "manufacturerId", LookupType.MANUFACTURERS, "Manufacturer ID"))),
            "customers", new Layout("Customer Master", CustomerRequest.class, party("Customer", "cust",
                    lookup("Customer Type", "customerTypeId", LookupType.CUSTOMER_TYPES, "Customer Type ID"),
                    lookup("Consignee", "consigneeId", LookupType.CONSIGNEES, "Consignee ID"))),
            "suppliers", new Layout("Supplier Master", SupplierRequest.class, party("Supplier", "supp",
                    lookup("Supplier Type", "suppTypeId", LookupType.SUPPLIER_TYPES, "Supplier Type ID"))));

    private final ItemService items;
    private final CustomerService customers;
    private final SupplierService suppliers;
    private final LookupRepository lookups;
    private final Validator validator;
    private final JsonMapper json;
    private final EntityManager entityManager;

    MasterImportService(ItemService items, CustomerService customers, SupplierService suppliers,
            LookupRepository lookups, Validator validator, JsonMapper json, EntityManager entityManager) {
        this.items = items;
        this.customers = customers;
        this.suppliers = suppliers;
        this.lookups = lookups;
        this.validator = validator;
        this.json = json;
        this.entityManager = entityManager;
    }

    /** An empty workbook with the headings import understands. */
    public byte[] template(String route) {
        Layout layout = LAYOUTS.get(route);
        var sheets = new ArrayList<Sheet>();
        sheets.add(empty(layout.sheet(), layout.columns().stream().map(Column::heading).toList()));
        if (route.equals("items")) {
            sheets.add(empty("Customer Mappings", List.of("Item Code", "Customer Code")));
            sheets.add(empty("Supplier Mappings", List.of("Item Code", "Supplier Code")));
        }
        return XlsxWorkbook.write(sheets);
    }

    @Transactional
    public ImportResult run(String route, InputStream file) {
        Layout layout = LAYOUTS.get(route);
        List<Table> tables = XlsxReader.read(file);
        Table main = tables.stream().filter(t -> t.name().equalsIgnoreCase(layout.sheet())).findFirst()
                .orElse(tables.size() == 1 ? tables.get(0) : null);
        if (main == null) {
            throw new BadRequestException("The workbook needs a sheet named '" + layout.sheet() + "'.");
        }
        List<String> mappingSheets = route.equals("items")
                ? List.of("Customer Mappings", "Supplier Mappings") : List.of();
        for (Table table : tables) {
            if (table != main && !table.headings().isEmpty()
                    && mappingSheets.stream().noneMatch(table.name()::equalsIgnoreCase)) {
                throw new BadRequestException("Sheet '" + table.name() + "' is not imported here. Remove it.");
            }
        }
        if (main.rows().isEmpty()) {
            throw new BadRequestException("There are no rows to import on sheet '" + main.name() + "'.");
        }

        var errors = new Errors();
        return switch (route) {
            case "items" -> importItems(layout, main, tables, errors);
            case "customers" -> {
                var rows = this.<CustomerRequest>check(layout, main, "custCode", codes(customers.options()),
                        Map.of(), errors);
                yield new ImportResult(save(rows, customers::create, errors), 0, 0);
            }
            default -> {
                var rows = this.<SupplierRequest>check(layout, main, "suppCode", codes(suppliers.options()),
                        Map.of(), errors);
                yield new ImportResult(save(rows, suppliers::create, errors), 0, 0);
            }
        };
    }

    private ImportResult importItems(Layout layout, Table main, List<Table> tables, Errors errors) {
        Set<String> inFile = main.rows().stream().map(r -> r.cells().get("Item Code"))
                .filter(v -> v != null).map(v -> key(v.text())).collect(Collectors.toSet());
        var customerIds = mappings(tables, "Customer", customers.options(), inFile, errors);
        var supplierIds = mappings(tables, "Supplier", suppliers.options(), inFile, errors);
        Map<String, Map<String, List<Integer>>> extra = Map.of("customerIds", customerIds, "supplierIds", supplierIds);
        var rows = this.<ItemRequest>check(layout, main, "itemCode", codes(items.options()), extra, errors);
        int created = save(rows, items::create, errors);
        return new ImportResult(created, customerIds.values().stream().mapToInt(List::size).sum(),
                supplierIds.values().stream().mapToInt(List::size).sum());
    }

    /** Item code (lower case) to the partner ids listed for it on the mapping sheet. */
    private Map<String, List<Integer>> mappings(List<Table> tables, String partner, List<Option> options,
            Set<String> inFile, Errors errors) {
        String name = partner + " Mappings";
        String codeHeading = partner + " Code";
        Table table = tables.stream().filter(t -> t.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        var result = new HashMap<String, List<Integer>>();
        if (table == null || table.headings().isEmpty()) {
            return result;
        }
        // The export also writes these; they describe the two codes and are not read.
        Set<String> known = Set.of("Item Code", codeHeading, "Mapping ID", "Item ID", "Item Name",
                partner + " ID", partner + " Name", "Created At");
        requireKnown(table, known);
        Map<String, Integer> ids = options.stream().collect(Collectors.toMap(o -> key(o.code()), Option::id));
        for (Record row : table.rows()) {
            String where = table.name() + " row " + row.number();
            Value item = row.cells().get("Item Code");
            Value code = row.cells().get(codeHeading);
            if (item == null || code == null) {
                errors.add(where, "Item Code and " + codeHeading + " are both required.");
            } else if (!inFile.contains(key(item.text()))) {
                errors.add(where, "Item '" + item.text() + "' is not on the Item Master sheet of this file.");
            } else if (!ids.containsKey(key(code.text()))) {
                errors.add(where, partner + " '" + code.text() + "' does not exist.");
            } else {
                var list = result.computeIfAbsent(key(item.text()), k -> new ArrayList<>());
                Integer id = ids.get(key(code.text()));
                if (list.contains(id)) {
                    errors.add(where, "This mapping is listed twice.");
                } else {
                    list.add(id);
                }
            }
        }
        return result;
    }

    private <T> List<Pending<T>> check(Layout layout, Table table, String codeProperty, Set<String> existing,
            Map<String, Map<String, List<Integer>>> extra, Errors errors) {
        var known = new HashSet<>(ASSIGNED);
        var headings = new HashMap<String, String>();
        for (Column column : layout.columns()) {
            known.add(column.heading());
            if (column.idHeading() != null) known.add(column.idHeading());
            headings.put(column.property(), column.heading());
        }
        requireKnown(table, known);

        var lists = new EnumMap<LookupType, List<LookupResponse>>(LookupType.class);
        var seen = new HashSet<String>();
        var result = new ArrayList<Pending<T>>();
        for (Record row : table.rows()) {
            String where = table.name() + " row " + row.number();
            int before = errors.total;
            var values = new LinkedHashMap<String, Object>();
            var ids = new EnumMap<LookupType, Integer>(LookupType.class);
            // Parents come before children: Country, State, City and Category, Sub Category.
            Stream.concat(layout.columns().stream().filter(c -> c.lookup() == null),
                            layout.columns().stream().filter(c -> c.lookup() != null)
                                    .sorted((a, b) -> Integer.compare(depth(a.lookup()), depth(b.lookup()))))
                    .forEach(column -> {
                        if (column.lookup() != null) {
                            Integer id = resolve(column, row, ids, lists, where, errors);
                            if (id != null) {
                                ids.put(column.lookup(), id);
                                values.put(column.property(), id);
                            }
                            return;
                        }
                        Value value = row.cells().get(column.heading());
                        if (value == null) return;
                        if (!column.decimal()) {
                            values.put(column.property(), value.text());
                        } else if (value.number() != null) {
                            values.put(column.property(), value.number());
                        } else {
                            try {
                                values.put(column.property(), new BigDecimal(value.text()));
                            } catch (NumberFormatException e) {
                                errors.add(where, column.heading() + " must be a number without symbols or commas.");
                            }
                        }
                    });
            Value code = row.cells().get(headings.get(codeProperty));
            if (code != null) {
                extra.forEach((property, byItem) -> values.put(property, byItem.getOrDefault(key(code.text()), List.of())));
            }
            @SuppressWarnings("unchecked")
            T request = (T) json.convertValue(values, layout.request());
            validator.validate(request).forEach(v -> {
                String property = v.getPropertyPath().toString();
                errors.add(where, headings.getOrDefault(property, property) + " " + v.getMessage() + ".");
            });
            if (code != null) {
                if (!seen.add(key(code.text()))) {
                    errors.add(where, "Code '" + code.text() + "' is used by an earlier row.");
                } else if (existing.contains(key(code.text()))) {
                    errors.add(where, "Code '" + code.text() + "' already exists. Import only adds new records.");
                }
            }
            if (errors.total == before) {
                result.add(new Pending<>(where, request));
            }
        }
        return result;
    }

    /** Dropdown values are matched by name and never created by an import. */
    private Integer resolve(Column column, Record row, Map<LookupType, Integer> ids,
            Map<LookupType, List<LookupResponse>> lists, String where, Errors errors) {
        Value name = row.cells().get(column.heading());
        Value id = column.idHeading() == null ? null : row.cells().get(column.idHeading());
        if (name == null && id == null) {
            return null;
        }
        LookupType type = column.lookup();
        Integer parent = type.parent() == null ? null : ids.get(type.parent());
        List<LookupResponse> all = lists.computeIfAbsent(type, t -> lookups.findAll(t, null));
        List<LookupResponse> matches = all.stream()
                .filter(l -> name == null || l.name().equalsIgnoreCase(name.text()))
                .filter(l -> id == null || String.valueOf(l.id()).equals(id.text()))
                .filter(l -> parent == null || parent.equals(l.parentId()))
                .toList();
        if (matches.size() == 1) {
            return matches.get(0).id();
        }
        String shown = name != null ? "'" + name.text() + "'" : "id " + id.text();
        errors.add(where, matches.isEmpty()
                ? column.heading() + " " + shown + " is not in the dropdown list"
                        + (id != null && name != null ? " with the " + column.idHeading() + " given" : "")
                        + (parent != null ? " under the chosen parent" : "") + ". Add it in the application first."
                : column.heading() + " " + shown + " matches more than one value. Fill in its parent column too.");
        return null;
    }

    /** Saves through the same service the form uses. Nothing is saved if any row had a problem. */
    private <T> int save(List<Pending<T>> rows, Consumer<T> create, Errors errors) {
        errors.throwIfAny();
        for (Pending<T> row : rows) {
            try {
                create.accept(row.request());
            } catch (BadRequestException | ConflictException e) {
                errors.add(row.where(), e.getMessage());
                errors.throwIfAny();
            } catch (DataIntegrityViolationException e) {
                errors.add(row.where(), "Conflicts with existing data (duplicate value).");
                errors.throwIfAny();
            }
            // Each create has already flushed; keeping every record managed would slow large files down.
            entityManager.clear();
        }
        return rows.size();
    }

    private static final class Errors {
        private final Map<String, String> byRow = new LinkedHashMap<>();
        private int total;

        void add(String where, String message) {
            total++;
            if (byRow.size() < MAX_ERRORS || byRow.containsKey(where)) {
                byRow.merge(where, message, (a, b) -> a + " " + b);
            }
        }

        void throwIfAny() {
            if (total > 0) {
                throw new ImportException("Nothing was imported. Found " + total + " problem(s) in the file.", byRow);
            }
        }
    }

    private static void requireKnown(Table table, Set<String> known) {
        List<String> unknown = table.headings().stream().filter(h -> !known.contains(h)).toList();
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Sheet '" + table.name() + "' has columns that are not imported: "
                    + String.join(", ", unknown) + ". Use the headings from the template.");
        }
    }

    private static int depth(LookupType type) {
        return type.parent() == null ? 0 : 1 + depth(type.parent());
    }

    private static Set<String> codes(List<Option> options) {
        return options.stream().map(o -> key(o.code())).collect(Collectors.toSet());
    }

    private static String key(String code) {
        return code.strip().toLowerCase(Locale.ROOT);
    }

    private static Sheet empty(String name, List<String> headings) {
        return new Sheet(name, new ExportTable(headings, List.of()));
    }

    private static Column text(String heading, String property) {
        return new Column(heading, property, false, null, null);
    }

    private static Column decimal(String heading, String property) {
        return new Column(heading, property, true, null, null);
    }

    private static Column lookup(String heading, String property, LookupType type, String idHeading) {
        return new Column(heading, property, false, type, idHeading);
    }

    private static List<Column> party(String label, String prefix, Column... types) {
        var columns = new ArrayList<>(List.of(
                text(label + " Code", prefix + "Code"), text(label + " Name", prefix + "Name"),
                text("Contact Person", "contactPerson"), text("Branch", "branch"),
                text("Address 1", "address1"), text("Address 2", "address2"),
                lookup("City", "cityId", LookupType.CITIES, "City ID"),
                lookup("State", "stateId", LookupType.STATES, "State ID"),
                lookup("Country", "countryId", LookupType.COUNTRIES, "Country ID"),
                text("PIN Code", "pinCode"), text("Email ID", "emailId"), text("Telephone", "telephone"),
                text("Mobile", "mobile"), text("Fax", "fax"), text("Website", "website"), text("GSTIN", "gstin"),
                text("Remarks", "remarks"),
                lookup("Login User", "loginUserId", LookupType.USERS, "Login User ID"),
                lookup("Login Branch", "branchId", LookupType.BRANCHES, "Login Branch ID")));
        columns.addAll(List.of(types));
        return List.copyOf(columns);
    }
}
