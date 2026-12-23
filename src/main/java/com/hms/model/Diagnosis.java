package com.hms.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Diagnosis {
    private Long diagnosisId;
    private Long patientId;
    private Long doctorId;
    private Long appointmentId;
    private Long admissionId;
    private Integer bpSystolic;
    private Integer bpDiastolic;
    private BigDecimal temperatureC;
    private Integer pulseBpm;
    private BigDecimal weightKg;
    private BigDecimal heightCm;
    private String symptoms;
    private String diagnosisNotes;
    private LocalDate followUpDate;
    private LocalDateTime diagnosedAt;

    // Joined display fields
    private String patientName;
    private String patientCode;
    private String doctorName;

    public BigDecimal calculateBmi() {
        if (weightKg == null || heightCm == null
                || weightKg.compareTo(BigDecimal.ZERO) <= 0
                || heightCm.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        BigDecimal heightM = heightCm.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal denom = heightM.multiply(heightM);
        if (denom.compareTo(BigDecimal.ZERO) <= 0) return null;
        return weightKg.divide(denom, 1, RoundingMode.HALF_UP);
    }

    public boolean isBpElevated() {
        return (bpSystolic != null && (bpSystolic >= 130 || bpSystolic < 90))
                || (bpDiastolic != null && (bpDiastolic >= 85 || bpDiastolic < 60));
    }

    public boolean isBpCritical() {
        return (bpSystolic != null && (bpSystolic >= 160 || bpSystolic < 80))
                || (bpDiastolic != null && (bpDiastolic >= 100 || bpDiastolic < 50));
    }

    public boolean isFever() {
        return temperatureC != null && temperatureC.compareTo(new BigDecimal("37.8")) >= 0;
    }

    public boolean isPulseAbnormal() {
        return pulseBpm != null && (pulseBpm > 100 || pulseBpm < 55);
    }

    public String getFormattedBp() {
        if (bpSystolic == null || bpDiastolic == null) return "-";
        return bpSystolic + "/" + bpDiastolic + " mmHg";
    }

    public Long getDiagnosisId() { return diagnosisId; }
    public void setDiagnosisId(Long diagnosisId) { this.diagnosisId = diagnosisId; }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }

    public Long getAdmissionId() { return admissionId; }
    public void setAdmissionId(Long admissionId) { this.admissionId = admissionId; }

    public Integer getBpSystolic() { return bpSystolic; }
    public void setBpSystolic(Integer bpSystolic) { this.bpSystolic = bpSystolic; }

    public Integer getBpDiastolic() { return bpDiastolic; }
    public void setBpDiastolic(Integer bpDiastolic) { this.bpDiastolic = bpDiastolic; }

    public BigDecimal getTemperatureC() { return temperatureC; }
    public void setTemperatureC(BigDecimal temperatureC) { this.temperatureC = temperatureC; }

    public Integer getPulseBpm() { return pulseBpm; }
    public void setPulseBpm(Integer pulseBpm) { this.pulseBpm = pulseBpm; }

    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

    public BigDecimal getHeightCm() { return heightCm; }
    public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public String getDiagnosisNotes() { return diagnosisNotes; }
    public void setDiagnosisNotes(String diagnosisNotes) { this.diagnosisNotes = diagnosisNotes; }

    public LocalDate getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

    public LocalDateTime getDiagnosedAt() { return diagnosedAt; }
    public void setDiagnosedAt(LocalDateTime diagnosedAt) { this.diagnosedAt = diagnosedAt; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getPatientCode() { return patientCode; }
    public void setPatientCode(String patientCode) { this.patientCode = patientCode; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
}
