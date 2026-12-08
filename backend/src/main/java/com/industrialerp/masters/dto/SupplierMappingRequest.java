package com.industrialerp.masters.dto;

import jakarta.validation.constraints.NotNull;

public record SupplierMappingRequest(@NotNull Integer itemId, @NotNull Integer supplierId) {
}
