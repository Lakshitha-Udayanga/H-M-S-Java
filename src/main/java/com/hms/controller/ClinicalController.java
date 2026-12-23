package com.hms.controller;

import com.hms.model.Diagnosis;
import com.hms.model.Doctor;
import com.hms.model.LabTest;
import com.hms.model.Medicine;
import com.hms.model.Patient;
import com.hms.model.PrescriptionItem;
import com.hms.service.ClinicalService;
import com.hms.service.DoctorStaffService;
import com.hms.service.PatientService;
import com.hms.service.PdfQrExportService;
import com.hms.service.PharmacyService;
import com.hms.service.SystemAdminService;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class ClinicalController {
    private final ClinicalService clinicalService;
    private final PatientService patientService;
    private final DoctorStaffService doctorService;
    private final PharmacyService pharmacyService;
    private final PdfQrExportService pdfService;
    private final SystemAdminService adminService;

    public ClinicalController(ClinicalService clinicalService, PatientService patientService,
                              DoctorStaffService doctorService, PharmacyService pharmacyService,
                              PdfQrExportService pdfService, SystemAdminService adminService) {
        this.clinicalService = clinicalService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;
        this.pdfService = pdfService;
        this.adminService = adminService;
    }

    public List<Patient> listPatients() { return patientService.searchPatients(null, "ALL"); }
    public List<Doctor> listDoctors() { return doctorService.listDoctors(null); }
    public List<Medicine> listMedicines() { return pharmacyService.listMedicines(null); }
    public List<Diagnosis> listRecentDiagnoses() { return clinicalService.getRecentDiagnoses(40); }

    public Diagnosis saveDiagnosis(Diagnosis dg, List<PrescriptionItem> rxItems, String rxNotes) {
        return clinicalService.recordDiagnosisWithOptionalPrescription(dg, rxItems, rxNotes);
    }

    public List<LabTest> listLabTests(String statusFilter) {
        return clinicalService.listLabTests(statusFilter);
    }

    public LabTest orderLabTest(long patientId, Long doctorId, String testName, String category,
                                BigDecimal fee, String normalRange, String remarks) {
        return clinicalService.orderLabTest(patientId, doctorId, null, testName, category, fee, normalRange, remarks);
    }

    public void updateLabResult(long labTestId, String testCode, String status, String result,
                                String normalRange, String remarks) {
        clinicalService.updateLabResult(labTestId, testCode, status, result, normalRange, remarks);
    }

    public Path exportLabPdf(LabTest lt) {
        Patient p = patientService.getPatientById(lt.getPatientId());
        Path out = Paths.get("exports", "LabReport_" + lt.getTestCode() + ".pdf");
        return pdfService.exportLabReportPdf(lt, p, adminService.getHospitalSettings(), out);
    }
}
