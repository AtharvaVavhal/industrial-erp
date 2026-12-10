package com.industrialerp.masters.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "item_master")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Version
    private int version;

    public int getVersion() {
        return version;
    }

    @CreationTimestamp
    @Column(name = "system_entry_date", updatable = false)
    private LocalDateTime systemEntryDate;

    @Column(name = "item_code")
    private String itemCode;

    @Column(name = "item_name")
    private String itemName;

    @Column(name = "material")
    private String material;

    @Column(name = "item_type")
    private String itemType;

    @Column(name = "item_sub_type")
    private String itemSubType;

    @Column(name = "color")
    private String color;

    @Column(name = "uom")
    private String uom;

    @Column(name = "hsn_code")
    private String hsnCode;

    @Column(name = "gst_rate", precision = 20, scale = 2)
    private BigDecimal gstRate;

    @Column(name = "purchase_cost", precision = 20, scale = 2)
    private BigDecimal purchaseCost;

    @Column(name = "selling_price", precision = 20, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "username")
    private String username;

    @Column(name = "login_branch")
    private String loginBranch;

    @Column(name = "raw_material")
    private String rawMaterial;

    @Column(name = "sub_category_id")
    private Integer subCategoryId;

    @Column(name = "manufacturer_id")
    private Integer manufacturerId;

    @Column(name = "colour_id")
    private Integer colourId;

    @Column(name = "unit_id")
    private Integer unitId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "branch_id")
    private Integer branchId;

    @Column(name = "category_id")
    private Integer categoryId;

    @Column(name = "drawing_no")
    private String drawingNo;

    @Column(name = "specification")
    private String specification;

    public Integer getId() {
        return id;
    }

    public LocalDateTime getSystemEntryDate() {
        return systemEntryDate;
    }

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getItemSubType() {
        return itemSubType;
    }

    public void setItemSubType(String itemSubType) {
        this.itemSubType = itemSubType;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getUom() {
        return uom;
    }

    public void setUom(String uom) {
        this.uom = uom;
    }

    public String getHsnCode() {
        return hsnCode;
    }

    public void setHsnCode(String hsnCode) {
        this.hsnCode = hsnCode;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public void setGstRate(BigDecimal gstRate) {
        this.gstRate = gstRate;
    }

    public BigDecimal getPurchaseCost() {
        return purchaseCost;
    }

    public void setPurchaseCost(BigDecimal purchaseCost) {
        this.purchaseCost = purchaseCost;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(BigDecimal sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getLoginBranch() {
        return loginBranch;
    }

    public void setLoginBranch(String loginBranch) {
        this.loginBranch = loginBranch;
    }

    public String getRawMaterial() {
        return rawMaterial;
    }

    public void setRawMaterial(String rawMaterial) {
        this.rawMaterial = rawMaterial;
    }

    public Integer getSubCategoryId() {
        return subCategoryId;
    }

    public void setSubCategoryId(Integer subCategoryId) {
        this.subCategoryId = subCategoryId;
    }

    public Integer getManufacturerId() {
        return manufacturerId;
    }

    public void setManufacturerId(Integer manufacturerId) {
        this.manufacturerId = manufacturerId;
    }

    public Integer getColourId() {
        return colourId;
    }

    public void setColourId(Integer colourId) {
        this.colourId = colourId;
    }

    public Integer getUnitId() {
        return unitId;
    }

    public void setUnitId(Integer unitId) {
        this.unitId = unitId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getDrawingNo() {
        return drawingNo;
    }

    public void setDrawingNo(String drawingNo) {
        this.drawingNo = drawingNo;
    }

    public String getSpecification() {
        return specification;
    }

    public void setSpecification(String specification) {
        this.specification = specification;
    }
}
