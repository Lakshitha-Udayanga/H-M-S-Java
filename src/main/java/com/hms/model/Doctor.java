package com.hms.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class Doctor {
    private Long doctorId;
    private String doctorCode;
    private Long userId;
    private String nicNo;
    private String fullName;
    private Gender gender;
    private BloodGroup bloodGroup;
    private String specialization;
    private String licenseNo;
    private BigDecimal consultationFee = new BigDecimal("2500.00");
    private String contactNo;
    private String email;
    private String address;
    private String visitingDays = "MON,TUE,WED,THU,FRI";
    private LocalTime visitStartTime = LocalTime.of(8, 30);
    private LocalTime visitEndTime = LocalTime.of(16, 30);
    private LocalDate joiningDate;
    private boolean active = true;

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public String getDoctorCode() { return doctorCode; }
    public void setDoctorCode(String doctorCode) { this.doctorCode = doctorCode; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getNicNo() { return nicNo; }
    public void setNicNo(String nicNo) { this.nicNo = nicNo; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public String getContactNo() { return contactNo; }
    public void setContactNo(String contactNo) { this.contactNo = contactNo; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getVisitingDays() { return visitingDays; }
    public void setVisitingDays(String visitingDays) { this.visitingDays = visitingDays; }

    public LocalTime getVisitStartTime() { return visitStartTime; }
    public void setVisitStartTime(LocalTime visitStartTime) { this.visitStartTime = visitStartTime; }

    public LocalTime getVisitEndTime() { return visitEndTime; }
    public void setVisitEndTime(LocalTime visitEndTime) { this.visitEndTime = visitEndTime; }

    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return fullName + " — " + specialization;
    }
}
