package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.Diagnosis;
import com.hms.model.HmsException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class DiagnosisDao {

    private static final String BASE_JOIN =
            "SELECT dg.*, p.full_name AS patient_name, p.patient_code, d.full_name AS doctor_name "
            + "FROM diagnoses dg "
            + "JOIN patients p ON dg.patient_id = p.patient_id "
            + "JOIN doctors d ON dg.doctor_id = d.doctor_id ";

    public Diagnosis create(Connection conn, Diagnosis dg) throws SQLException {
        String sql = "INSERT INTO diagnoses (patient_id, doctor_id, appointment_id, admission_id, "
                + "bp_systolic, bp_diastolic, temperature_c, pulse_bpm, "
                + "weight_kg, height_cm, symptoms, diagnosis_notes, follow_up_date) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, dg.getPatientId());
            ps.setLong(2, dg.getDoctorId());
            if (dg.getAppointmentId() != null) ps.setLong(3, dg.getAppointmentId()); else ps.setNull(3, Types.BIGINT);
            if (dg.getAdmissionId() != null) ps.setLong(4, dg.getAdmissionId()); else ps.setNull(4, Types.BIGINT);
            if (dg.getBpSystolic() != null) ps.setInt(5, dg.getBpSystolic()); else ps.setNull(5, Types.INTEGER);
            if (dg.getBpDiastolic() != null) ps.setInt(6, dg.getBpDiastolic()); else ps.setNull(6, Types.INTEGER);
            if (dg.getTemperatureC() != null) ps.setBigDecimal(7, dg.getTemperatureC()); else ps.setNull(7, Types.DECIMAL);
            if (dg.getPulseBpm() != null) ps.setInt(8, dg.getPulseBpm()); else ps.setNull(8, Types.INTEGER);
            if (dg.getWeightKg() != null) ps.setBigDecimal(9, dg.getWeightKg()); else ps.setNull(9, Types.DECIMAL);
            if (dg.getHeightCm() != null) ps.setBigDecimal(10, dg.getHeightCm()); else ps.setNull(10, Types.DECIMAL);
            ps.setString(11, dg.getSymptoms());
            ps.setString(12, dg.getDiagnosisNotes());
            if (dg.getFollowUpDate() != null) ps.setDate(13, Date.valueOf(dg.getFollowUpDate())); else ps.setNull(13, Types.DATE);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) dg.setDiagnosisId(keys.getLong(1));
            }
            return dg;
        }
    }

    public List<Diagnosis> findByPatient(long patientId) {
        String sql = BASE_JOIN + " WHERE dg.patient_id = ? ORDER BY dg.diagnosed_at DESC";
        List<Diagnosis> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading diagnoses", ex);
        }
    }

    public List<Diagnosis> findRecent(int limit) {
        String sql = BASE_JOIN + " ORDER BY dg.diagnosed_at DESC LIMIT ?";
        List<Diagnosis> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(10, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading recent diagnoses", ex);
        }
    }

    private Diagnosis map(ResultSet rs) throws SQLException {
        Diagnosis dg = new Diagnosis();
        dg.setDiagnosisId(rs.getLong("diagnosis_id"));
        dg.setPatientId(rs.getLong("patient_id"));
        dg.setDoctorId(rs.getLong("doctor_id"));
        long aid = rs.getLong("appointment_id");
        if (!rs.wasNull()) dg.setAppointmentId(aid);
        long admid = rs.getLong("admission_id");
        if (!rs.wasNull()) dg.setAdmissionId(admid);
        int sys = rs.getInt("bp_systolic");
        if (!rs.wasNull()) dg.setBpSystolic(sys);
        int dia = rs.getInt("bp_diastolic");
        if (!rs.wasNull()) dg.setBpDiastolic(dia);
        dg.setTemperatureC(rs.getBigDecimal("temperature_c"));
        int pulse = rs.getInt("pulse_bpm");
        if (!rs.wasNull()) dg.setPulseBpm(pulse);
        dg.setWeightKg(rs.getBigDecimal("weight_kg"));
        dg.setHeightCm(rs.getBigDecimal("height_cm"));
        dg.setSymptoms(rs.getString("symptoms"));
        dg.setDiagnosisNotes(rs.getString("diagnosis_notes"));
        Date fu = rs.getDate("follow_up_date");
        if (fu != null) dg.setFollowUpDate(fu.toLocalDate());
        Timestamp dt = rs.getTimestamp("diagnosed_at");
        if (dt != null) dg.setDiagnosedAt(dt.toLocalDateTime());
        dg.setPatientName(rs.getString("patient_name"));
        dg.setPatientCode(rs.getString("patient_code"));
        dg.setDoctorName(rs.getString("doctor_name"));
        return dg;
    }
}
