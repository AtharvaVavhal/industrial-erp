package com.industrialerp.masters.dto;

import java.util.List;

/** Ordered database values and headings, including headings when no records match. */
public record ExportTable(List<String> headings, List<List<Object>> rows) {
}
