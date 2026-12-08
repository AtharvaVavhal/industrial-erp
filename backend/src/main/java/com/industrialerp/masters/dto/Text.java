package com.industrialerp.masters.dto;

import java.util.regex.Pattern;

/**
 * Input text rules. frontend/src/validation.ts applies the same ones; change them together.
 */
final class Text {

    /** Same pattern as the form. Letters of any script are allowed; spaces and invisible characters are not. */
    static final String EMAIL = "(?=[^@]{1,64}@)"
            + "[\\p{L}\\p{M}\\p{N}!#$%&'*+/=?^_`{|}~-]+(\\.[\\p{L}\\p{M}\\p{N}!#$%&'*+/=?^_`{|}~-]+)*"
            + "@[\\p{L}\\p{N}]([\\p{L}\\p{M}\\p{N}_-]{0,61}[\\p{L}\\p{M}\\p{N}])?"
            + "(\\.[\\p{L}\\p{N}]([\\p{L}\\p{M}\\p{N}_-]{0,61}[\\p{L}\\p{M}\\p{N}])?)*";

    /** A value made only of these shows nothing on screen. */
    private static final Pattern INVISIBLE = Pattern.compile("[\\p{Z}\\p{Cc}\\p{Cf}\\u034F\\u115F\\u1160"
            + "\\u17B4\\u17B5\\u180B-\\u180F\\u2800\\u3164\\uFE00-\\uFE0F\\uFFA0\\x{E0000}-\\x{E0FFF}"
            // Format characters newer than the Unicode tables in Java 17, which the browser already knows.
            + "\\u0890\\u0891\\x{13439}-\\x{1343F}]*+");

    private Text() {
    }

    /** Trims input and turns blank or invisible-only strings into null, so the database never stores empty values. */
    static String clean(String value) {
        if (value == null || INVISIBLE.matcher(value).matches()) {
            return null;
        }
        int start = 0;
        int end = value.length();
        while (start < end && isPadding(value.charAt(start))) {
            start++;
        }
        while (end > start && isPadding(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    /** Spaces of any kind. Joiners inside words (used by Indic scripts and emoji) are left alone. */
    private static boolean isPadding(char c) {
        return Character.isSpaceChar(c) || Character.isISOControl(c)
                || c == '​' || c == '⁠' || c == '﻿';
    }
}
