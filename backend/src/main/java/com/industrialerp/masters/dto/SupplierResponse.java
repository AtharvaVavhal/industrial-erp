package com.industrialerp.masters.dto;

import com.industrialerp.masters.entity.Supplier;
import java.time.LocalDateTime;

public record SupplierResponse(
        Integer id,
        String suppCode,
        String suppName,
        String contactPerson,
        String branch,
        String address1,
        String address2,
        String city,
        String state,
        String country,
        String emailId,
        String fax,
        String website,
        String gstin,
        String remarks,
        String username,
        String loginBranch,
        Integer cityId,
        Integer stateId,
        Integer countryId,
        Integer branchId,
        Integer loginUserId,
        String pinCode,
        String telephone,
        String mobile,
        Integer suppTypeId,
        LocalDateTime systemEntryDate,
        int version) {

    public static SupplierResponse from(Supplier e) {
        return new SupplierResponse(
                e.getId(),
                e.getSuppCode(),
                e.getSuppName(),
                e.getContactPerson(),
                e.getBranch(),
                e.getAddress1(),
                e.getAddress2(),
                e.getCity(),
                e.getState(),
                e.getCountry(),
                e.getEmailId(),
                e.getFax(),
                e.getWebsite(),
                e.getGstin(),
                e.getRemarks(),
                e.getUsername(),
                e.getLoginBranch(),
                e.getCityId(),
                e.getStateId(),
                e.getCountryId(),
                e.getBranchId(),
                e.getLoginUserId(),
                e.getPinCode(),
                e.getTelephone(),
                e.getMobile(),
                e.getSuppTypeId(),
                e.getSystemEntryDate(),
                e.getVersion());
    }
}
