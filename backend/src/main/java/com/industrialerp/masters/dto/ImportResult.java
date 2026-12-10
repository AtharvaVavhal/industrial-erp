package com.industrialerp.masters.dto;

/** How many records an import added. */
public record ImportResult(int created, int customerMappings, int supplierMappings) {
}
