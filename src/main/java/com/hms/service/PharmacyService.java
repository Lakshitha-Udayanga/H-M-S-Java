package com.hms.service;

import com.hms.config.DatabaseManager;
import com.hms.dao.AuditLogDao;
import com.hms.dao.PharmacyDao;
import com.hms.model.HmsException;
import com.hms.model.Medicine;
import com.hms.model.Prescription;
import com.hms.model.PrescriptionItem;
import com.hms.model.Role;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PharmacyService {
    private final PharmacyDao pharmacyDao;
    private final AuditLogDao auditLogDao;

    public PharmacyService() {
        this(new PharmacyDao(), new AuditLogDao());
    }

    public PharmacyService(PharmacyDao pharmacyDao, AuditLogDao auditLogDao) {
        this.pharmacyDao = pharmacyDao;
        this.auditLogDao = auditLogDao;
    }

    public List<Medicine> listMedicines(String query) {
        return pharmacyDao.findAllMedicines(query);
    }

    public Medicine saveMedicine(Medicine m) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.PHARMACIST);
        m.setName(ValidationUtil.requireNonBlank(m.getName(), "Medicine Name"));
        m.setCategory(ValidationUtil.requireNonBlank(m.getCategory(), "Category"));
        m.setBatchNo(ValidationUtil.requireNonBlank(m.getBatchNo(), "Batch Number"));
        if (m.getUnitPrice() == null || m.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new HmsException("Unit price must be valid and non-negative.");
        }
        if (m.getStockQty() < 0 || m.getReorderLevel() < 0) {
            throw new HmsException("Stock quantity and reorder level cannot be negative.");
        }
        if (m.getExpiryDate() == null) {
            throw new HmsException("Expiry date is required.");
        }

        if (m.getMedicineId() == null) {
            m.setMedicineCode(pharmacyDao.generateNextMedicineCode());
            Medicine saved = pharmacyDao.createMedicine(m);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "ADD_MEDICINE", "MEDICINE", saved.getMedicineCode(),
                    "Added " + saved.getName() + " (Qty: " + saved.getStockQty() + ")");
            return saved;
        } else {
            pharmacyDao.updateMedicine(m);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "UPDATE_MEDICINE", "MEDICINE", m.getMedicineCode(),
                    "Updated " + m.getName() + " (Qty: " + m.getStockQty() + ")");
            return m;
        }
    }

    public List<Prescription> listPrescriptions(String statusFilter) {
        return pharmacyDao.findPrescriptions(statusFilter);
    }

    public Prescription dispensePrescription(long prescriptionId) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.PHARMACIST);

        Prescription dispensed = DatabaseManager.executeInTransaction(conn -> {
            Prescription rx = pharmacyDao.findPrescriptionById(conn, prescriptionId)
                    .orElseThrow(() -> new HmsException("Prescription not found."));
            if (!"PENDING".equalsIgnoreCase(rx.getStatus())) {
                throw new HmsException("Prescription is already " + rx.getStatus() + ".");
            }
            if (rx.getItems().isEmpty()) {
                throw new HmsException("Prescription has no medicine line items.");
            }
            for (PrescriptionItem item : rx.getItems()) {
                Medicine med = pharmacyDao.findMedicineById(conn, item.getMedicineId())
                        .orElseThrow(() -> new HmsException("Medicine #" + item.getMedicineId() + " not found."));
                if (med.isExpired() || (med.getExpiryDate() != null && med.getExpiryDate().isBefore(LocalDate.now()))) {
                    throw new HmsException("Dispensing blocked: " + med.getName() + " (Batch " + med.getBatchNo() + ") is EXPIRED.");
                }
                if (med.getStockQty() < item.getQuantity()) {
                    throw new HmsException("Insufficient stock for " + med.getName()
                            + ". Available: " + med.getStockQty() + ", Required: " + item.getQuantity());
                }
                pharmacyDao.deductStock(conn, med.getMedicineId(), item.getQuantity());
            }
            pharmacyDao.markDispensed(conn, prescriptionId, SessionContext.currentUserId());
            rx.setStatus("DISPENSED");
            return rx;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "DISPENSE_RX", "PRESCRIPTION", "RX-" + prescriptionId,
                "Dispensed prescription for " + dispensed.getPatientName());
        return dispensed;
    }
}
