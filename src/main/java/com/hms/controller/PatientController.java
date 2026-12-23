package com.hms.controller;

import com.hms.model.HospitalSettings;
import com.hms.model.Patient;
import com.hms.service.PatientService;
import com.hms.service.PdfQrExportService;
import com.hms.service.SystemAdminService;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class PatientController {
    private final PatientService patientService;
    private final PdfQrExportService pdfQrService;
    private final SystemAdminService adminService;

    public PatientController(PatientService patientService, PdfQrExportService pdfQrService, SystemAdminService adminService) {
        this.patientService = patientService;
        this.pdfQrService = pdfQrService;
        this.adminService = adminService;
    }

    public List<Patient> searchPatients(String query, String filterMode) {
        return patientService.searchPatients(query, filterMode);
    }

    public Patient savePatient(Patient p) {
        if (p.getPatientId() == null) {
            return patientService.registerPatient(p);
        } else {
            patientService.updatePatient(p);
            return p;
        }
    }

    public void archivePatient(Patient p) {
        patientService.archivePatient(p.getPatientId(), p.getPatientCode());
    }

    public PatientService.PatientEmrBundle loadEmr(long patientId) {
        return patientService.loadFullEmr(patientId);
    }

    public BufferedImage generateQrPreview(Patient p) {
        String payload = "SMARTHMS|" + p.getPatientCode() + "|" + p.getNicNo() + "|" + p.getFullName();
        return pdfQrService.generateQrImage(payload, 96);
    }

    public Path exportQrIdCard(Patient p) {
        HospitalSettings settings = adminService.getHospitalSettings();
        Path out = Paths.get("exports", "PatientCard_" + p.getPatientCode() + ".pdf");
        return pdfQrService.exportPatientQrCardPdf(p, settings, out);
    }
}
