package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.Appointment;
import com.hms.model.AppointmentStatus;
import com.hms.model.HmsException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AppointmentDao {

    private static final String BASE_JOIN =
            "SELECT a.*, p.full_name AS patient_name, p.patient_code, "
            + "d.full_name AS doctor_name, d.specialization, d.consultation_fee "
            + "FROM appointments a "
            + "JOIN patients p ON a.patient_id = p.patient_id "
            + "JOIN doctors d ON a.doctor_id = d.doctor_id ";

    public List<Appointment> findByDate(LocalDate date, Long doctorId) {
        StringBuilder sql = new StringBuilder(BASE_JOIN + " WHERE a.appointment_date = ?");
        if (doctorId != null) sql.append(" AND a.doctor_id = ?");
        sql.append(" ORDER BY a.token_no ASC, a.time_slot ASC");

        List<Appointment> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setDate(1, Date.valueOf(date));
            if (doctorId != null) ps.setLong(2, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch appointments: " + ex.getMessage(), ex);
        }
    }

    public List<Appointment> findByPatient(long patientId) {
        String sql = BASE_JOIN + " WHERE a.patient_id = ? ORDER BY a.appointment_date DESC, a.appointment_id DESC";
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to load patient appointments", ex);
        }
    }

    public List<Appointment> findUnbilledByPatient(long patientId) {
        String sql = BASE_JOIN + " WHERE a.patient_id = ? AND a.is_billed = FALSE AND a.status <> 'CANCELLED' ORDER BY a.appointment_date DESC";
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to load unbilled consultations", ex);
        }
    }

    public boolean isSlotTaken(long doctorId, LocalDate date, String timeSlot) {
        String sql = "SELECT COUNT(*) FROM appointments WHERE doctor_id=? AND appointment_date=? AND time_slot=? AND status <> 'CANCELLED'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            ps.setString(3, timeSlot);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed checking slot availability", ex);
        }
    }

    public List<String> findBookedSlots(long doctorId, LocalDate date) {
        String sql = "SELECT time_slot FROM appointments WHERE doctor_id=? AND appointment_date=? AND status <> 'CANCELLED'";
        List<String> slots = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) slots.add(rs.getString(1));
            }
            return slots;
        } catch (SQLException ex) {
            throw new HmsException("Failed fetching booked slots", ex);
        }
    }

    public int nextTokenForDoctorAndDate(long doctorId, LocalDate date) {
        String sql = "SELECT COALESCE(MAX(token_no), 0) + 1 FROM appointments WHERE doctor_id=? AND appointment_date=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed generating token number", ex);
        }
    }

    public Appointment create(Appointment a) {
        String sql = "INSERT INTO appointments (token_no, patient_id, doctor_id, appointment_date, time_slot, status, reason, is_billed, created_by) "
                + "VALUES (?,?,?,?,?,?,?,FALSE,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getTokenNo());
            ps.setLong(2, a.getPatientId());
            ps.setLong(3, a.getDoctorId());
            ps.setDate(4, Date.valueOf(a.getAppointmentDate()));
            ps.setString(5, a.getTimeSlot());
            ps.setString(6, a.getStatus().name());
            ps.setString(7, a.getReason());
            if (a.getCreatedBy() != null) ps.setLong(8, a.getCreatedBy()); else ps.setNull(8, Types.BIGINT);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setAppointmentId(keys.getLong(1));
            }
            return a;
        } catch (SQLException ex) {
            throw new HmsException("Failed to book appointment: " + ex.getMessage(), ex);
        }
    }

    public void updateStatus(long appointmentId, AppointmentStatus status) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE appointments SET status=? WHERE appointment_id=?")) {
            ps.setString(1, status.name());
            ps.setLong(2, appointmentId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update appointment status", ex);
        }
    }

    public void markBilled(Connection conn, long appointmentId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE appointments SET is_billed=TRUE WHERE appointment_id=?")) {
            ps.setLong(1, appointmentId);
            ps.executeUpdate();
        }
    }

    public int countOnDate(LocalDate date) {
        String sql = "SELECT COUNT(*) FROM appointments WHERE appointment_date=? AND status <> 'CANCELLED'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            return 0;
        }
    }

    private Appointment map(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setAppointmentId(rs.getLong("appointment_id"));
        a.setTokenNo(rs.getInt("token_no"));
        a.setPatientId(rs.getLong("patient_id"));
        a.setDoctorId(rs.getLong("doctor_id"));
        Date dt = rs.getDate("appointment_date");
        if (dt != null) a.setAppointmentDate(dt.toLocalDate());
        a.setTimeSlot(rs.getString("time_slot"));
        a.setStatus(AppointmentStatus.fromString(rs.getString("status")));
        a.setReason(rs.getString("reason"));
        a.setBilled(rs.getBoolean("is_billed"));
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) a.setCreatedBy(cb);
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) a.setCreatedAt(created.toLocalDateTime());
        a.setPatientName(rs.getString("patient_name"));
        a.setPatientCode(rs.getString("patient_code"));
        a.setDoctorName(rs.getString("doctor_name"));
        a.setDoctorSpecialization(rs.getString("specialization"));
        a.setConsultationFee(rs.getBigDecimal("consultation_fee"));
        return a;
    }
}
