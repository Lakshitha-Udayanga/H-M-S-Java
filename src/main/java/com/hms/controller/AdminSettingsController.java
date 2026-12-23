package com.hms.controller;

import com.hms.model.AuditLog;
import com.hms.model.HospitalSettings;
import com.hms.model.Role;
import com.hms.model.User;
import com.hms.service.AuthService;
import com.hms.service.SystemAdminService;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class AdminSettingsController {
    private final SystemAdminService adminService;
    private final AuthService authService;

    public AdminSettingsController(SystemAdminService adminService, AuthService authService) {
        this.adminService = adminService;
        this.authService = authService;
    }

    public HospitalSettings getSettings() { return adminService.getHospitalSettings(); }
    public void saveSettings(HospitalSettings s) { adminService.updateHospitalSettings(s); }

    public List<User> listUsers() { return authService.listUsers(); }
    public User createUser(String username, String password, String fullName, Role role) {
        return authService.createUser(username, password, fullName, role);
    }
    public void updateUser(User u) { authService.updateUser(u); }
    public void resetPassword(long userId, String newPw) { authService.resetPassword(userId, newPw); }

    public List<AuditLog> loadAuditLogs() { return adminService.getRecentAuditLogs(100); }

    public Path exportBackup() {
        return adminService.exportDatabaseBackup(Paths.get("backups"));
    }
}
