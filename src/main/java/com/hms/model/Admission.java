package com.hms.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public class Admission {
    private Long admissionId;
    private String admissionCode;
    private Long patientId;
    private Long bedId;
    private Long attendingDoctorId;
    private LocalDateTime admittedAt;
    private LocalDateTime dischargedAt;
    private String admissionReason;
    private String dischargeSummary;
    private String status = "ADMITTED";
    private boolean billed;

    // Joined display fields
    private String patientName;
    private String patientCode;
    private String bedNumber;
    private String wardName;
    private BigDecimal wardDailyRate;
    private String doctorName;

    public int calculateStayDays() {
        if (admittedAt == null) return 1;
        LocalDateTime end = dischargedAt != null ? dischargedAt : LocalDateTime.now();
        long hours = Math.max(1, Duration.between(admittedAt, end).toHours());
        return (int) Math.max(1, (hours + 23) / 24);
    }

    public Long getAdmissionId() { return admissionId; }
    public void setAdmissionId(Long admissionId) { this.admissionId = admissionId; }

    public String getAdmissionCode() { return admissionCode; }
    public void setAdmissionCode(String admissionCode) { this.admissionCode = admissionCode; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getBedId() { return bedId; }
    public void setBedId(Long bedId) { this.bedId = bedId; }

    public Long getAttendingDoctorId() { return attendingDoctorId; }
    public void setAttendingDoctorId(Long attendingDoctorId) { this.attendingDoctorId = attendingDoctorId; }

    public LocalDateTime getAdmittedAt() { return admittedAt; }
    public void setAdmittedAt(LocalDateTime admittedAt) { this.admittedAt = admittedAt; }

    public LocalDateTime getDischargedAt() { return dischargedAt; }
    public void setDischargedAt(LocalDateTime dischargedAt) { this.dischargedAt = dischargedAt; }

    public String getAdmissionReason() { return admissionReason; }
    public void setAdmissionReason(String admissionReason) { this.admissionReason = admissionReason; }

    public String getDischargeSummary() { return dischargeSummary; }
    public void setDischargeSummary(String dischargeSummary) { this.dischargeSummary = dischargeSummary; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isBilled() { return billed; }
    public void setBilled(boolean billed) { this.billed = billed; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getPatientCode() { return patientCode; }
    public void setPatientCode(String patientCode) { this.patientCode = patientCode; }

    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }

    public String getWardName() { return wardName; }
    public void setWardName(String wardName) { this.wardName = wardName; }

    public BigDecimal getWardDailyRate() { return wardDailyRate; }
    public void setWardDailyRate(BigDecimal wardDailyRate) { this.wardDailyRate = wardDailyRate; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
}
