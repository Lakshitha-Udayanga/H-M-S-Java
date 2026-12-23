package com.hms.service;

import com.hms.config.DatabaseManager;
import com.hms.dao.AuditLogDao;
import com.hms.dao.HospitalSettingsDao;
import com.hms.model.AuditLog;
import com.hms.model.HmsException;
import com.hms.model.HospitalSettings;
import com.hms.model.Role;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class SystemAdminService {
    private static final List<String> BACKUP_TABLES = Arrays.asList(
            "hospital_settings", "users", "patients", "doctors", "employees",
            "wards", "beds", "appointments", "admissions", "diagnoses",
            "medicines", "prescriptions", "prescription_items", "lab_tests",
            "invoices", "invoice_items", "payments", "audit_logs"
    );

    private final HospitalSettingsDao settingsDao;
    private final AuditLogDao auditLogDao;

    public SystemAdminService() {
        this(new HospitalSettingsDao(), new AuditLogDao());
    }

    public SystemAdminService(HospitalSettingsDao settingsDao, AuditLogDao auditLogDao) {
        this.settingsDao = settingsDao;
        this.auditLogDao = auditLogDao;
    }

    public HospitalSettings getHospitalSettings() {
        return settingsDao.getSettings();
    }

    public void updateHospitalSettings(HospitalSettings s) {
        SessionContext.requireAnyRole(Role.ADMIN);
        s.setHospitalName(ValidationUtil.requireNonBlank(s.getHospitalName(), "Hospital Name"));
        s.setPhone(ValidationUtil.requireNonBlank(s.getPhone(), "Hospital Phone"));
        if (!ValidationUtil.isValidEmail(s.getEmail())) {
            throw new HmsException("Invalid hospital email address.");
        }
        settingsDao.saveSettings(s);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "UPDATE_SETTINGS", "HOSPITAL_SETTINGS", "1", "Updated hospital profile: " + s.getHospitalName());
    }

    public List<AuditLog> getRecentAuditLogs(int limit) {
        SessionContext.requireAnyRole(Role.ADMIN);
        return auditLogDao.findRecent(limit);
    }

    /**
     * Portable SQL Data Snapshot Backup (works cleanly on both MySQL 8 and H2 without requiring external mysqldump binaries).
     */
    public Path exportDatabaseBackup(Path backupDir) {
        SessionContext.requireAnyRole(Role.ADMIN);
        try {
            Files.createDirectories(backupDir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path out = backupDir.resolve("smarthms_backup_" + stamp + ".sql");

            try (Connection conn = DatabaseManager.getConnection();
                 BufferedWriter bw = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
                bw.write("-- SmartHMS SQL Backup generated " + LocalDateTime.now() + "\n");
                bw.write("-- Active DB: " + DatabaseManager.getActiveDatabaseLabel() + "\n\n");

                for (String table : BACKUP_TABLES) {
                    bw.write("-- Table: " + table + "\n");
                    try (Statement st = conn.createStatement();
                         ResultSet rs = st.executeQuery("SELECT * FROM " + table)) {
                        ResultSetMetaData md = rs.getMetaData();
                        int colCount = md.getColumnCount();
                        while (rs.next()) {
                            StringBuilder sb = new StringBuilder("INSERT INTO ").append(table).append(" (");
                            for (int i = 1; i <= colCount; i++) {
                                if (i > 1) sb.append(", ");
                                sb.append(md.getColumnName(i).toLowerCase());
                            }
                            sb.append(") VALUES (");
                            for (int i = 1; i <= colCount; i++) {
                                if (i > 1) sb.append(", ");
                                Object v = rs.getObject(i);
                                if (v == null) {
                                    sb.append("NULL");
                                } else if (v instanceof Number || v instanceof Boolean) {
                                    sb.append(v);
                                } else {
                                    sb.append("'").append(v.toString().replace("'", "''")).append("'");
                                }
                            }
                            sb.append(");\n");
                            bw.write(sb.toString());
                        }
                    }
                    bw.write("\n");
                }
            }

            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "DB_BACKUP", "DATABASE", out.getFileName().toString(),
                    "Exported full SQL backup to " + out.toAbsolutePath());
            return out;
        } catch (Exception ex) {
            throw new HmsException("Failed exporting database backup: " + ex.getMessage(), ex);
        }
    }
}
