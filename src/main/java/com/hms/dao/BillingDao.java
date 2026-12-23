package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.HmsException;
import com.hms.model.Invoice;
import com.hms.model.InvoiceItem;
import com.hms.model.Payment;
import com.hms.model.PaymentMethod;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BillingDao {

    private static final String INVOICE_JOIN =
            "SELECT i.*, p.full_name AS patient_name, p.patient_code, p.nic_no, p.contact_no "
            + "FROM invoices i "
            + "JOIN patients p ON i.patient_id = p.patient_id ";

    public String generateNextInvoiceNo(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(invoice_id), 0) + 1 FROM invoices");
             ResultSet rs = ps.executeQuery()) {
            long n = rs.next() ? rs.getLong(1) : 1;
            return String.format("INV-%d-%04d", Year.now().getValue(), n);
        }
    }

    public Invoice createInvoice(Connection conn, Invoice inv) throws SQLException {
        String sql = "INSERT INTO invoices (invoice_no, patient_id, admission_id, subtotal, discount, tax_amount, "
                + "total_amount, paid_amount, status, notes, created_by) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, inv.getInvoiceNo());
            ps.setLong(2, inv.getPatientId());
            if (inv.getAdmissionId() != null) ps.setLong(3, inv.getAdmissionId()); else ps.setNull(3, Types.BIGINT);
            ps.setBigDecimal(4, inv.getSubtotal());
            ps.setBigDecimal(5, inv.getDiscount());
            ps.setBigDecimal(6, inv.getTaxAmount());
            ps.setBigDecimal(7, inv.getTotalAmount());
            ps.setBigDecimal(8, inv.getPaidAmount());
            ps.setString(9, inv.getStatus());
            ps.setString(10, inv.getNotes());
            if (inv.getCreatedBy() != null) ps.setLong(11, inv.getCreatedBy()); else ps.setNull(11, Types.BIGINT);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) inv.setInvoiceId(keys.getLong(1));
            }
        }

        String itemSql = "INSERT INTO invoice_items (invoice_id, item_type, reference_id, description, quantity, unit_price, line_total) "
                + "VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
            for (InvoiceItem it : inv.getItems()) {
                ps.setLong(1, inv.getInvoiceId());
                ps.setString(2, it.getItemType());
                if (it.getReferenceId() != null) ps.setLong(3, it.getReferenceId()); else ps.setNull(3, Types.BIGINT);
                ps.setString(4, it.getDescription());
                ps.setInt(5, it.getQuantity());
                ps.setBigDecimal(6, it.getUnitPrice());
                ps.setBigDecimal(7, it.getLineTotal());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return inv;
    }

    public void addPayment(Connection conn, Payment p) throws SQLException {
        String sql = "INSERT INTO payments (invoice_id, amount, payment_method, reference_no, received_by) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getInvoiceId());
            ps.setBigDecimal(2, p.getAmount());
            ps.setString(3, p.getPaymentMethod().name());
            ps.setString(4, p.getReferenceNo());
            if (p.getReceivedBy() != null) ps.setLong(5, p.getReceivedBy()); else ps.setNull(5, Types.BIGINT);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) p.setPaymentId(keys.getLong(1));
            }
        }
    }

    public void updateInvoicePaymentState(Connection conn, long invoiceId, BigDecimal paidAmount, String status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE invoices SET paid_amount=?, status=? WHERE invoice_id=?")) {
            ps.setBigDecimal(1, paidAmount);
            ps.setString(2, status);
            ps.setLong(3, invoiceId);
            ps.executeUpdate();
        }
    }

    public Optional<Invoice> findInvoiceById(long invoiceId) {
        String sql = INVOICE_JOIN + " WHERE i.invoice_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Invoice inv = mapInvoice(rs);
                inv.setItems(findInvoiceItems(conn, invoiceId));
                inv.setPayments(findPaymentsByInvoice(conn, invoiceId));
                return Optional.of(inv);
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed loading invoice", ex);
        }
    }

    public List<Invoice> findAllInvoices(String query, String statusFilter) {
        StringBuilder sql = new StringBuilder(INVOICE_JOIN + " WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(i.invoice_no) LIKE ? OR LOWER(p.full_name) LIKE ? OR LOWER(p.nic_no) LIKE ? OR p.contact_no LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add("%" + query.trim() + "%");
        }
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND i.status = ?");
            params.add(statusFilter);
        }
        sql.append(" ORDER BY i.created_at DESC");

        List<Invoice> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Invoice inv = mapInvoice(rs);
                    inv.setItems(findInvoiceItems(conn, inv.getInvoiceId()));
                    list.add(inv);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading invoices", ex);
        }
    }

    public List<Invoice> findInvoicesByPatient(long patientId) {
        String sql = INVOICE_JOIN + " WHERE i.patient_id = ? ORDER BY i.created_at DESC";
        List<Invoice> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Invoice inv = mapInvoice(rs);
                    inv.setItems(findInvoiceItems(conn, inv.getInvoiceId()));
                    list.add(inv);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading patient invoices", ex);
        }
    }

    public List<Payment> findAllPayments(String query) {
        StringBuilder sql = new StringBuilder(
                "SELECT pay.*, i.invoice_no, p.full_name AS patient_name, u.full_name AS received_by_name "
                + "FROM payments pay "
                + "JOIN invoices i ON pay.invoice_id = i.invoice_id "
                + "JOIN patients p ON i.patient_id = p.patient_id "
                + "LEFT JOIN users u ON pay.received_by = u.user_id "
                + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(i.invoice_no) LIKE ? OR LOWER(p.full_name) LIKE ? OR LOWER(p.contact_no) LIKE ? OR LOWER(pay.payment_method) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY pay.paid_at DESC");

        List<Payment> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapPayment(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed loading payment history", ex);
        }
    }

    public BigDecimal sumRevenueForDate(LocalDate date) {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE CAST(paid_at AS DATE) = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal(1);
                    return val != null ? val : BigDecimal.ZERO;
                }
                return BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            return BigDecimal.ZERO;
        }
    }

    private List<InvoiceItem> findInvoiceItems(Connection conn, long invoiceId) throws SQLException {
        List<InvoiceItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM invoice_items WHERE invoice_id = ?")) {
            ps.setLong(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InvoiceItem it = new InvoiceItem();
                    it.setInvoiceItemId(rs.getLong("invoice_item_id"));
                    it.setInvoiceId(rs.getLong("invoice_id"));
                    it.setItemType(rs.getString("item_type"));
                    long ref = rs.getLong("reference_id");
                    if (!rs.wasNull()) it.setReferenceId(ref);
                    it.setDescription(rs.getString("description"));
                    it.setQuantity(rs.getInt("quantity"));
                    it.setUnitPrice(rs.getBigDecimal("unit_price"));
                    it.setLineTotal(rs.getBigDecimal("line_total"));
                    list.add(it);
                }
            }
        }
        return list;
    }

    private List<Payment> findPaymentsByInvoice(Connection conn, long invoiceId) throws SQLException {
        String sql = "SELECT pay.*, i.invoice_no, p.full_name AS patient_name, u.full_name AS received_by_name "
                + "FROM payments pay "
                + "JOIN invoices i ON pay.invoice_id = i.invoice_id "
                + "JOIN patients p ON i.patient_id = p.patient_id "
                + "LEFT JOIN users u ON pay.received_by = u.user_id "
                + "WHERE pay.invoice_id = ? "
                + "ORDER BY pay.paid_at DESC";
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapPayment(rs));
            }
        }
        return list;
    }

    private Invoice mapInvoice(ResultSet rs) throws SQLException {
        Invoice i = new Invoice();
        i.setInvoiceId(rs.getLong("invoice_id"));
        i.setInvoiceNo(rs.getString("invoice_no"));
        i.setPatientId(rs.getLong("patient_id"));
        long adm = rs.getLong("admission_id");
        if (!rs.wasNull()) i.setAdmissionId(adm);
        i.setSubtotal(rs.getBigDecimal("subtotal"));
        i.setDiscount(rs.getBigDecimal("discount"));
        i.setTaxAmount(rs.getBigDecimal("tax_amount"));
        i.setTotalAmount(rs.getBigDecimal("total_amount"));
        i.setPaidAmount(rs.getBigDecimal("paid_amount"));
        i.setStatus(rs.getString("status"));
        i.setNotes(rs.getString("notes"));
        long cb = rs.getLong("created_by");
        if (!rs.wasNull()) i.setCreatedBy(cb);
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) i.setCreatedAt(created.toLocalDateTime());
        i.setPatientName(rs.getString("patient_name"));
        i.setPatientCode(rs.getString("patient_code"));
        i.setPatientNic(rs.getString("nic_no"));
        i.setPatientContact(rs.getString("contact_no"));
        return i;
    }

    private Payment mapPayment(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getLong("payment_id"));
        p.setInvoiceId(rs.getLong("invoice_id"));
        p.setInvoiceNo(rs.getString("invoice_no"));
        p.setPatientName(rs.getString("patient_name"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setPaymentMethod(PaymentMethod.fromString(rs.getString("payment_method")));
        p.setReferenceNo(rs.getString("reference_no"));
        long rb = rs.getLong("received_by");
        if (!rs.wasNull()) p.setReceivedBy(rb);
        p.setReceivedByName(rs.getString("received_by_name"));
        Timestamp paid = rs.getTimestamp("paid_at");
        if (paid != null) p.setPaidAt(paid.toLocalDateTime());
        return p;
    }
}
