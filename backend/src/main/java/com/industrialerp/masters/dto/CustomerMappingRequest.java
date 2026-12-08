package com.industrialerp.masters.dto;

import jakarta.validation.constraints.NotNull;

public record CustomerMappingRequest(@NotNull Integer itemId, @NotNull Integer customerId) {
}
