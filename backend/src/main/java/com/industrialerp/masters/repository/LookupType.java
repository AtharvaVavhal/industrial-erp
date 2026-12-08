package com.industrialerp.masters.repository;

import java.util.Arrays;
import java.util.Optional;

/** Whitelist of lookup tables; only these identifiers are ever placed into SQL. */
public enum LookupType {
    COUNTRIES("countries", "country", "name", null, null, 100),
    STATES("states", "state", "name", "country_id", "COUNTRIES", 100),
    CITIES("cities", "city", "name", "state_id", "STATES", 100),
    BRANCHES("branches", "branch", "name", null, null, 150),
    USERS("users", "app_user", "username", null, null, 100),
    CATEGORIES("categories", "category", "name", null, null, 150),
    SUB_CATEGORIES("sub-categories", "sub_category", "name", "category_id", "CATEGORIES", 150),
    MANUFACTURERS("manufacturers", "manufacturer", "name", null, null, 200),
    COLOURS("colours", "colour", "name", null, null, 100),
    UNITS("units", "unit", "name", null, null, 50),
    CUSTOMER_TYPES("customer-types", "customer_type", "name", null, null, 100),
    SUPPLIER_TYPES("supplier-types", "supplier_type", "name", null, null, 100),
    CONSIGNEES("consignees", "consignee", "name", null, null, 255);

    private final String path;
    private final String table;
    private final String nameColumn;
    private final String parentColumn;
    private final String parent;
    private final int maxLength;

    LookupType(String path, String table, String nameColumn, String parentColumn, String parent, int maxLength) {
        this.path = path;
        this.table = table;
        this.nameColumn = nameColumn;
        this.parentColumn = parentColumn;
        this.parent = parent;
        this.maxLength = maxLength;
    }

    public static Optional<LookupType> fromPath(String path) {
        return Arrays.stream(values()).filter(t -> t.path.equals(path)).findFirst();
    }

    public String path() {
        return path;
    }

    public String table() {
        return table;
    }

    public String nameColumn() {
        return nameColumn;
    }

    public String parentColumn() {
        return parentColumn;
    }

    public LookupType parent() {
        return parent == null ? null : valueOf(parent);
    }

    public int maxLength() {
        return maxLength;
    }
}
