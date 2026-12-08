package com.industrialerp.masters.dto;

/** A customer or supplier mapped to an item (one grid row). */
public record PartnerRef(Integer mappingId, Integer id, String code, String name) {
}
