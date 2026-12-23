package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.Admission;
import com.hms.model.Bed;
import com.hms.model.BedStatus;
import com.hms.model.HmsException;
import com.hms.model.Ward;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WardBedDao {

    public List<Ward> findAllWards() {
        String sql = "SELECT * FROM wards WHERE is_active = TRUE ORDER BY ward_id ASC";
        List<Ward> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Ward w = new Ward();
                w.setWardId(rs.getLong("ward_id"));
                w.setWardCode(rs.getString("ward_code"));
                w.setWardName(rs.getString("ward_name"));
                w.setWardType(rs.getString("ward_type"));
                w.setDailyRate(rs.getBigDecimal("daily_rate"));
                w.setFloorNo(rs.getString("floor_no"));
                w.setActive(rs.getBoolean("is_active"));
                list.add(w);
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch wards", ex);
        }
    }

    public List<Bed> findAllBedsWithOccupancy(Long wardIdFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT b.bed_id, b.ward_id, b.bed_number, b.status, "
                + "w.ward_name, w.ward_type, w.daily_rate, "
                + "a.admission_id, p.patient_id, p.full_name AS patient_name, p.patient_code "
                + "FROM beds b "
                + "JOIN wards w ON b.ward_id = w.ward_id "
                + "LEFT JOIN admissions a ON a.bed_id = b.bed_id AND a.status = 'ADMITTED' "
                + "LEFT JOIN patients p ON a.patient_id = p.patient_id "
                + "WHERE w.is_active = TRUE ");
        if (wardIdFilter != null) sql.append(" AND b.ward_id = ?");
        sql.append(" ORDER BY w.ward_id ASC, b.bed_number ASC");

        List<Bed> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (wardIdFilter != null) ps.setLong(1, wardIdFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Bed b = new Bed();
                    b.setBedId(rs.getLong("bed_id"));
                    b.setWardId(rs.getLong("ward_id"));
                    b.setBedNumber(rs.getString("bed_number"));
                    b.setStatus(BedStatus.fromString(rs.getString("status")));
                    b.setWardName(rs.getString("ward_name"));
                    b.setWardType(rs.getString("ward_type"));
                    b.setDailyRate(rs.getBigDecimal("daily_rate"));
                    long admId = rs.getLong("admission_id");
                    if (!rs.wasNull()) b.setActiveAdmissionId(admId);
                    long pid = rs.getLong("patient_id");
                    if (!rs.wasNull()) b.setOccupiedByPatientId(pid);
                    b.setOccupiedByPatientName(rs.getString("patient_name"));
                    b.setOccupiedByPatientCode(rs.getString("patient_code"));
                    list.add(b);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch ward beds: " + ex.getMessage(), ex);
        }
    }

    public Optional<Bed> findBedById(Connection conn, long bedId) throws SQLException {
        String sql = "SELECT b.*, w.ward_name, w.ward_type, w.daily_rate "
                + "FROM beds b JOIN wards w ON b.ward_id = w.ward_id "
                + "WHERE b.bed_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bedId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Bed b = new Bed();
                b.setBedId(rs.getLong("bed_id"));
                b.setWardId(rs.getLong("ward_id"));
                b.setBedNumber(rs.getString("bed_number"));
                b.setStatus(BedStatus.fromString(rs.getString("status")));
                b.setWardName(rs.getString("ward_name"));
                b.setWardType(rs.getString("ward_type"));
                b.setDailyRate(rs.getBigDecimal("daily_rate"));
                return Optional.of(b);
            }
        }
    }

    public void updateBedStatus(Connection conn, long bedId, BedStatus status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE beds SET status=? WHERE bed_id=?")) {
            ps.setString(1, status.name());
            ps.setLong(2, bedId);
            ps.executeUpdate();
        }
    }

    public String generateNextAdmissionCode(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(admission_id), 0) + 1 FROM admissions");
             ResultSet rs = ps.executeQuery()) {
            long next = rs.next() ? rs.getLong(1) : 1;
            return String.format("ADM-%d-%03d", Year.now().getValue(), next);
        }
    }

    public Admission createAdmission(Connection conn, Admission a) throws SQLException {
        String sql = "INSERT INTO admissions (admission_code, patient_id, bed_id, attending_doctor_id, admitted_at, admission_reason, status, is_billed) "
                + "VALUES (?,?,?,?,?,?,'ADMITTED',FALSE)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getAdmissionCode());
            ps.setLong(2, a.getPatientId());
            ps.setLong(3, a.getBedId());
            ps.setLong(4, a.getAttendingDoctorId());
            ps.setTimestamp(5, Timestamp.valueOf(a.getAdmittedAt() != null ? a.getAdmittedAt() : LocalDateTime.now()));
            ps.setString(6, a.getAdmissionReason());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setAdmissionId(keys.getLong(1));
            }
            return a;
        }
    }

    public Optional<Admission> findAdmissionById(Connection conn, long admissionId) throws SQLException {
        String sql = admissionSelect() + " WHERE a.admission_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, admissionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAdmission(rs)) : Optional.empty();
            }
        }
    }

    public boolean hasActiveAdmission(Connection conn, long patientId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM admissions WHERE patient_id=? AND status='ADMITTED'")) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void dischargeAdmission(Connection conn, long admissionId, String summary) throws SQLException {
        String sql = "UPDATE admissions SET status='DISCHARGED', discharged_at=?, discharge_summary=? WHERE admission_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, summary);
            ps.setLong(3, admissionId);
            ps.executeUpdate();
        }
    }

    public void markAdmissionBilled(Connection conn, long admissionId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE admissions SET is_billed=TRUE WHERE admission_id=?")) {
            ps.setLong(1, admissionId);
            ps.executeUpdate();
        }
    }

    public List<Admission> findActiveAdmissions() {
        return queryAdmissions(admissionSelect() + " WHERE a.status = 'ADMITTED' ORDER BY a.admitted_at DESC", null);
    }

    public List<Admission> findAdmissionsByPatient(long patientId) {
        return queryAdmissions(admissionSelect() + " WHERE a.patient_id = ? ORDER BY a.admitted_at DESC", patientId);
    }

    public List<Admission> findUnbilledAdmissionsByPatient(long patientId) {
        return queryAdmissions(admissionSelect() + " WHERE a.patient_id = ? AND a.is_billed = FALSE ORDER BY a.admitted_at DESC", patientId);
    }

    private List<Admission> queryAdmissions(String sql, Long param) {
        List<Admission> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapAdmission(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed querying admissions: " + ex.getMessage(), ex);
        }
    }

    private String admissionSelect() {
        return "SELECT a.*, p.full_name AS patient_name, p.patient_code, "
                + "b.bed_number, w.ward_name, w.daily_rate, d.full_name AS doctor_name "
                + "FROM admissions a "
                + "JOIN patients p ON a.patient_id = p.patient_id "
                + "JOIN beds b ON a.bed_id = b.bed_id "
                + "JOIN wards w ON b.ward_id = w.ward_id "
                + "JOIN doctors d ON a.attending_doctor_id = d.doctor_id ";
    }

    private Admission mapAdmission(ResultSet rs) throws SQLException {
        Admission a = new Admission();
        a.setAdmissionId(rs.getLong("admission_id"));
        a.setAdmissionCode(rs.getString("admission_code"));
        a.setPatientId(rs.getLong("patient_id"));
        a.setBedId(rs.getLong("bed_id"));
        a.setAttendingDoctorId(rs.getLong("attending_doctor_id"));
        Timestamp adm = rs.getTimestamp("admitted_at");
        if (adm != null) a.setAdmittedAt(adm.toLocalDateTime());
        Timestamp dis = rs.getTimestamp("discharged_at");
        if (dis != null) a.setDischargedAt(dis.toLocalDateTime());
        a.setAdmissionReason(rs.getString("admission_reason"));
        a.setDischargeSummary(rs.getString("discharge_summary"));
        a.setStatus(rs.getString("status"));
        a.setBilled(rs.getBoolean("is_billed"));
        a.setPatientName(rs.getString("patient_name"));
        a.setPatientCode(rs.getString("patient_code"));
        a.setBedNumber(rs.getString("bed_number"));
        a.setWardName(rs.getString("ward_name"));
        a.setWardDailyRate(rs.getBigDecimal("daily_rate"));
        a.setDoctorName(rs.getString("doctor_name"));
        return a;
    }
}
