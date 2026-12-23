package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.AuditLog;
import com.hms.model.HmsException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDao {

    public void log(Long userId, String username, String action, String entityType, String entityId, String details) {
        String sql = "INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, details) VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) ps.setLong(1, userId); else ps.setNull(1, Types.BIGINT);
            ps.setString(2, username != null ? username : "SYSTEM");
            ps.setString(3, action);
            ps.setString(4, entityType);
            ps.setString(5, entityId);
            ps.setString(6, details);
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Audit failure should never break primary clinical workflow
        }
    }

    public List<AuditLog> findRecent(int limit) {
        String sql = "SELECT * FROM audit_logs ORDER BY log_id DESC LIMIT ?";
        List<AuditLog> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(10, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setLogId(rs.getLong("log_id"));
                    long uid = rs.getLong("user_id");
                    if (!rs.wasNull()) log.setUserId(uid);
                    log.setUsername(rs.getString("username"));
                    log.setAction(rs.getString("action"));
                    log.setEntityType(rs.getString("entity_type"));
                    log.setEntityId(rs.getString("entity_id"));
                    log.setDetails(rs.getString("details"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) log.setCreatedAt(ts.toLocalDateTime());
                    list.add(log);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch audit logs: " + ex.getMessage(), ex);
        }
    }
}
