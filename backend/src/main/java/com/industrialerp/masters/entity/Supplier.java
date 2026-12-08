package com.industrialerp.masters.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "supplier_master")
public class Supplier extends Party {

    @Column(name = "supp_code")
    private String suppCode;

    @Column(name = "supp_name")
    private String suppName;

    @Column(name = "pin_code")
    private String pinCode;

    @Column(name = "telephone")
    private String telephone;

    @Column(name = "mobile")
    private String mobile;

    @Column(name = "supp_type_id")
    private Integer suppTypeId;

    public String getSuppCode() {
        return suppCode;
    }

    public void setSuppCode(String suppCode) {
        this.suppCode = suppCode;
    }

    public String getSuppName() {
        return suppName;
    }

    public void setSuppName(String suppName) {
        this.suppName = suppName;
    }

    public String getPinCode() {
        return pinCode;
    }

    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public Integer getSuppTypeId() {
        return suppTypeId;
    }

    public void setSuppTypeId(Integer suppTypeId) {
        this.suppTypeId = suppTypeId;
    }
}
