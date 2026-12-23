package com.hms.model;

import com.hms.util.DateUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Patient {
    private Long patientId;
    private String patientCode;
    private String nicNo;
    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private BloodGroup bloodGroup;
    private String contactNo;
    private String emergencyContact;
    private String address;
    private String allergies;
    private String chronicConditions;
    private LocalDateTime registeredAt;
    private boolean active = true;

    // Transient UI status derived from admissions/appointments
    private String currentCareStatus = "OPD";
    private String activeWardBed;

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public String getPatientCode() { return patientCode; }
    public void setPatientCode(String patientCode) { this.patientCode = patientCode; }

    public String getNicNo() { return nicNo; }
    public void setNicNo(String nicNo) { this.nicNo = nicNo; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public int getAge() {
        return DateUtil.calculateAge(dateOfBirth);
    }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getContactNo() { return contactNo; }
    public void setContactNo(String contactNo) { this.contactNo = contactNo; }

    public String getEmergencyContact() { return emergencyContact; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }

    public boolean hasAllergies() {
        return allergies != null && !allergies.trim().isEmpty() && !allergies.trim().equalsIgnoreCase("None");
    }

    public String getChronicConditions() { return chronicConditions; }
    public void setChronicConditions(String chronicConditions) { this.chronicConditions = chronicConditions; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getCurrentCareStatus() { return currentCareStatus; }
    public void setCurrentCareStatus(String currentCareStatus) { this.currentCareStatus = currentCareStatus; }

    public String getActiveWardBed() { return activeWardBed; }
    public void setActiveWardBed(String activeWardBed) { this.activeWardBed = activeWardBed; }

    public String getInitials() {
        if (fullName == null || fullName.trim().isEmpty()) return "P";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    @Override
    public String toString() {
        return fullName + " (" + patientCode + " | " + nicNo + ")";
    }
}
