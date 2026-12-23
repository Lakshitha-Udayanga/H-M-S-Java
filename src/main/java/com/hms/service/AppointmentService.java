package com.hms.service;

import com.hms.dao.AppointmentDao;
import com.hms.dao.AuditLogDao;
import com.hms.dao.DoctorDao;
import com.hms.model.Appointment;
import com.hms.model.AppointmentStatus;
import com.hms.model.Doctor;
import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.util.DateUtil;
import com.hms.util.SessionContext;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppointmentService {
    private final AppointmentDao appointmentDao;
    private final DoctorDao doctorDao;
    private final AuditLogDao auditLogDao;

    public static final class TimeSlotOption {
        private final String slotLabel;
        private final boolean booked;

        public TimeSlotOption(String slotLabel, boolean booked) {
            this.slotLabel = slotLabel;
            this.booked = booked;
        }

        public String slotLabel() { return slotLabel; }
        public boolean booked() { return booked; }

        @Override
        public String toString() {
            return booked ? slotLabel + " (Booked)" : slotLabel + " (Available)";
        }
    }

    public AppointmentService() {
        this(new AppointmentDao(), new DoctorDao(), new AuditLogDao());
    }

    public AppointmentService(AppointmentDao appointmentDao, DoctorDao doctorDao, AuditLogDao auditLogDao) {
        this.appointmentDao = appointmentDao;
        this.doctorDao = doctorDao;
        this.auditLogDao = auditLogDao;
    }

    public List<Appointment> getAppointmentsForDate(LocalDate date, Long doctorId) {
        return appointmentDao.findByDate(date != null ? date : LocalDate.now(), doctorId);
    }

    public List<TimeSlotOption> getAvailableSlots(long doctorId, LocalDate date) {
        Doctor doc = doctorDao.findById(doctorId)
                .orElseThrow(() -> new HmsException("Doctor not found."));
        LocalTime start = doc.getVisitStartTime() != null ? doc.getVisitStartTime() : LocalTime.of(8, 30);
        LocalTime end = doc.getVisitEndTime() != null ? doc.getVisitEndTime() : LocalTime.of(16, 30);

        Set<String> booked = new HashSet<>(appointmentDao.findBookedSlots(doctorId, date));
        List<TimeSlotOption> options = new ArrayList<>();
        LocalTime cursor = start;
        while (cursor.isBefore(end)) {
            String label = cursor.format(DateUtil.TIME_24);
            options.add(new TimeSlotOption(label, booked.contains(label)));
            cursor = cursor.plusMinutes(30);
        }
        return options;
    }

    public Appointment bookAppointment(long patientId, long doctorId, LocalDate date, String timeSlot, String reason) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new HmsException("Appointment date must be today or a future date.");
        }
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            throw new HmsException("Please select an available time slot.");
        }
        if (appointmentDao.isSlotTaken(doctorId, date, timeSlot)) {
            throw new HmsException("Schedule conflict: slot " + timeSlot + " is already booked for this doctor.");
        }
        int token = appointmentDao.nextTokenForDoctorAndDate(doctorId, date);
        Appointment a = new Appointment();
        a.setTokenNo(token);
        a.setPatientId(patientId);
        a.setDoctorId(doctorId);
        a.setAppointmentDate(date);
        a.setTimeSlot(timeSlot);
        a.setStatus(AppointmentStatus.SCHEDULED);
        a.setReason(reason != null ? reason.trim() : "");
        a.setCreatedBy(SessionContext.currentUserId());
        Appointment saved = appointmentDao.create(a);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "BOOK_APPOINTMENT", "APPOINTMENT", "#" + saved.getTokenNo(),
                "Booked patient #" + patientId + " with doctor #" + doctorId + " on " + date + " at " + timeSlot);
        return saved;
    }

    public void updateStatus(long appointmentId, AppointmentStatus newStatus) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.NURSE);
        appointmentDao.updateStatus(appointmentId, newStatus);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "UPDATE_APPT_STATUS", "APPOINTMENT", String.valueOf(appointmentId),
                "Changed status to " + newStatus.name());
    }
}
