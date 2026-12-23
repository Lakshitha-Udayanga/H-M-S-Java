package com.hms.controller;

import com.hms.model.Admission;
import com.hms.model.Bed;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.model.Ward;
import com.hms.service.DoctorStaffService;
import com.hms.service.PatientService;
import com.hms.service.WardService;

import java.util.List;

public class WardController {
    private final WardService wardService;
    private final PatientService patientService;
    private final DoctorStaffService doctorService;

    public WardController(WardService wardService, PatientService patientService, DoctorStaffService doctorService) {
        this.wardService = wardService;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    public List<Ward> listWards() { return wardService.listWards(); }
    public List<Bed> listBeds(Long wardId) { return wardService.listBeds(wardId); }
    public List<Admission> listActiveAdmissions() { return wardService.listActiveAdmissions(); }
    public List<Patient> listPatients() { return patientService.searchPatients(null, "ALL"); }
    public List<Doctor> listDoctors() { return doctorService.listDoctors(null); }

    public Admission admit(long patientId, long bedId, long doctorId, String reason) {
        return wardService.admitPatient(patientId, bedId, doctorId, reason);
    }

    public Admission discharge(long admissionId, String summary) {
        return wardService.dischargePatient(admissionId, summary);
    }

    public void setMaintenance(long bedId, boolean underMaintenance) {
        wardService.setBedMaintenance(bedId, underMaintenance);
    }
}
