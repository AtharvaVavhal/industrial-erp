package com.industrialerp.masters.dto;

/** Trims input and turns blank strings into null, so the database never stores empty values. */
final class Text {

    private Text() {
    }

    static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
