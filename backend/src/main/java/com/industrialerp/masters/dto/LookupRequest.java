package com.industrialerp.masters.dto;

import jakarta.validation.constraints.NotBlank;

public record LookupRequest(@NotBlank String name, Integer parentId) {

    public LookupRequest {
        name = Text.clean(name);
    }
}
