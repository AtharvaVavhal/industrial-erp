package com.industrialerp.masters.exception;

import java.util.Map;

/** An uploaded workbook has bad rows. The map says which row and why; nothing was saved. */
public class ImportException extends RuntimeException {

    private final transient Map<String, String> errors;

    public ImportException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors;
    }

    public Map<String, String> errors() {
        return errors;
    }
}
