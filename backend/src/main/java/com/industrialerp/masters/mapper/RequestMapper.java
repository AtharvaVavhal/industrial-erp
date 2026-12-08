package com.industrialerp.masters.mapper;

import com.industrialerp.masters.dto.CustomerRequest;
import com.industrialerp.masters.dto.ItemRequest;
import com.industrialerp.masters.dto.PartyRequest;
import com.industrialerp.masters.dto.SupplierRequest;
import com.industrialerp.masters.entity.Customer;
import com.industrialerp.masters.entity.Item;
import com.industrialerp.masters.entity.Party;
import com.industrialerp.masters.entity.Supplier;

public final class RequestMapper {

    private RequestMapper() {
    }

    public static void apply(ItemRequest r, Item item) {
        item.setItemCode(r.itemCode());
        item.setItemName(r.itemName());
        item.setMaterial(r.material());
        item.setItemType(r.itemType());
        item.setItemSubType(r.itemSubType());
        item.setColor(r.color());
        item.setUom(r.uom());
        item.setHsnCode(r.hsnCode());
        item.setGstRate(r.gstRate());
        item.setPurchaseCost(r.purchaseCost());
        item.setSellingPrice(r.sellingPrice());
        item.setUsername(r.username());
        item.setLoginBranch(r.loginBranch());
        item.setRawMaterial(r.rawMaterial());
        item.setSubCategoryId(r.subCategoryId());
        item.setManufacturerId(r.manufacturerId());
        item.setColourId(r.colourId());
        item.setUnitId(r.unitId());
        item.setUserId(r.userId());
        item.setBranchId(r.branchId());
        item.setCategoryId(r.categoryId());
        item.setDrawingNo(r.drawingNo());
        item.setSpecification(r.specification());
    }

    public static void apply(CustomerRequest r, Customer customer) {
        applyParty(r, customer);
        customer.setCustCode(r.custCode());
        customer.setCustName(r.custName());
        customer.setPinCode(r.pinCode());
        customer.setTelephone(r.telephone());
        customer.setMobile(r.mobile());
        customer.setCustomerTypeId(r.customerTypeId());
        customer.setConsigneeId(r.consigneeId());
    }

    public static void apply(SupplierRequest r, Supplier supplier) {
        applyParty(r, supplier);
        supplier.setSuppCode(r.suppCode());
        supplier.setSuppName(r.suppName());
        supplier.setPinCode(r.pinCode());
        supplier.setTelephone(r.telephone());
        supplier.setMobile(r.mobile());
        supplier.setSuppTypeId(r.suppTypeId());
    }

    private static void applyParty(PartyRequest r, Party party) {
        party.setContactPerson(r.contactPerson());
        party.setBranch(r.branch());
        party.setAddress1(r.address1());
        party.setAddress2(r.address2());
        party.setCity(r.city());
        party.setState(r.state());
        party.setCountry(r.country());
        party.setEmailId(r.emailId());
        party.setFax(r.fax());
        party.setWebsite(r.website());
        party.setGstin(r.gstin());
        party.setRemarks(r.remarks());
        party.setUsername(r.username());
        party.setLoginBranch(r.loginBranch());
        party.setCityId(r.cityId());
        party.setStateId(r.stateId());
        party.setCountryId(r.countryId());
        party.setBranchId(r.branchId());
        party.setLoginUserId(r.loginUserId());
    }
}
