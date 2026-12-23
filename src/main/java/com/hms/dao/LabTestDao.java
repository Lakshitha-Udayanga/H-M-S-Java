package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.HmsException;
import com.hms.model.LabTest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class LabTestDao {

    private static final String BASE_JOIN =
            "SELECT lt.*, p.full_name AS patient_name, p.patient_code, d.full_name AS doctor_name "
            + "FROM lab_tests lt "
            + "JOIN patients p ON lt.patient_id = p.patient_id "
            + "LEFT JOIN doctors d ON lt.ordered_by_doctor_id = d.doctor_id ";

    public List<LabTest> findAll(String statusFilter) {
        StringBuilder sql = new StringBuilder(BASE_JOIN);
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" WHERE lt.status = ?");
        }
        sql.append(" ORDER BY lt.ordered_at DESC");
        List<LabTest> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) ps.setString(1, statusFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading lab tests", ex);
        }
    }

    public List<LabTest> findByPatient(long patientId) {
        String sql = BASE_JOIN + " WHERE lt.patient_id = ? ORDER BY lt.ordered_at DESC";
        List<LabTest> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading patient lab tests", ex);
        }
    }

    public List<LabTest> findUnbilledByPatient(long patientId) {
        String sql = BASE_JOIN + " WHERE lt.patient_id = ? AND lt.is_billed = FALSE ORDER BY lt.ordered_at DESC";
        List<LabTest> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading unbilled lab tests", ex);
        }
    }

    public String generateNextCode() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(lab_test_id), 0) + 1 FROM lab_tests");
             ResultSet rs = ps.executeQuery()) {
            long n = rs.next() ? rs.getLong(1) : 1;
            return String.format("LAB-%d-%03d", Year.now().getValue(), n);
        } catch (SQLException ex) {
            throw new HmsException("Failed generating lab code", ex);
        }
    }

    public LabTest create(LabTest lt) {
        String sql = "INSERT INTO lab_tests (test_code, patient_id, diagnosis_id, ordered_by_doctor_id, test_name, category, fee, status, normal_range, remarks, is_billed) "
                + "VALUES (?,?,?,?,?,?,?,'ORDERED',?,?,FALSE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, lt.getTestCode());
            ps.setLong(2, lt.getPatientId());
            if (lt.getDiagnosisId() != null) ps.setLong(3, lt.getDiagnosisId()); else ps.setNull(3, Types.BIGINT);
            if (lt.getOrderedByDoctorId() != null) ps.setLong(4, lt.getOrderedByDoctorId()); else ps.setNull(4, Types.BIGINT);
            ps.setString(5, lt.getTestName());
            ps.setString(6, lt.getCategory());
            ps.setBigDecimal(7, lt.getFee());
            ps.setString(8, lt.getNormalRange());
            ps.setString(9, lt.getRemarks());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) lt.setLabTestId(keys.getLong(1));
            }
            return lt;
        } catch (SQLException ex) {
            throw new HmsException("Failed ordering lab test: " + ex.getMessage(), ex);
        }
    }

    public void updateResult(long labTestId, String status, String resultValue, String normalRange, String remarks) {
        String sql = "UPDATE lab_tests "
                + "SET status=?, result_value=?, normal_range=?, remarks=?, completed_at=? "
                + "WHERE lab_test_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, resultValue);
            ps.setString(3, normalRange);
            ps.setString(4, remarks);
            if ("COMPLETED".equalsIgnoreCase(status)) {
                ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            } else {
                ps.setNull(5, Types.TIMESTAMP);
            }
            ps.setLong(6, labTestId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed updating lab result: " + ex.getMessage(), ex);
        }
    }

    public void markBilled(Connection conn, long labTestId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE lab_tests SET is_billed=TRUE WHERE lab_test_id=?")) {
            ps.setLong(1, labTestId);
            ps.executeUpdate();
        }
    }

    private LabTest map(ResultSet rs) throws SQLException {
        LabTest lt = new LabTest();
        lt.setLabTestId(rs.getLong("lab_test_id"));
        lt.setTestCode(rs.getString("test_code"));
        lt.setPatientId(rs.getLong("patient_id"));
        long dg = rs.getLong("diagnosis_id");
        if (!rs.wasNull()) lt.setDiagnosisId(dg);
        long doc = rs.getLong("ordered_by_doctor_id");
        if (!rs.wasNull()) lt.setOrderedByDoctorId(doc);
        lt.setTestName(rs.getString("test_name"));
        lt.setCategory(rs.getString("category"));
        lt.setFee(rs.getBigDecimal("fee"));
        lt.setStatus(rs.getString("status"));
        lt.setResultValue(rs.getString("result_value"));
        lt.setNormalRange(rs.getString("normal_range"));
        lt.setRemarks(rs.getString("remarks"));
        Timestamp ord = rs.getTimestamp("ordered_at");
        if (ord != null) lt.setOrderedAt(ord.toLocalDateTime());
        Timestamp comp = rs.getTimestamp("completed_at");
        if (comp != null) lt.setCompletedAt(comp.toLocalDateTime());
        lt.setBilled(rs.getBoolean("is_billed"));
        lt.setPatientName(rs.getString("patient_name"));
        lt.setPatientCode(rs.getString("patient_code"));
        lt.setDoctorName(rs.getString("doctor_name"));
        return lt;
    }
}
