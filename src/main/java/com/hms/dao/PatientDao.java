package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.BloodGroup;
import com.hms.model.Gender;
import com.hms.model.HmsException;
import com.hms.model.Patient;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PatientDao {

    private static final String BASE_SELECT =
            "SELECT p.*, "
            + "(SELECT CONCAT(w.ward_name, ' - ', b.bed_number) "
            + " FROM admissions a "
            + " JOIN beds b ON a.bed_id = b.bed_id "
            + " JOIN wards w ON b.ward_id = w.ward_id "
            + " WHERE a.patient_id = p.patient_id AND a.status = 'ADMITTED' "
            + " ORDER BY a.admission_id DESC LIMIT 1) AS active_ward_bed, "
            + "(SELECT COUNT(*) FROM appointments ap "
            + " WHERE ap.patient_id = p.patient_id "
            + "   AND ap.appointment_date = CURRENT_DATE "
            + "   AND ap.status <> 'CANCELLED') AS today_opd_count "
            + "FROM patients p "
            + "WHERE p.is_active = TRUE";

    public List<Patient> findAllActive() {
        return search(null, "ALL");
    }

    public List<Patient> search(String query, String filterMode) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> params = new ArrayList<>();

        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(p.full_name) LIKE ? OR LOWER(p.nic_no) LIKE ? OR LOWER(p.patient_code) LIKE ? OR p.contact_no LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add("%" + query.trim() + "%");
        }

        if ("ADMITTED".equalsIgnoreCase(filterMode)) {
            sql.append(" AND EXISTS (SELECT 1 FROM admissions a WHERE a.patient_id = p.patient_id AND a.status = 'ADMITTED')");
        } else if ("OPD_TODAY".equalsIgnoreCase(filterMode)) {
            sql.append(" AND EXISTS (SELECT 1 FROM appointments ap WHERE ap.patient_id = p.patient_id AND ap.appointment_date = CURRENT_DATE AND ap.status <> 'CANCELLED')");
        } else if ("ALLERGY".equalsIgnoreCase(filterMode)) {
            sql.append(" AND p.allergies IS NOT NULL AND TRIM(p.allergies) <> '' AND LOWER(TRIM(p.allergies)) <> 'none'");
        }

        sql.append(" ORDER BY p.patient_id DESC");

        List<Patient> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to search patients: " + ex.getMessage(), ex);
        }
    }

    public Optional<Patient> findById(long patientId) {
        String sql = BASE_SELECT + " AND p.patient_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed to find patient: " + ex.getMessage(), ex);
        }
    }

    public Optional<Patient> findByNic(String nicNo) {
        String sql = BASE_SELECT + " AND UPPER(p.nic_no) = UPPER(?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nicNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed to look up patient by NIC: " + ex.getMessage(), ex);
        }
    }

    public String generateNextCode() {
        String sql = "SELECT COALESCE(MAX(patient_id), 0) + 1 FROM patients";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            long next = rs.next() ? rs.getLong(1) : 1;
            return String.format("PAT-%d-%04d", Year.now().getValue(), next);
        } catch (SQLException ex) {
            throw new HmsException("Failed to generate patient code: " + ex.getMessage(), ex);
        }
    }

    public Patient create(Patient p) {
        String sql = "INSERT INTO patients (patient_code, nic_no, full_name, date_of_birth, gender, blood_group, "
                + "contact_no, emergency_contact, address, allergies, chronic_conditions, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,TRUE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPatientCode());
            ps.setString(2, p.getNicNo());
            ps.setString(3, p.getFullName());
            ps.setDate(4, Date.valueOf(p.getDateOfBirth()));
            ps.setString(5, p.getGender().name());
            ps.setString(6, p.getBloodGroup().getLabel());
            ps.setString(7, p.getContactNo());
            ps.setString(8, p.getEmergencyContact());
            ps.setString(9, p.getAddress());
            ps.setString(10, p.getAllergies());
            ps.setString(11, p.getChronicConditions());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) p.setPatientId(keys.getLong(1));
            }
            return p;
        } catch (SQLException ex) {
            throw new HmsException("Failed to register patient (NIC may already exist): " + ex.getMessage(), ex);
        }
    }

    public void update(Patient p) {
        String sql = "UPDATE patients "
                + "SET nic_no=?, full_name=?, date_of_birth=?, gender=?, blood_group=?, "
                + "contact_no=?, emergency_contact=?, address=?, allergies=?, chronic_conditions=? "
                + "WHERE patient_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getNicNo());
            ps.setString(2, p.getFullName());
            ps.setDate(3, Date.valueOf(p.getDateOfBirth()));
            ps.setString(4, p.getGender().name());
            ps.setString(5, p.getBloodGroup().getLabel());
            ps.setString(6, p.getContactNo());
            ps.setString(7, p.getEmergencyContact());
            ps.setString(8, p.getAddress());
            ps.setString(9, p.getAllergies());
            ps.setString(10, p.getChronicConditions());
            ps.setLong(11, p.getPatientId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update patient: " + ex.getMessage(), ex);
        }
    }

    public void softDelete(long patientId) {
        String sql = "UPDATE patients SET is_active = FALSE WHERE patient_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to archive patient record: " + ex.getMessage(), ex);
        }
    }

    public int countActive() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM patients WHERE is_active = TRUE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new HmsException("Failed counting patients", ex);
        }
    }

    private Patient map(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setPatientId(rs.getLong("patient_id"));
        p.setPatientCode(rs.getString("patient_code"));
        p.setNicNo(rs.getString("nic_no"));
        p.setFullName(rs.getString("full_name"));
        Date dob = rs.getDate("date_of_birth");
        if (dob != null) p.setDateOfBirth(dob.toLocalDate());
        p.setGender(Gender.fromString(rs.getString("gender")));
        p.setBloodGroup(BloodGroup.fromLabel(rs.getString("blood_group")));
        p.setContactNo(rs.getString("contact_no"));
        p.setEmergencyContact(rs.getString("emergency_contact"));
        p.setAddress(rs.getString("address"));
        p.setAllergies(rs.getString("allergies"));
        p.setChronicConditions(rs.getString("chronic_conditions"));
        Timestamp reg = rs.getTimestamp("registered_at");
        if (reg != null) p.setRegisteredAt(reg.toLocalDateTime());
        p.setActive(rs.getBoolean("is_active"));

        String wardBed = rs.getString("active_ward_bed");
        int todayOpd = rs.getInt("today_opd_count");
        p.setActiveWardBed(wardBed);
        if (wardBed != null && !wardBed.trim().isEmpty()) {
            p.setCurrentCareStatus("Admitted");
        } else if (todayOpd > 0) {
            p.setCurrentCareStatus("OPD Today");
        } else {
            p.setCurrentCareStatus("Outpatient");
        }
        return p;
    }
}
