package com.hms.service;

import com.hms.config.DatabaseManager;
import com.hms.dao.AuditLogDao;
import com.hms.dao.WardBedDao;
import com.hms.model.Admission;
import com.hms.model.Bed;
import com.hms.model.BedStatus;
import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.model.Ward;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.time.LocalDateTime;
import java.util.List;

public class WardService {
    private final WardBedDao wardBedDao;
    private final AuditLogDao auditLogDao;

    public WardService() {
        this(new WardBedDao(), new AuditLogDao());
    }

    public WardService(WardBedDao wardBedDao, AuditLogDao auditLogDao) {
        this.wardBedDao = wardBedDao;
        this.auditLogDao = auditLogDao;
    }

    public List<Ward> listWards() {
        return wardBedDao.findAllWards();
    }

    public List<Bed> listBeds(Long wardIdFilter) {
        return wardBedDao.findAllBedsWithOccupancy(wardIdFilter);
    }

    public List<Admission> listActiveAdmissions() {
        return wardBedDao.findActiveAdmissions();
    }

    public Admission admitPatient(long patientId, long bedId, long doctorId, String reason) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.DOCTOR, Role.NURSE, Role.RECEPTIONIST);
        String cleanReason = ValidationUtil.requireNonBlank(reason, "Admission Reason");

        Admission saved = DatabaseManager.executeInTransaction(conn -> {
            if (wardBedDao.hasActiveAdmission(conn, patientId)) {
                throw new HmsException("This patient is already currently admitted to a ward bed.");
            }
            Bed bed = wardBedDao.findBedById(conn, bedId)
                    .orElseThrow(() -> new HmsException("Selected bed does not exist."));
            if (bed.getStatus() != BedStatus.AVAILABLE) {
                throw new HmsException("Bed " + bed.getBedNumber() + " is not available (" + bed.getStatus().getLabel() + ").");
            }
            Admission adm = new Admission();
            adm.setAdmissionCode(wardBedDao.generateNextAdmissionCode(conn));
            adm.setPatientId(patientId);
            adm.setBedId(bedId);
            adm.setAttendingDoctorId(doctorId);
            adm.setAdmittedAt(LocalDateTime.now());
            adm.setAdmissionReason(cleanReason);

            Admission created = wardBedDao.createAdmission(conn, adm);
            wardBedDao.updateBedStatus(conn, bedId, BedStatus.OCCUPIED);
            return created;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ADMIT_PATIENT", "ADMISSION", saved.getAdmissionCode(),
                "Admitted patient #" + patientId + " to bed #" + bedId);
        return saved;
    }

    public Admission dischargePatient(long admissionId, String dischargeSummary) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.DOCTOR, Role.NURSE);
        String summary = ValidationUtil.requireNonBlank(dischargeSummary, "Discharge Summary");

        Admission discharged = DatabaseManager.executeInTransaction(conn -> {
            Admission adm = wardBedDao.findAdmissionById(conn, admissionId)
                    .orElseThrow(() -> new HmsException("Admission record not found."));
            if (!"ADMITTED".equalsIgnoreCase(adm.getStatus())) {
                throw new HmsException("Patient is already discharged.");
            }
            wardBedDao.dischargeAdmission(conn, admissionId, summary);
            wardBedDao.updateBedStatus(conn, adm.getBedId(), BedStatus.AVAILABLE);
            adm.setStatus("DISCHARGED");
            adm.setDischargedAt(LocalDateTime.now());
            adm.setDischargeSummary(summary);
            return adm;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "DISCHARGE_PATIENT", "ADMISSION", discharged.getAdmissionCode(),
                "Discharged " + discharged.getPatientName() + " from bed " + discharged.getBedNumber());
        return discharged;
    }

    public void setBedMaintenance(long bedId, boolean underMaintenance) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.NURSE);
        DatabaseManager.executeInTransaction(conn -> {
            Bed bed = wardBedDao.findBedById(conn, bedId)
                    .orElseThrow(() -> new HmsException("Bed not found."));
            if (bed.getStatus() == BedStatus.OCCUPIED) {
                throw new HmsException("Cannot change status of an occupied bed. Discharge patient first.");
            }
            wardBedDao.updateBedStatus(conn, bedId, underMaintenance ? BedStatus.MAINTENANCE : BedStatus.AVAILABLE);
            return null;
        });
    }
}
