package com.hms.service;

import com.hms.dao.AppointmentDao;
import com.hms.dao.AuditLogDao;
import com.hms.dao.BillingDao;
import com.hms.dao.DiagnosisDao;
import com.hms.dao.LabTestDao;
import com.hms.dao.PatientDao;
import com.hms.dao.WardBedDao;
import com.hms.model.Admission;
import com.hms.model.Appointment;
import com.hms.model.Diagnosis;
import com.hms.model.HmsException;
import com.hms.model.Invoice;
import com.hms.model.LabTest;
import com.hms.model.Patient;
import com.hms.model.Role;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.util.List;

public class PatientService {
    private final PatientDao patientDao;
    private final AppointmentDao appointmentDao;
    private final DiagnosisDao diagnosisDao;
    private final WardBedDao wardBedDao;
    private final LabTestDao labTestDao;
    private final BillingDao billingDao;
    private final AuditLogDao auditLogDao;

    public static final class PatientEmrBundle {
        private final Patient patient;
        private final List<Appointment> appointments;
        private final List<Diagnosis> diagnoses;
        private final List<Admission> admissions;
        private final List<LabTest> labTests;
        private final List<Invoice> invoices;

        public PatientEmrBundle(Patient patient, List<Appointment> appointments, List<Diagnosis> diagnoses,
                                List<Admission> admissions, List<LabTest> labTests, List<Invoice> invoices) {
            this.patient = patient;
            this.appointments = appointments;
            this.diagnoses = diagnoses;
            this.admissions = admissions;
            this.labTests = labTests;
            this.invoices = invoices;
        }

        public Patient patient() { return patient; }
        public List<Appointment> appointments() { return appointments; }
        public List<Diagnosis> diagnoses() { return diagnoses; }
        public List<Admission> admissions() { return admissions; }
        public List<LabTest> labTests() { return labTests; }
        public List<Invoice> invoices() { return invoices; }
    }

    public PatientService() {
        this(new PatientDao(), new AppointmentDao(), new DiagnosisDao(), new WardBedDao(),
                new LabTestDao(), new BillingDao(), new AuditLogDao());
    }

    public PatientService(PatientDao patientDao, AppointmentDao appointmentDao, DiagnosisDao diagnosisDao,
                          WardBedDao wardBedDao, LabTestDao labTestDao, BillingDao billingDao, AuditLogDao auditLogDao) {
        this.patientDao = patientDao;
        this.appointmentDao = appointmentDao;
        this.diagnosisDao = diagnosisDao;
        this.wardBedDao = wardBedDao;
        this.labTestDao = labTestDao;
        this.billingDao = billingDao;
        this.auditLogDao = auditLogDao;
    }

    public List<Patient> searchPatients(String query, String filterMode) {
        return patientDao.search(query, filterMode);
    }

    public Patient getPatientById(long patientId) {
        return patientDao.findById(patientId)
                .orElseThrow(() -> new HmsException("Patient record not found."));
    }

    public Patient registerPatient(Patient p) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.NURSE, Role.DOCTOR);
        validatePatient(p);
        p.setPatientCode(patientDao.generateNextCode());
        Patient saved = patientDao.create(p);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "REGISTER_PATIENT", "PATIENT", saved.getPatientCode(),
                "Registered patient " + saved.getFullName() + " (NIC: " + saved.getNicNo() + ")");
        return saved;
    }

    public void updatePatient(Patient p) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.NURSE, Role.DOCTOR);
        if (p.getPatientId() == null) throw new HmsException("Patient ID is required for update.");
        validatePatient(p);
        patientDao.update(p);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "UPDATE_PATIENT", "PATIENT", p.getPatientCode(),
                "Updated patient " + p.getFullName());
    }

    public void archivePatient(long patientId, String patientCode) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.RECEPTIONIST);
        patientDao.softDelete(patientId);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ARCHIVE_PATIENT", "PATIENT", patientCode, "Soft-deleted (archived) patient record");
    }

    public PatientEmrBundle loadFullEmr(long patientId) {
        Patient patient = getPatientById(patientId);
        return new PatientEmrBundle(
                patient,
                appointmentDao.findByPatient(patientId),
                diagnosisDao.findByPatient(patientId),
                wardBedDao.findAdmissionsByPatient(patientId),
                labTestDao.findByPatient(patientId),
                billingDao.findInvoicesByPatient(patientId)
        );
    }

    private void validatePatient(Patient p) {
        p.setFullName(ValidationUtil.requireNonBlank(p.getFullName(), "Full Name"));
        p.setNicNo(ValidationUtil.requireValidNic(p.getNicNo()));
        p.setDateOfBirth(ValidationUtil.requirePastOrTodayDate(p.getDateOfBirth(), "Date of Birth"));
        p.setContactNo(ValidationUtil.requireValidPhone(p.getContactNo(), "Contact Number"));
        p.setAddress(ValidationUtil.requireNonBlank(p.getAddress(), "Address"));
        if (p.getGender() == null) throw new HmsException("Gender is required.");
        if (p.getBloodGroup() == null) throw new HmsException("Blood Group is required.");
        if (p.getAllergies() == null || p.getAllergies().trim().isEmpty()) p.setAllergies("None");
        if (p.getChronicConditions() == null || p.getChronicConditions().trim().isEmpty()) p.setChronicConditions("None");
    }
}
