package com.hms.dao;

import com.hms.config.DatabaseManager;
import com.hms.model.BloodGroup;
import com.hms.model.Employee;
import com.hms.model.Gender;
import com.hms.model.HmsException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDao {

    public List<Employee> findAllActive(String query) {
        StringBuilder sql = new StringBuilder("SELECT * FROM employees WHERE is_active = TRUE");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(full_name) LIKE ? OR LOWER(job_role) LIKE ? OR LOWER(department) LIKE ? OR LOWER(nic_no) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY full_name ASC");
        List<Employee> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new HmsException("Failed to fetch staff: " + ex.getMessage(), ex);
        }
    }

    public String generateNextCode() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(employee_id), 0) + 2001 FROM employees");
             ResultSet rs = ps.executeQuery()) {
            long num = rs.next() ? rs.getLong(1) : 2001;
            return "EMP-" + num;
        } catch (SQLException ex) {
            throw new HmsException("Failed generating employee code", ex);
        }
    }

    public Employee create(Employee e) {
        String sql = "INSERT INTO employees (employee_code, user_id, nic_no, full_name, gender, blood_group, "
                + "job_role, department, contact_no, email, address, date_of_birth, joining_date, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,TRUE)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.getEmployeeCode());
            if (e.getUserId() != null) ps.setLong(2, e.getUserId()); else ps.setNull(2, Types.BIGINT);
            ps.setString(3, e.getNicNo());
            ps.setString(4, e.getFullName());
            ps.setString(5, e.getGender().name());
            ps.setString(6, e.getBloodGroup().getLabel());
            ps.setString(7, e.getJobRole());
            ps.setString(8, e.getDepartment());
            ps.setString(9, e.getContactNo());
            ps.setString(10, e.getEmail());
            ps.setString(11, e.getAddress());
            if (e.getDateOfBirth() != null) ps.setDate(12, Date.valueOf(e.getDateOfBirth())); else ps.setNull(12, Types.DATE);
            ps.setDate(13, Date.valueOf(e.getJoiningDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) e.setEmployeeId(keys.getLong(1));
            }
            return e;
        } catch (SQLException ex) {
            throw new HmsException("Failed to create staff record (NIC may already exist): " + ex.getMessage(), ex);
        }
    }

    public void update(Employee e) {
        String sql = "UPDATE employees "
                + "SET nic_no=?, full_name=?, gender=?, blood_group=?, job_role=?, department=?, "
                + "contact_no=?, email=?, address=?, date_of_birth=?, joining_date=? "
                + "WHERE employee_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.getNicNo());
            ps.setString(2, e.getFullName());
            ps.setString(3, e.getGender().name());
            ps.setString(4, e.getBloodGroup().getLabel());
            ps.setString(5, e.getJobRole());
            ps.setString(6, e.getDepartment());
            ps.setString(7, e.getContactNo());
            ps.setString(8, e.getEmail());
            ps.setString(9, e.getAddress());
            if (e.getDateOfBirth() != null) ps.setDate(10, Date.valueOf(e.getDateOfBirth())); else ps.setNull(10, Types.DATE);
            ps.setDate(11, Date.valueOf(e.getJoiningDate()));
            ps.setLong(12, e.getEmployeeId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to update staff record: " + ex.getMessage(), ex);
        }
    }

    public void softDelete(long employeeId) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE employees SET is_active = FALSE WHERE employee_id = ?")) {
            ps.setLong(1, employeeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new HmsException("Failed to deactivate staff record: " + ex.getMessage(), ex);
        }
    }

    private Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setEmployeeId(rs.getLong("employee_id"));
        e.setEmployeeCode(rs.getString("employee_code"));
        long uid = rs.getLong("user_id");
        if (!rs.wasNull()) e.setUserId(uid);
        e.setNicNo(rs.getString("nic_no"));
        e.setFullName(rs.getString("full_name"));
        e.setGender(Gender.fromString(rs.getString("gender")));
        e.setBloodGroup(BloodGroup.fromLabel(rs.getString("blood_group")));
        e.setJobRole(rs.getString("job_role"));
        e.setDepartment(rs.getString("department"));
        e.setContactNo(rs.getString("contact_no"));
        e.setEmail(rs.getString("email"));
        e.setAddress(rs.getString("address"));
        Date dob = rs.getDate("date_of_birth");
        if (dob != null) e.setDateOfBirth(dob.toLocalDate());
        Date jd = rs.getDate("joining_date");
        if (jd != null) e.setJoiningDate(jd.toLocalDate());
        e.setActive(rs.getBoolean("is_active"));
        return e;
    }
}
