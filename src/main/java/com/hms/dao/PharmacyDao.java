package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.HmsException;
import com.hms.model.Medicine;
import com.hms.model.Prescription;
import com.hms.model.PrescriptionItem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PharmacyDao {

    public List<Medicine> findAllMedicines(String query) {
        StringBuilder sql = new StringBuilder("SELECT * FROM medicines WHERE is_active = TRUE");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(category) LIKE ? OR LOWER(batch_no) LIKE ? OR LOWER(medicine_code) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY name ASC");
        List<Medicine> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapMedicine(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading medicines", ex);
        }
    }

    public Optional<Medicine> findMedicineById(Connection conn, long medId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM medicines WHERE medicine_id = ?")) {
            ps.setLong(1, medId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapMedicine(rs)) : Optional.empty();
            }
        }
    }

    public String generateNextMedicineCode() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(medicine_id), 0) + 1 FROM medicines");
             ResultSet rs = ps.executeQuery()) {
            long n = rs.next() ? rs.getLong(1) : 1;
            return String.format("MED-%03d", n);
        } catch (SQLException ex) {
            throw new HmsException("Failed generating medicine code", ex);
        }
    }

    public Medicine createMedicine(Medicine m) {
        String sql = "INSERT INTO medicines (medicine_code, name, category, batch_no, unit_price, stock_qty, reorder_level, expiry_date, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,TRUE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getMedicineCode());
            ps.setString(2, m.getName());
            ps.setString(3, m.getCategory());
            ps.setString(4, m.getBatchNo());
            ps.setBigDecimal(5, m.getUnitPrice());
            ps.setInt(6, m.getStockQty());
            ps.setInt(7, m.getReorderLevel());
            ps.setDate(8, Date.valueOf(m.getExpiryDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) m.setMedicineId(keys.getLong(1));
            }
            return m;
        } catch (SQLException ex) {
            throw new HmsException("Failed to save medicine: " + ex.getMessage(), ex);
        }
    }

    public void updateMedicine(Medicine m) {
        String sql = "UPDATE medicines "
                + "SET name=?, category=?, batch_no=?, unit_price=?, stock_qty=?, reorder_level=?, expiry_date=? "
                + "WHERE medicine_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getName());
            ps.setString(2, m.getCategory());
            ps.setString(3, m.getBatchNo());
            ps.setBigDecimal(4, m.getUnitPrice());
            ps.setInt(5, m.getStockQty());
            ps.setInt(6, m.getReorderLevel());
            ps.setDate(7, Date.valueOf(m.getExpiryDate()));
            ps.setLong(8, m.getMedicineId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update medicine: " + ex.getMessage(), ex);
        }
    }

    public void deductStock(Connection conn, long medId, int qty) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE medicines SET stock_qty = stock_qty - ? WHERE medicine_id = ?")) {
            ps.setInt(1, qty);
            ps.setLong(2, medId);
            ps.executeUpdate();
        }
    }

    public Prescription createPrescription(Connection conn, Prescription rx) throws SQLException {
        String sql = "INSERT INTO prescriptions (diagnosis_id, patient_id, doctor_id, status, notes) VALUES (?,?,?,'PENDING',?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, rx.getDiagnosisId());
            ps.setLong(2, rx.getPatientId());
            ps.setLong(3, rx.getDoctorId());
            ps.setString(4, rx.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) rx.setPrescriptionId(keys.getLong(1));
            }
        }
        String itemSql = "INSERT INTO prescription_items (prescription_id, medicine_id, dosage, frequency, duration_days, quantity, unit_price, is_billed) "
                + "VALUES (?,?,?,?,?,?,?,FALSE)";
        try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
            for (PrescriptionItem it : rx.getItems()) {
                ps.setLong(1, rx.getPrescriptionId());
                ps.setLong(2, it.getMedicineId());
                ps.setString(3, it.getDosage());
                ps.setString(4, it.getFrequency());
                ps.setInt(5, it.getDurationDays());
                ps.setInt(6, it.getQuantity());
                ps.setBigDecimal(7, it.getUnitPrice());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return rx;
    }

    public List<Prescription> findPrescriptions(String statusFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT rx.*, p.full_name AS patient_name, p.patient_code, p.allergies, d.full_name AS doctor_name "
                + "FROM prescriptions rx "
                + "JOIN patients p ON rx.patient_id = p.patient_id "
                + "JOIN doctors d ON rx.doctor_id = d.doctor_id ");
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" WHERE rx.status = ?");
        }
        sql.append(" ORDER BY rx.prescribed_at DESC");

        List<Prescription> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
                ps.setString(1, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Prescription rx = mapPrescription(rs);
                    rx.setItems(findPrescriptionItems(conn, rx.getPrescriptionId()));
                    list.add(rx);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading prescriptions: " + ex.getMessage(), ex);
        }
    }

    public Optional<Prescription> findPrescriptionById(Connection conn, long rxId) throws SQLException {
        String sql = "SELECT rx.*, p.full_name AS patient_name, p.patient_code, p.allergies, d.full_name AS doctor_name "
                + "FROM prescriptions rx "
                + "JOIN patients p ON rx.patient_id = p.patient_id "
                + "JOIN doctors d ON rx.doctor_id = d.doctor_id "
                + "WHERE rx.prescription_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Prescription rx = mapPrescription(rs);
                rx.setItems(findPrescriptionItems(conn, rxId));
                return Optional.of(rx);
            }
        }
    }

    public List<PrescriptionItem> findPrescriptionItems(Connection conn, long rxId) throws SQLException {
        String sql = "SELECT pi.*, m.name AS medicine_name, m.batch_no "
                + "FROM prescription_items pi "
                + "JOIN medicines m ON pi.medicine_id = m.medicine_id "
                + "WHERE pi.prescription_id = ?";
        List<PrescriptionItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPrescriptionItem(rs));
                }
            }
        }
        return list;
    }

    public List<PrescriptionItem> findUnbilledDispensedItemsByPatient(long patientId) {
        String sql = "SELECT pi.*, m.name AS medicine_name, m.batch_no "
                + "FROM prescription_items pi "
                + "JOIN prescriptions rx ON pi.prescription_id = rx.prescription_id "
                + "JOIN medicines m ON pi.medicine_id = m.medicine_id "
                + "WHERE rx.patient_id = ? AND rx.status = 'DISPENSED' AND pi.is_billed = FALSE";
        List<PrescriptionItem> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapPrescriptionItem(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed fetching unbilled medicines", ex);
        }
    }

    public void markDispensed(Connection conn, long rxId, Long userId) throws SQLException {
        String sql = "UPDATE prescriptions SET status='DISPENSED', dispensed_at=?, dispensed_by=? WHERE prescription_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            if (userId != null) ps.setLong(2, userId); else ps.setNull(2, Types.BIGINT);
            ps.setLong(3, rxId);
            ps.executeUpdate();
        }
    }

    public void markPrescriptionItemBilled(Connection conn, long itemId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE prescription_items SET is_billed=TRUE WHERE item_id=?")) {
            ps.setLong(1, itemId);
            ps.executeUpdate();
        }
    }

    private Medicine mapMedicine(ResultSet rs) throws SQLException {
        Medicine m = new Medicine();
        m.setMedicineId(rs.getLong("medicine_id"));
        m.setMedicineCode(rs.getString("medicine_code"));
        m.setName(rs.getString("name"));
        m.setCategory(rs.getString("category"));
        m.setBatchNo(rs.getString("batch_no"));
        m.setUnitPrice(rs.getBigDecimal("unit_price"));
        m.setStockQty(rs.getInt("stock_qty"));
        m.setReorderLevel(rs.getInt("reorder_level"));
        Date exp = rs.getDate("expiry_date");
        if (exp != null) m.setExpiryDate(exp.toLocalDate());
        m.setActive(rs.getBoolean("is_active"));
        return m;
    }

    private Prescription mapPrescription(ResultSet rs) throws SQLException {
        Prescription rx = new Prescription();
        rx.setPrescriptionId(rs.getLong("prescription_id"));
        rx.setDiagnosisId(rs.getLong("diagnosis_id"));
        rx.setPatientId(rs.getLong("patient_id"));
        rx.setDoctorId(rs.getLong("doctor_id"));
        rx.setStatus(rs.getString("status"));
        rx.setNotes(rs.getString("notes"));
        Timestamp pAt = rs.getTimestamp("prescribed_at");
        if (pAt != null) rx.setPrescribedAt(pAt.toLocalDateTime());
        Timestamp dAt = rs.getTimestamp("dispensed_at");
        if (dAt != null) rx.setDispensedAt(dAt.toLocalDateTime());
        long db = rs.getLong("dispensed_by");
        if (!rs.wasNull()) rx.setDispensedBy(db);
        rx.setPatientName(rs.getString("patient_name"));
        rx.setPatientCode(rs.getString("patient_code"));
        rx.setPatientAllergies(rs.getString("allergies"));
        rx.setDoctorName(rs.getString("doctor_name"));
        return rx;
    }

    private PrescriptionItem mapPrescriptionItem(ResultSet rs) throws SQLException {
        PrescriptionItem it = new PrescriptionItem();
        it.setItemId(rs.getLong("item_id"));
        it.setPrescriptionId(rs.getLong("prescription_id"));
        it.setMedicineId(rs.getLong("medicine_id"));
        it.setDosage(rs.getString("dosage"));
        it.setFrequency(rs.getString("frequency"));
        it.setDurationDays(rs.getInt("duration_days"));
        it.setQuantity(rs.getInt("quantity"));
        it.setUnitPrice(rs.getBigDecimal("unit_price"));
        it.setBilled(rs.getBoolean("is_billed"));
        it.setMedicineName(rs.getString("medicine_name"));
        it.setBatchNo(rs.getString("batch_no"));
        return it;
    }
}
