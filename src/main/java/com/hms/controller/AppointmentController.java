package com.hms.controller;

import com.hms.model.Appointment;
import com.hms.model.AppointmentStatus;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.service.AppointmentService;
import com.hms.service.DoctorStaffService;
import com.hms.service.PatientService;

import java.time.LocalDate;
import java.util.List;

public class AppointmentController {
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorStaffService doctorService;

    public AppointmentController(AppointmentService appointmentService, PatientService patientService,
                                 DoctorStaffService doctorService) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    public List<Patient> listPatients() {
        return patientService.searchPatients(null, "ALL");
    }

    public List<Doctor> listDoctors() {
        return doctorService.listDoctors(null);
    }

    public List<AppointmentService.TimeSlotOption> loadSlots(long doctorId, LocalDate date) {
        return appointmentService.getAvailableSlots(doctorId, date);
    }

    public List<Appointment> loadAppointments(LocalDate date, Long doctorId) {
        return appointmentService.getAppointmentsForDate(date, doctorId);
    }

    public Appointment book(long patientId, long doctorId, LocalDate date, String timeSlot, String reason) {
        return appointmentService.bookAppointment(patientId, doctorId, date, timeSlot, reason);
    }

    public void updateStatus(long appointmentId, AppointmentStatus status) {
        appointmentService.updateStatus(appointmentId, status);
    }
}
