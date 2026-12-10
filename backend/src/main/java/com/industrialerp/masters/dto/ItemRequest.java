package com.industrialerp.masters.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ItemRequest(
        @NotBlank @Size(max = 255) String itemCode,
        @NotBlank @Size(max = 255) String itemName,
        @Size(max = 255) String material,
        @Size(max = 100) String itemType,
        @Size(max = 100) String itemSubType,
        @Size(max = 100) String color,
        @Size(max = 255) String uom,
        @Size(max = 255) String hsnCode,
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal gstRate,
        @DecimalMin("0") @Digits(integer = 18, fraction = 2) BigDecimal purchaseCost,
        @DecimalMin("0") @Digits(integer = 18, fraction = 2) BigDecimal sellingPrice,
        @Size(max = 100) String username,
        @Size(max = 150) String loginBranch,
        @Size(max = 50) String rawMaterial,
        Integer subCategoryId,
        Integer manufacturerId,
        Integer colourId,
        Integer unitId,
        Integer userId,
        Integer branchId,
        Integer categoryId,
        @Size(max = 50) String drawingNo,
        @Size(max = 500) String specification,
        List<@NotNull Integer> customerIds,
        List<@NotNull Integer> supplierIds,
        /** The version the edit started from. Required on update, ignored on create. */
        Integer version) {

    public ItemRequest {
        itemCode = Text.clean(itemCode);
        itemName = Text.clean(itemName);
        material = Text.clean(material);
        itemType = Text.clean(itemType);
        itemSubType = Text.clean(itemSubType);
        color = Text.clean(color);
        uom = Text.clean(uom);
        hsnCode = Text.clean(hsnCode);
        username = Text.clean(username);
        loginBranch = Text.clean(loginBranch);
        rawMaterial = Text.clean(rawMaterial);
        drawingNo = Text.clean(drawingNo);
        specification = Text.clean(specification);
    }
}
