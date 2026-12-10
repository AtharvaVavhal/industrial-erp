package com.industrialerp.masters.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 255) String custCode,
        @NotBlank @Size(max = 255) String custName,
        @Size(max = 255) String contactPerson,
        @Size(max = 150) String branch,
        @Size(max = 500) String address1,
        @Size(max = 500) String address2,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Size(max = 100) String country,
        @Size(max = 255) @Pattern(regexp = Text.EMAIL, message = "must be a valid email address") String emailId,
        @Size(max = 50) String fax,
        @Size(max = 255) String website,
        @Size(max = 20) String gstin,
        @Size(max = 5000) String remarks,
        @Size(max = 100) String username,
        @Size(max = 150) String loginBranch,
        Integer cityId,
        Integer stateId,
        Integer countryId,
        Integer branchId,
        Integer loginUserId,
        @Size(max = 20) String pinCode,
        @Size(max = 20) String telephone,
        @Size(max = 20) String mobile,
        Integer customerTypeId,
        Integer consigneeId,
        /** The version the edit started from. Required on update, ignored on create. */
        Integer version) implements PartyRequest {

    public CustomerRequest {
        custCode = Text.clean(custCode);
        custName = Text.clean(custName);
        contactPerson = Text.clean(contactPerson);
        branch = Text.clean(branch);
        address1 = Text.clean(address1);
        address2 = Text.clean(address2);
        city = Text.clean(city);
        state = Text.clean(state);
        country = Text.clean(country);
        emailId = Text.clean(emailId);
        fax = Text.clean(fax);
        website = Text.clean(website);
        gstin = Text.clean(gstin);
        remarks = Text.clean(remarks);
        username = Text.clean(username);
        loginBranch = Text.clean(loginBranch);
        pinCode = Text.clean(pinCode);
        telephone = Text.clean(telephone);
        mobile = Text.clean(mobile);
    }
}
