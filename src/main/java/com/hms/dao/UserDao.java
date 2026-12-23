package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new HmsException("Failed to look up user: " + ex.getMessage(), ex);
        }
    }

    public List<User> findAll() {
        String sql = "SELECT * FROM users ORDER BY user_id ASC";
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch users: " + ex.getMessage(), ex);
        }
    }

    public User create(User user) {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, theme_preference, is_active) VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getRole().name());
            ps.setString(5, user.getThemePreference());
            ps.setBoolean(6, user.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) user.setUserId(keys.getLong(1));
            }
            return user;
        } catch (SQLException ex) {
            throw new HmsException("Failed to create user (username may already exist): " + ex.getMessage(), ex);
        }
    }

    public void updateUser(User user) {
        String sql = "UPDATE users SET full_name=?, role=?, is_active=? WHERE user_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getRole().name());
            ps.setBoolean(3, user.isActive());
            ps.setLong(4, user.getUserId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update user: " + ex.getMessage(), ex);
        }
    }

    public void updatePassword(long userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash=? WHERE user_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update password: " + ex.getMessage(), ex);
        }
    }

    public void updateLastLogin(long userId) {
        String sql = "UPDATE users SET last_login_at=? WHERE user_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed updating last login timestamp", ex);
        }
    }

    public void updateThemePreference(long userId, String theme) {
        String sql = "UPDATE users SET theme_preference=? WHERE user_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, theme);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setRole(Role.fromString(rs.getString("role")));
        u.setThemePreference(rs.getString("theme_preference"));
        u.setActive(rs.getBoolean("is_active"));
        Timestamp last = rs.getTimestamp("last_login_at");
        if (last != null) u.setLastLoginAt(last.toLocalDateTime());
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) u.setCreatedAt(created.toLocalDateTime());
        return u;
    }
}
