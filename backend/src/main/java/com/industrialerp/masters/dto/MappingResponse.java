package com.industrialerp.masters.dto;

import java.time.LocalDateTime;

public record MappingResponse(Integer id, Integer itemId, String itemCode, String itemName,
        Integer partnerId, String partnerCode, String partnerName, LocalDateTime createdAt) {
}
