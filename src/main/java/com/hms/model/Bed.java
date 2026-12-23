package com.hms.model;

import java.math.BigDecimal;

public class Bed {
    private Long bedId;
    private Long wardId;
    private String bedNumber;
    private BedStatus status;

    // Joined fields for visual Ward Bed Map
    private String wardName;
    private String wardType;
    private BigDecimal dailyRate;
    private Long activeAdmissionId;
    private Long occupiedByPatientId;
    private String occupiedByPatientName;
    private String occupiedByPatientCode;

    public Long getBedId() { return bedId; }
    public void setBedId(Long bedId) { this.bedId = bedId; }

    public Long getWardId() { return wardId; }
    public void setWardId(Long wardId) { this.wardId = wardId; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public BedStatus getStatus() { return status; }
    public void setStatus(BedStatus status) { this.status = status; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public String getWardType() { return wardType; }
    public void setWardType(String wardType) { this.wardType = wardType; }

    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }

    public Long getActiveAdmissionId() { return activeAdmissionId; }
    public void setActiveAdmissionId(Long activeAdmissionId) { this.activeAdmissionId = activeAdmissionId; }

    public Long getOccupiedByPatientId() { return occupiedByPatientId; }
    public void setOccupiedByPatientId(Long occupiedByPatientId) { this.occupiedByPatientId = occupiedByPatientId; }

    public String getOccupiedByPatientName() { return occupiedByPatientName; }
    public void setOccupiedByPatientName(String occupiedByPatientName) { this.occupiedByPatientName = occupiedByPatientName; }

    public String getOccupiedByPatientCode() { return occupiedByPatientCode; }
    public void setOccupiedByPatientCode(String occupiedByPatientCode) { this.occupiedByPatientCode = occupiedByPatientCode; }

    @Override
    public String toString() {
        return bedNumber + " (" + wardName + ")";
    }
}
