package com.hms.controller;

import com.hms.model.Medicine;
import com.hms.model.Prescription;
import com.hms.service.PharmacyService;

import java.util.List;

public class PharmacyController {
    private final PharmacyService service;

    public PharmacyController(PharmacyService service) {
        this.service = service;
    }

    public List<Medicine> listMedicines(String query) {
        return service.listMedicines(query);
    }

    public Medicine saveMedicine(Medicine m) {
        return service.saveMedicine(m);
    }

    public List<Prescription> listPrescriptions(String statusFilter) {
        return service.listPrescriptions(statusFilter);
    }

    public Prescription dispense(long prescriptionId) {
        return service.dispensePrescription(prescriptionId);
    }
}
