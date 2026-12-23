package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.BloodGroup;
import com.hms.model.Doctor;
import com.hms.model.Gender;
import com.hms.model.HmsException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DoctorDao {

    public List<Doctor> findAllActive(String query) {
        StringBuilder sql = new StringBuilder("SELECT * FROM doctors WHERE is_active = TRUE");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(full_name) LIKE ? OR LOWER(specialization) LIKE ? OR LOWER(nic_no) LIKE ? OR LOWER(doctor_code) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY full_name ASC");
        List<Doctor> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch doctors: " + ex.getMessage(), ex);
        }
    }

    public Optional<Doctor> findById(long doctorId) {
        String sql = "SELECT * FROM doctors WHERE doctor_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed to find doctor: " + ex.getMessage(), ex);
        }
    }

    public String generateNextCode() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(doctor_id), 0) + 1001 FROM doctors");
             ResultSet rs = ps.executeQuery()) {
            long num = rs.next() ? rs.getLong(1) : 1001;
            return "DOC-" + num;
        } catch (SQLException ex) {
            throw new HmsException("Failed generating doctor code", ex);
        }
    }

    public Doctor create(Doctor d) {
        String sql = "INSERT INTO doctors (doctor_code, user_id, nic_no, full_name, gender, blood_group, specialization, "
                + "license_no, consultation_fee, contact_no, email, address, visiting_days, "
                + "visit_start_time, visit_end_time, joining_date, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,TRUE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, d.getDoctorCode());
            if (d.getUserId() != null) ps.setLong(2, d.getUserId()); else ps.setNull(2, Types.BIGINT);
            ps.setString(3, d.getNicNo());
            ps.setString(4, d.getFullName());
            ps.setString(5, d.getGender().name());
            ps.setString(6, d.getBloodGroup().getLabel());
            ps.setString(7, d.getSpecialization());
            ps.setString(8, d.getLicenseNo());
            ps.setBigDecimal(9, d.getConsultationFee());
            ps.setString(10, d.getContactNo());
            ps.setString(11, d.getEmail());
            ps.setString(12, d.getAddress());
            ps.setString(13, d.getVisitingDays());
            ps.setTime(14, Time.valueOf(d.getVisitStartTime()));
            ps.setTime(15, Time.valueOf(d.getVisitEndTime()));
            ps.setDate(16, Date.valueOf(d.getJoiningDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) d.setDoctorId(keys.getLong(1));
            }
            return d;
        } catch (SQLException ex) {
            throw new HmsException("Failed to create doctor (NIC may already exist): " + ex.getMessage(), ex);
        }
    }

    public void update(Doctor d) {
        String sql = "UPDATE doctors "
                + "SET nic_no=?, full_name=?, gender=?, blood_group=?, specialization=?, license_no=?, "
                + "consultation_fee=?, contact_no=?, email=?, address=?, visiting_days=?, "
                + "visit_start_time=?, visit_end_time=?, joining_date=? "
                + "WHERE doctor_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.getNicNo());
            ps.setString(2, d.getFullName());
            ps.setString(3, d.getGender().name());
            ps.setString(4, d.getBloodGroup().getLabel());
            ps.setString(5, d.getSpecialization());
            ps.setString(6, d.getLicenseNo());
            ps.setBigDecimal(7, d.getConsultationFee());
            ps.setString(8, d.getContactNo());
            ps.setString(9, d.getEmail());
            ps.setString(10, d.getAddress());
            ps.setString(11, d.getVisitingDays());
            ps.setTime(12, Time.valueOf(d.getVisitStartTime()));
            ps.setTime(13, Time.valueOf(d.getVisitEndTime()));
            ps.setDate(14, Date.valueOf(d.getJoiningDate()));
            ps.setLong(15, d.getDoctorId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update doctor: " + ex.getMessage(), ex);
        }
    }

    public void softDelete(long doctorId) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE doctors SET is_active = FALSE WHERE doctor_id = ?")) {
            ps.setLong(1, doctorId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to deactivate doctor: " + ex.getMessage(), ex);
        }
    }

    private Doctor map(ResultSet rs) throws SQLException {
        Doctor d = new Doctor();
        d.setDoctorId(rs.getLong("doctor_id"));
        d.setDoctorCode(rs.getString("doctor_code"));
        long uid = rs.getLong("user_id");
        if (!rs.wasNull()) d.setUserId(uid);
        d.setNicNo(rs.getString("nic_no"));
        d.setFullName(rs.getString("full_name"));
        d.setGender(Gender.fromString(rs.getString("gender")));
        d.setBloodGroup(BloodGroup.fromLabel(rs.getString("blood_group")));
        d.setSpecialization(rs.getString("specialization"));
        d.setLicenseNo(rs.getString("license_no"));
        d.setConsultationFee(rs.getBigDecimal("consultation_fee"));
        d.setContactNo(rs.getString("contact_no"));
        d.setEmail(rs.getString("email"));
        d.setAddress(rs.getString("address"));
        d.setVisitingDays(rs.getString("visiting_days"));
        Time st = rs.getTime("visit_start_time");
        if (st != null) d.setVisitStartTime(st.toLocalTime());
        Time et = rs.getTime("visit_end_time");
        if (et != null) d.setVisitEndTime(et.toLocalTime());
        Date jd = rs.getDate("joining_date");
        if (jd != null) d.setJoiningDate(jd.toLocalDate());
        d.setActive(rs.getBoolean("is_active"));
        return d;
    }
}
