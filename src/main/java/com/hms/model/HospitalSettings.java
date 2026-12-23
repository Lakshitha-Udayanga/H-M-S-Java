package com.hms.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class HospitalSettings {
    private Long settingId;
    private String hospitalName = "SmartCare General Hospital - Bibile";
    private String tagline = "Compassionate Care, Intelligent Operations";
    private String address = "Hospital Road, Bibile, Monaragala, Sri Lanka";
    private String phone = "055-2265226 / 011-2224400";
    private String email = "info@smartcarehospital.lk";
    private BigDecimal taxRatePercent = BigDecimal.ZERO;
    private String currencyCode = "LKR";
    private LocalDateTime updatedAt;

    public Long getSettingId() { return settingId; }
    public void setSettingId(Long settingId) { this.settingId = settingId; }

    public String getHospitalName() { return hospitalName; }
    public void setHospitalName(String hospitalName) { this.hospitalName = hospitalName; }

    public String getTagline() { return tagline; }
    public void setTagline(String tagline) { this.tagline = tagline; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public BigDecimal getTaxRatePercent() { return taxRatePercent; }
    public void setTaxRatePercent(BigDecimal taxRatePercent) { this.taxRatePercent = taxRatePercent; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
