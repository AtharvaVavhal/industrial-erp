package com.industrialerp.masters.dto;

import com.industrialerp.masters.entity.Customer;
import java.time.LocalDateTime;

public record CustomerResponse(
        Integer id,
        String custCode,
        String custName,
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
        Integer customerTypeId,
        Integer consigneeId,
        LocalDateTime systemEntryDate,
        int version) {

    public static CustomerResponse from(Customer e) {
        return new CustomerResponse(
                e.getId(),
                e.getCustCode(),
                e.getCustName(),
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
                e.getCustomerTypeId(),
                e.getConsigneeId(),
                e.getSystemEntryDate(),
                e.getVersion());
    }
}
