package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.HmsException;
import com.hms.model.HospitalSettings;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class HospitalSettingsDao {

    public HospitalSettings getSettings() {
        String sql = "SELECT * FROM hospital_settings ORDER BY setting_id ASC LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                HospitalSettings s = new HospitalSettings();
                s.setSettingId(rs.getLong("setting_id"));
                s.setHospitalName(rs.getString("hospital_name"));
                s.setTagline(rs.getString("tagline"));
                s.setAddress(rs.getString("address"));
                s.setPhone(rs.getString("phone"));
                s.setEmail(rs.getString("email"));
                s.setTaxRatePercent(rs.getBigDecimal("tax_rate_percent"));
                s.setCurrencyCode(rs.getString("currency_code"));
                Timestamp ts = rs.getTimestamp("updated_at");
                if (ts != null) s.setUpdatedAt(ts.toLocalDateTime());
                return s;
            }
            return new HospitalSettings();
        } catch (SQLException ex) {
            throw new HmsException("Failed to load hospital settings: " + ex.getMessage(), ex);
        }
    }

    public void saveSettings(HospitalSettings s) {
        if (s.getSettingId() == null) {
            HospitalSettings existing = getSettings();
            s.setSettingId(existing.getSettingId());
        }
        String sql = s.getSettingId() == null
                ? "INSERT INTO hospital_settings (hospital_name, tagline, address, phone, email, tax_rate_percent, currency_code, updated_at) VALUES (?,?,?,?,?,?,?,?)"
                : "UPDATE hospital_settings SET hospital_name=?, tagline=?, address=?, phone=?, email=?, tax_rate_percent=?, currency_code=?, updated_at=? WHERE setting_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getHospitalName());
            ps.setString(2, s.getTagline());
            ps.setString(3, s.getAddress());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getEmail());
            ps.setBigDecimal(6, s.getTaxRatePercent());
            ps.setString(7, s.getCurrencyCode());
            ps.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now()));
            if (s.getSettingId() != null) {
                ps.setLong(9, s.getSettingId());
            }
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update hospital settings: " + ex.getMessage(), ex);
        }
    }
}
