package com.industrialerp.masters.dto;

import com.industrialerp.masters.entity.Item;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ItemResponse(
        Integer id,
        String itemCode,
        String itemName,
        String material,
        String itemType,
        String itemSubType,
        String color,
        String uom,
        String hsnCode,
        BigDecimal gstRate,
        // Money is sent as text: a JSON number is rounded by JavaScript beyond about 15 digits.
        String purchaseCost,
        String sellingPrice,
        String username,
        String loginBranch,
        String rawMaterial,
        Integer subCategoryId,
        Integer manufacturerId,
        Integer colourId,
        Integer unitId,
        Integer userId,
        Integer branchId,
        Integer categoryId,
        String drawingNo,
        String specification,
        LocalDateTime systemEntryDate,
        int version,
        List<PartnerRef> customers,
        List<PartnerRef> suppliers) {

    public static ItemResponse from(Item e, List<PartnerRef> customers, List<PartnerRef> suppliers) {
        return new ItemResponse(
                e.getId(),
                e.getItemCode(),
                e.getItemName(),
                e.getMaterial(),
                e.getItemType(),
                e.getItemSubType(),
                e.getColor(),
                e.getUom(),
                e.getHsnCode(),
                e.getGstRate(),
                money(e.getPurchaseCost()),
                money(e.getSellingPrice()),
                e.getUsername(),
                e.getLoginBranch(),
                e.getRawMaterial(),
                e.getSubCategoryId(),
                e.getManufacturerId(),
                e.getColourId(),
                e.getUnitId(),
                e.getUserId(),
                e.getBranchId(),
                e.getCategoryId(),
                e.getDrawingNo(),
                e.getSpecification(),
                e.getSystemEntryDate(),
                e.getVersion(),
                customers,
                suppliers);
    }

    private static String money(BigDecimal value) {
        return value == null ? null : value.setScale(2).toPlainString();
    }
}
