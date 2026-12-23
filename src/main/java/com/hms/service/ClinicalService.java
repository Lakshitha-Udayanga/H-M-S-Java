package com.hms.service;

import com.hms.config.DatabaseManager;
import com.hms.dao.AuditLogDao;
import com.hms.dao.DiagnosisDao;
import com.hms.dao.LabTestDao;
import com.hms.dao.PharmacyDao;
import com.hms.model.Diagnosis;
import com.hms.model.HmsException;
import com.hms.model.LabTest;
import com.hms.model.Prescription;
import com.hms.model.PrescriptionItem;
import com.hms.model.Role;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.List;

public class ClinicalService {
    private final DiagnosisDao diagnosisDao;
    private final PharmacyDao pharmacyDao;
    private final LabTestDao labTestDao;
    private final AuditLogDao auditLogDao;

    public ClinicalService() {
        this(new DiagnosisDao(), new PharmacyDao(), new LabTestDao(), new AuditLogDao());
    }

    public ClinicalService(DiagnosisDao diagnosisDao, PharmacyDao pharmacyDao, LabTestDao labTestDao, AuditLogDao auditLogDao) {
        this.diagnosisDao = diagnosisDao;
        this.pharmacyDao = pharmacyDao;
        this.labTestDao = labTestDao;
        this.auditLogDao = auditLogDao;
    }

    public Diagnosis recordDiagnosisWithOptionalPrescription(Diagnosis dg, List<PrescriptionItem> rxItems, String rxNotes) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.DOCTOR, Role.NURSE);
        if (dg.getPatientId() == null) throw new HmsException("Patient is required.");
        if (dg.getDoctorId() == null) throw new HmsException("Doctor is required.");
        dg.setSymptoms(ValidationUtil.requireNonBlank(dg.getSymptoms(), "Symptoms"));
        dg.setDiagnosisNotes(ValidationUtil.requireNonBlank(dg.getDiagnosisNotes(), "Diagnosis Notes"));

        Diagnosis saved = DatabaseManager.executeInTransaction(conn -> {
            Diagnosis created = diagnosisDao.create(conn, dg);
            if (rxItems != null && !rxItems.isEmpty()) {
                Prescription rx = new Prescription();
                rx.setDiagnosisId(created.getDiagnosisId());
                rx.setPatientId(created.getPatientId());
                rx.setDoctorId(created.getDoctorId());
                rx.setNotes(rxNotes);
                rx.setItems(rxItems);
                pharmacyDao.createPrescription(conn, rx);
            }
            return created;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ADD_DIAGNOSIS", "DIAGNOSIS", String.valueOf(saved.getDiagnosisId()),
                "Recorded diagnosis for patient #" + saved.getPatientId());
        return saved;
    }

    public List<Diagnosis> getRecentDiagnoses(int limit) {
        return diagnosisDao.findRecent(limit);
    }

    public List<Diagnosis> getDiagnosesForPatient(long patientId) {
        return diagnosisDao.findByPatient(patientId);
    }

    public LabTest orderLabTest(long patientId, Long doctorId, Long diagnosisId, String testName,
                                String category, BigDecimal fee, String normalRange, String remarks) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.DOCTOR, Role.LAB_TECH);
        LabTest lt = new LabTest();
        lt.setTestCode(labTestDao.generateNextCode());
        lt.setPatientId(patientId);
        lt.setOrderedByDoctorId(doctorId);
        lt.setDiagnosisId(diagnosisId);
        lt.setTestName(ValidationUtil.requireNonBlank(testName, "Test Name"));
        lt.setCategory(ValidationUtil.requireNonBlank(category, "Category"));
        if (fee == null || fee.compareTo(BigDecimal.ZERO) < 0) throw new HmsException("Lab test fee must be valid.");
        lt.setFee(fee);
        lt.setNormalRange(normalRange);
        lt.setRemarks(remarks);
        LabTest saved = labTestDao.create(lt);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ORDER_LAB_TEST", "LAB_TEST", saved.getTestCode(),
                "Ordered " + saved.getTestName() + " for patient #" + patientId);
        return saved;
    }

    public List<LabTest> listLabTests(String statusFilter) {
        return labTestDao.findAll(statusFilter);
    }

    public void updateLabResult(long labTestId, String testCode, String status, String resultValue,
                                String normalRange, String remarks) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.LAB_TECH, Role.DOCTOR);
        if ("COMPLETED".equalsIgnoreCase(status)) {
            ValidationUtil.requireNonBlank(resultValue, "Test Result Value");
        }
        labTestDao.updateResult(labTestId, status, resultValue, normalRange, remarks);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "UPDATE_LAB_RESULT", "LAB_TEST", testCode, "Status=" + status);
    }
}
