package com.industrialerp.masters.dto;

/** Fields shared by customer and supplier requests. */
public interface PartyRequest {

    String contactPerson();

    String branch();

    String address1();

    String address2();

    String city();

    String state();

    String country();

    String emailId();

    String fax();

    String website();

    String gstin();

    String remarks();

    String username();

    String loginBranch();

    Integer cityId();

    Integer stateId();

    Integer countryId();

    Integer branchId();

    Integer loginUserId();
}
