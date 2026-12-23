package com.hms.config;

import com.hms.model.HmsException;
import com.hms.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class DatabaseInitializer {
    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private DatabaseInitializer() {}

    public static void initializeSchemaAndSeed() {
        runSchemaScript();
        seedInitialDataIfEmpty();
    }

    private static void runSchemaScript() {
        try (InputStream is = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (is == null) {
                throw new HmsException("Schema script /db/schema.sql not found on classpath.");
            }
            StringBuilder raw = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("--") && !trimmed.isEmpty()) {
                        raw.append(line).append("\n");
                    }
                }
            }
            String[] statements = raw.toString().split(";");
            try (Connection conn = DatabaseManager.getConnection();
                 Statement st = conn.createStatement()) {
                for (String sql : statements) {
                    String trimmed = sql.trim();
                    if (!trimmed.isEmpty()) {
                        st.execute(trimmed);
                    }
                }
            }
            log.info("Database schema verified successfully.");
        } catch (Exception ex) {
            throw new HmsException("Failed to initialize database schema: " + ex.getMessage(), ex);
        }
    }

    private static void seedInitialDataIfEmpty() {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        } catch (SQLException ex) {
            log.error("Failed checking existing seed state", ex);
            return;
        }

        log.info("Empty database detected. Seeding SmartHMS initial clinical & operational dataset...");
        DatabaseManager.executeInTransaction(conn -> {
            seedHospitalSettings(conn);
            long adminId = insertUser(conn, "admin", "admin123", "Dr. Lakshitha Admin", "ADMIN");
            long docUserId = insertUser(conn, "dr.fernando", "doctor123", "Dr. A. Fernando", "DOCTOR");
            long recepId = insertUser(conn, "reception", "recep123", "Dilini Reception", "RECEPTIONIST");
            insertUser(conn, "nurse", "nurse123", "Sanduni Nurse", "NURSE");
            long pharmId = insertUser(conn, "pharmacy", "pharm123", "Chathura Pharmacist", "PHARMACIST");
            insertUser(conn, "lab", "lab123", "Nuwan LabTech", "LAB_TECH");
            long cashId = insertUser(conn, "cashier", "cash123", "Malithi Cashier", "CASHIER");

            // Wards & Beds
            long wGen = insertWard(conn, "W-GEN", "General Medical Ward", "GENERAL", "4500.00", "Floor 1");
            long wSgl = insertWard(conn, "W-SGL", "Single Private Rooms", "SINGLE", "8500.00", "Floor 2");
            long wIcu = insertWard(conn, "W-ICU", "Intensive Care Unit", "ICU", "18000.00", "Floor 3");
            long wEmg = insertWard(conn, "W-EMG", "Emergency Observation", "EMERGENCY", "6000.00", "Ground");

            long b101 = insertBed(conn, wGen, "B-101", "AVAILABLE");
            long b102 = insertBed(conn, wGen, "B-102", "OCCUPIED");
            long b103 = insertBed(conn, wGen, "B-103", "OCCUPIED");
            insertBed(conn, wGen, "B-104", "AVAILABLE");
            insertBed(conn, wGen, "B-105", "MAINTENANCE");
            insertBed(conn, wGen, "B-106", "AVAILABLE");

            long s201 = insertBed(conn, wSgl, "S-201", "OCCUPIED");
            insertBed(conn, wSgl, "S-202", "AVAILABLE");
            insertBed(conn, wSgl, "S-203", "AVAILABLE");
            insertBed(conn, wSgl, "S-204", "AVAILABLE");

            long icu1 = insertBed(conn, wIcu, "ICU-01", "OCCUPIED");
            insertBed(conn, wIcu, "ICU-02", "AVAILABLE");
            insertBed(conn, wIcu, "ICU-03", "AVAILABLE");
            insertBed(conn, wIcu, "ICU-04", "AVAILABLE");

            insertBed(conn, wEmg, "ER-01", "AVAILABLE");
            insertBed(conn, wEmg, "ER-02", "AVAILABLE");

            // Doctors
            long d1 = insertDoctor(conn, "DOC-1001", docUserId, "198215403211", "Dr. A. Fernando", "MALE", "O+",
                    "Cardiology", "SLMC-4821", "3500.00", "0775255226", "fernando@smartcare.lk",
                    "MON,TUE,WED,THU,FRI,SAT", LocalTime.of(8, 30), LocalTime.of(16, 30));
            long d2 = insertDoctor(conn, "DOC-1002", null, "198521104412", "Dr. K. Perera", "MALE", "A+",
                    "General Medicine", "SLMC-5190", "2500.00", "0714428190", "perera@smartcare.lk",
                    "MON,TUE,WED,THU,FRI", LocalTime.of(9, 0), LocalTime.of(17, 0));
            long d3 = insertDoctor(conn, "DOC-1003", null, "198862309811", "Dr. S. Wickramasinghe", "FEMALE", "B+",
                    "Pediatrics", "SLMC-6034", "3000.00", "0778831245", "wickramasinghe@smartcare.lk",
                    "MON,TUE,WED,THU,FRI,SAT", LocalTime.of(8, 30), LocalTime.of(15, 30));
            long d4 = insertDoctor(conn, "DOC-1004", null, "197909201122", "Dr. M. Bandara", "MALE", "AB+",
                    "General Surgery", "SLMC-3912", "4000.00", "0762291104", "bandara@smartcare.lk",
                    "MON,TUE,THU,FRI", LocalTime.of(9, 30), LocalTime.of(16, 0));

            // Staff Employees
            insertEmployee(conn, "EMP-2001", "199465102210", "Sanduni Rathnayake", "FEMALE", "O+",
                    "Senior Nursing Officer", "Inpatient Wards", "0772345611", "sanduni@smartcare.lk");
            insertEmployee(conn, "EMP-2002", "199114503812", "Chathura Senanayake", "MALE", "A+",
                    "Chief Pharmacist", "Pharmacy", "0719823411", "chathura@smartcare.lk");
            insertEmployee(conn, "EMP-2003", "199528409123", "Nuwan Dissanayake", "MALE", "B-",
                    "Medical Lab Technologist", "Laboratory", "0784932872", "nuwan@smartcare.lk");
            insertEmployee(conn, "EMP-2004", "199672301190", "Malithi Jayasooriya", "FEMALE", "O-",
                    "Billing Officer", "Finance & Billing", "0756623190", "malithi@smartcare.lk");

            // Patients
            long p1 = insertPatient(conn, "PAT-2026-0001", "199214502310", "Nimal Perera",
                    LocalDate.of(1992, 5, 24), "MALE", "O+", "0771234567", "Kamala Perera - 0771234500",
                    "No. 42, Main Street, Bibile", "Penicillin (Severe), Sulfa Drugs", "Mild Hypertension");
            long p2 = insertPatient(conn, "PAT-2026-0002", "199654802319", "Kavindi Silva",
                    LocalDate.of(1996, 8, 14), "FEMALE", "A-", "0714567890", "Sunil Silva - 0714567800",
                    "No. 18, Temple Road, Monaragala", "None", "Asthma");
            long p3 = insertPatient(conn, "PAT-2026-0003", "197910304411", "Kasun Jayasinghe",
                    LocalDate.of(1979, 4, 12), "MALE", "B+", "0768899112", "Nirosha Jayasinghe - 0768899100",
                    "No. 7, Kandy Road, Mahiyanganaya", "Aspirin", "Type 2 Diabetes");
            long p4 = insertPatient(conn, "PAT-2026-0004", "199172900854", "Dilani Bandara",
                    LocalDate.of(1991, 11, 2), "FEMALE", "O+", "0783344556", "Rohan Bandara - 0783344500",
                    "No. 105, New Town, Bibile", "None", "None");
            long p5 = insertPatient(conn, "PAT-2026-0005", "198831209541", "Ruwan Wickramasinghe",
                    LocalDate.of(1988, 1, 19), "MALE", "AB+", "0779900112", "Anoma W. - 0779900100",
                    "No. 29, Station Road, Badulla", "Latex", "None");
            long p6 = insertPatient(conn, "PAT-2026-0006", "200161402198", "Tharushi Senanayake",
                    LocalDate.of(2001, 6, 15), "FEMALE", "B-", "0724411223", "Gamini S. - 0724411200",
                    "No. 88, School Lane, Bibile", "None", "None");

            // Today's Appointments / Live OPD Queue
            LocalDate today = LocalDate.now();
            long ap1 = insertAppointment(conn, 1, p1, d1, today, "09:00", "IN_CONSULTATION", "Chest tightness & follow-up", false, recepId);
            long ap2 = insertAppointment(conn, 2, p2, d3, today, "09:30", "CHECKED_IN", "Persistent cough & fever", false, recepId);
            insertAppointment(conn, 3, p4, d2, today, "10:00", "SCHEDULED", "Routine medical checkup", false, recepId);
            insertAppointment(conn, 4, p5, d2, today, "10:30", "SCHEDULED", "Migraine evaluation", false, recepId);
            insertAppointment(conn, 5, p6, d4, today, "11:00", "COMPLETED", "Post-op suture review", true, recepId);

            // Active Admissions (occupying B-102, B-103, S-201, ICU-01)
            long adm1 = insertAdmission(conn, "ADM-2026-001", p1, b102, d1, LocalDateTime.now().minusDays(2), null,
                    "Elevated BP & Persistent Fever monitoring", null, "ADMITTED", false);
            insertAdmission(conn, "ADM-2026-002", p3, b103, d2, LocalDateTime.now().minusDays(3), null,
                    "Diabetic glycemic stabilization", null, "ADMITTED", false);
            insertAdmission(conn, "ADM-2026-003", p5, s201, d4, LocalDateTime.now().minusDays(1), null,
                    "Post-laparoscopic observation", null, "ADMITTED", false);
            insertAdmission(conn, "ADM-2026-004", p2, icu1, d1, LocalDateTime.now().minusDays(1), null,
                    "Acute bronchial asthma observation", null, "ADMITTED", false);

            // Medicines (with low stock & near expiry triggers for Smart Alerts!)
            long m1 = insertMedicine(conn, "MED-001", "Paracetamol 500mg", "Analgesic", "PCM-26A", "15.00", 420, 50, today.plusDays(14));
            long m2 = insertMedicine(conn, "MED-002", "Amoxicillin 500mg", "Antibiotic", "AMX-26B", "45.00", 12, 30, today.plusMonths(8));
            long m3 = insertMedicine(conn, "MED-003", "Azithromycin 250mg", "Antibiotic", "AZI-26C", "120.00", 85, 25, today.plusMonths(10));
            long m4 = insertMedicine(conn, "MED-004", "Metformin 500mg", "Antidiabetic", "MET-26D", "22.00", 14, 40, today.plusMonths(12));
            long m5 = insertMedicine(conn, "MED-005", "Atorvastatin 20mg", "Cardiovascular", "ATV-26E", "65.00", 150, 30, today.plusMonths(14));
            long m6 = insertMedicine(conn, "MED-006", "Salbutamol Inhaler", "Respiratory", "SLB-26F", "850.00", 18, 15, today.plusDays(22));
            long m7 = insertMedicine(conn, "MED-007", "Vitamin C 500mg", "Supplement", "VTC-26G", "18.00", 300, 50, today.plusMonths(18));
            long m8 = insertMedicine(conn, "MED-008", "Omeprazole 20mg", "Gastrointestinal", "OMP-26H", "28.00", 9, 25, today.plusMonths(9));

            // Diagnoses + Prescriptions
            long diag1 = insertDiagnosis(conn, p1, d1, ap1, adm1, 138, 88, new BigDecimal("38.1"), 92,
                    new BigDecimal("74.5"), new BigDecimal("176.0"),
                    "Persistent Fever, Mild Headache, Fatigue",
                    "Stage 1 Hypertension with viral pyrexia. Avoid Penicillin due to severe allergy.",
                    today.plusDays(7));
            long diag2 = insertDiagnosis(conn, p2, d3, ap2, null, 118, 76, new BigDecimal("37.4"), 84,
                    new BigDecimal("56.0"), new BigDecimal("162.0"),
                    "Dry cough, mild wheezing at night",
                    "Mild intermittent asthma exacerbation. Prescribed Salbutamol inhaler.",
                    today.plusDays(14));

            long rx1 = insertPrescription(conn, diag1, p1, d1, "DISPENSED", "Dispensed with allergy check verified", pharmId);
            insertPrescriptionItem(conn, rx1, m1, "500mg", "TID (3x/day)", 5, 15, new BigDecimal("15.00"), false);
            insertPrescriptionItem(conn, rx1, m3, "250mg", "OD (1x/day)", 5, 5, new BigDecimal("120.00"), false);
            insertPrescriptionItem(conn, rx1, m7, "500mg", "OD (1x/day)", 10, 10, new BigDecimal("18.00"), false);

            long rx2 = insertPrescription(conn, diag2, p2, d3, "PENDING", "Inhaler use counseling advised", null);
            insertPrescriptionItem(conn, rx2, m6, "2 puffs", "PRN", 30, 1, new BigDecimal("850.00"), false);

            // Lab Tests
            insertLabTest(conn, "LAB-2026-001", p1, diag1, d1, "Complete Blood Count (CBC)", "Hematology",
                    new BigDecimal("1800.00"), "COMPLETED", "WBC 9.4 x10^9/L, Hb 13.8 g/dL, Plt 210k",
                    "WBC 4.0-11.0 | Hb 13.0-17.0", "Normal hematology profile", false);
            insertLabTest(conn, "LAB-2026-002", p1, diag1, d1, "Lipid Profile", "Biochemistry",
                    new BigDecimal("2400.00"), "ORDERED", null, "Total Chol < 200 mg/dL", "Fasting 12 hrs required", false);
            insertLabTest(conn, "LAB-2026-003", p3, null, d2, "HbA1c Glycated Hemoglobin", "Endocrinology",
                    new BigDecimal("2200.00"), "SAMPLE_COLLECTED", null, "< 6.5%", "Routine diabetic monitoring", false);

            // Sample Paid Invoices across last 7 days so Dashboard 7-day Revenue Chart is rich immediately
            seedHistoricalInvoice(conn, "INV-2026-0001", p4, new BigDecimal("18500.00"), "CASH", cashId, LocalDateTime.now().minusDays(6));
            seedHistoricalInvoice(conn, "INV-2026-0002", p6, new BigDecimal("24200.00"), "CARD", cashId, LocalDateTime.now().minusDays(5));
            seedHistoricalInvoice(conn, "INV-2026-0003", p2, new BigDecimal("15800.00"), "CASH", cashId, LocalDateTime.now().minusDays(4));
            seedHistoricalInvoice(conn, "INV-2026-0004", p3, new BigDecimal("31500.00"), "INSURANCE", cashId, LocalDateTime.now().minusDays(3));
            seedHistoricalInvoice(conn, "INV-2026-0005", p5, new BigDecimal("42000.00"), "CARD", cashId, LocalDateTime.now().minusDays(2));
            seedHistoricalInvoice(conn, "INV-2026-0006", p4, new BigDecimal("28900.00"), "CASH", cashId, LocalDateTime.now().minusDays(1));
            seedHistoricalInvoice(conn, "INV-2026-0007", p6, new BigDecimal("36500.00"), "CARD", cashId, LocalDateTime.now().minusHours(2));

            // Initial Audit Entry
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, details) VALUES (?,?,?,?,?,?)")) {
                ps.setLong(1, adminId);
                ps.setString(2, "admin");
                ps.setString(3, "SYSTEM_INIT");
                ps.setString(4, "DATABASE");
                ps.setString(5, "v1.0");
                ps.setString(6, "SmartHMS initialized with normalized schema and sample clinical dataset");
                ps.executeUpdate();
            }
            return null;
        });
        log.info("SmartHMS seed dataset loaded successfully.");
    }

    private static void seedHospitalSettings(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO hospital_settings (hospital_name, tagline, address, phone, email, tax_rate_percent, currency_code) VALUES (?,?,?,?,?,?,?)")) {
            ps.setString(1, "SmartCare General Hospital - Bibile");
            ps.setString(2, "Compassionate Care, Intelligent Clinical Operations");
            ps.setString(3, "Hospital Road, Bibile, Monaragala, Sri Lanka");
            ps.setString(4, "055-2265226 / 011-2224400");
            ps.setString(5, "info@smartcarehospital.lk");
            ps.setBigDecimal(6, new BigDecimal("0.00"));
            ps.setString(7, "LKR");
            ps.executeUpdate();
        }
    }

    private static long insertUser(Connection conn, String u, String plainPw, String name, String role) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users (username, password_hash, full_name, role, theme_preference, is_active) VALUES (?,?,?,?,?,TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u);
            ps.setString(2, PasswordUtil.hash(plainPw));
            ps.setString(3, name);
            ps.setString(4, role);
            ps.setString(5, "LIGHT");
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertWard(Connection conn, String code, String name, String type, String rate, String floor) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO wards (ward_code, ward_name, ward_type, daily_rate, floor_no, is_active) VALUES (?,?,?,?,?,TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.setBigDecimal(4, new BigDecimal(rate));
            ps.setString(5, floor);
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertBed(Connection conn, long wardId, String num, String status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO beds (ward_id, bed_number, status) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, wardId);
            ps.setString(2, num);
            ps.setString(3, status);
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertDoctor(Connection conn, String code, Long userId, String nic, String name, String gender,
                                     String blood, String spec, String lic, String fee, String phone, String email,
                                     String days, LocalTime start, LocalTime end) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO doctors (doctor_code, user_id, nic_no, full_name, gender, blood_group, specialization, license_no, consultation_fee, contact_no, email, address, visiting_days, visit_start_time, visit_end_time, joining_date, is_active) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            if (userId != null) ps.setLong(2, userId); else ps.setNull(2, java.sql.Types.BIGINT);
            ps.setString(3, nic);
            ps.setString(4, name);
            ps.setString(5, gender);
            ps.setString(6, blood);
            ps.setString(7, spec);
            ps.setString(8, lic);
            ps.setBigDecimal(9, new BigDecimal(fee));
            ps.setString(10, phone);
            ps.setString(11, email);
            ps.setString(12, "Bibile, Sri Lanka");
            ps.setString(13, days);
            ps.setTime(14, Time.valueOf(start));
            ps.setTime(15, Time.valueOf(end));
            ps.setDate(16, Date.valueOf(LocalDate.now().minusYears(2)));
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static void insertEmployee(Connection conn, String code, String nic, String name, String gender,
                                       String blood, String jobRole, String dept, String phone, String email) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO employees (employee_code, nic_no, full_name, gender, blood_group, job_role, department, contact_no, email, address, date_of_birth, joining_date, is_active) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,TRUE)")) {
            ps.setString(1, code);
            ps.setString(2, nic);
            ps.setString(3, name);
            ps.setString(4, gender);
            ps.setString(5, blood);
            ps.setString(6, jobRole);
            ps.setString(7, dept);
            ps.setString(8, phone);
            ps.setString(9, email);
            ps.setString(10, "Bibile, Sri Lanka");
            ps.setDate(11, Date.valueOf(LocalDate.of(1994, 4, 15)));
            ps.setDate(12, Date.valueOf(LocalDate.now().minusYears(1)));
            ps.executeUpdate();
        }
    }

    private static long insertPatient(Connection conn, String code, String nic, String name, LocalDate dob, String gender,
                                      String blood, String phone, String emergency, String addr, String allergies, String chronic) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO patients (patient_code, nic_no, full_name, date_of_birth, gender, blood_group, contact_no, emergency_contact, address, allergies, chronic_conditions, is_active) VALUES (?,?,?,?,?,?,?,?,?,?,?,TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, nic);
            ps.setString(3, name);
            ps.setDate(4, Date.valueOf(dob));
            ps.setString(5, gender);
            ps.setString(6, blood);
            ps.setString(7, phone);
            ps.setString(8, emergency);
            ps.setString(9, addr);
            ps.setString(10, allergies);
            ps.setString(11, chronic);
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertAppointment(Connection conn, int token, long pid, long did, LocalDate date, String slot,
                                          String status, String reason, boolean billed, long createdBy) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO appointments (token_no, patient_id, doctor_id, appointment_date, time_slot, status, reason, is_billed, created_by) VALUES (?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, token);
            ps.setLong(2, pid);
            ps.setLong(3, did);
            ps.setDate(4, Date.valueOf(date));
            ps.setString(5, slot);
            ps.setString(6, status);
            ps.setString(7, reason);
            ps.setBoolean(8, billed);
            ps.setLong(9, createdBy);
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertAdmission(Connection conn, String code, long pid, long bedId, long docId,
                                        LocalDateTime admAt, LocalDateTime disAt, String reason, String summary,
                                        String status, boolean billed) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO admissions (admission_code, patient_id, bed_id, attending_doctor_id, admitted_at, discharged_at, admission_reason, discharge_summary, status, is_billed) VALUES (?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setLong(2, pid);
            ps.setLong(3, bedId);
            ps.setLong(4, docId);
            ps.setTimestamp(5, Timestamp.valueOf(admAt));
            if (disAt != null) ps.setTimestamp(6, Timestamp.valueOf(disAt)); else ps.setNull(6, java.sql.Types.TIMESTAMP);
            ps.setString(7, reason);
            ps.setString(8, summary);
            ps.setString(9, status);
            ps.setBoolean(10, billed);
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertMedicine(Connection conn, String code, String name, String cat, String batch,
                                       String price, int stock, int reorder, LocalDate expiry) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO medicines (medicine_code, name, category, batch_no, unit_price, stock_qty, reorder_level, expiry_date, is_active) VALUES (?,?,?,?,?,?,?,?,TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, cat);
            ps.setString(4, batch);
            ps.setBigDecimal(5, new BigDecimal(price));
            ps.setInt(6, stock);
            ps.setInt(7, reorder);
            ps.setDate(8, Date.valueOf(expiry));
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertDiagnosis(Connection conn, long pid, long did, Long apptId, Long admId,
                                        int sys, int dia, BigDecimal temp, int pulse, BigDecimal wt, BigDecimal ht,
                                        String symptoms, String notes, LocalDate followUp) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO diagnoses (patient_id, doctor_id, appointment_id, admission_id, bp_systolic, bp_diastolic, temperature_c, pulse_bpm, weight_kg, height_cm, symptoms, diagnosis_notes, follow_up_date) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, pid);
            ps.setLong(2, did);
            if (apptId != null) ps.setLong(3, apptId); else ps.setNull(3, java.sql.Types.BIGINT);
            if (admId != null) ps.setLong(4, admId); else ps.setNull(4, java.sql.Types.BIGINT);
            ps.setInt(5, sys);
            ps.setInt(6, dia);
            ps.setBigDecimal(7, temp);
            ps.setInt(8, pulse);
            ps.setBigDecimal(9, wt);
            ps.setBigDecimal(10, ht);
            ps.setString(11, symptoms);
            ps.setString(12, notes);
            ps.setDate(13, Date.valueOf(followUp));
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long insertPrescription(Connection conn, long diagId, long pid, long did, String status, String notes, Long dispBy) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO prescriptions (diagnosis_id, patient_id, doctor_id, status, notes, dispensed_at, dispensed_by) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, diagId);
            ps.setLong(2, pid);
            ps.setLong(3, did);
            ps.setString(4, status);
            ps.setString(5, notes);
            if (dispBy != null) {
                ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now().minusHours(1)));
                ps.setLong(7, dispBy);
            } else {
                ps.setNull(6, java.sql.Types.TIMESTAMP);
                ps.setNull(7, java.sql.Types.BIGINT);
            }
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static void insertPrescriptionItem(Connection conn, long rxId, long medId, String dosage, String freq,
                                               int days, int qty, BigDecimal price, boolean billed) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO prescription_items (prescription_id, medicine_id, dosage, frequency, duration_days, quantity, unit_price, is_billed) VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setLong(1, rxId);
            ps.setLong(2, medId);
            ps.setString(3, dosage);
            ps.setString(4, freq);
            ps.setInt(5, days);
            ps.setInt(6, qty);
            ps.setBigDecimal(7, price);
            ps.setBoolean(8, billed);
            ps.executeUpdate();
        }
    }

    private static void insertLabTest(Connection conn, String code, long pid, Long diagId, Long docId,
                                      String name, String cat, BigDecimal fee, String status, String result,
                                      String normal, String remarks, boolean billed) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO lab_tests (test_code, patient_id, diagnosis_id, ordered_by_doctor_id, test_name, category, fee, status, result_value, normal_range, remarks, completed_at, is_billed) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setString(1, code);
            ps.setLong(2, pid);
            if (diagId != null) ps.setLong(3, diagId); else ps.setNull(3, java.sql.Types.BIGINT);
            if (docId != null) ps.setLong(4, docId); else ps.setNull(4, java.sql.Types.BIGINT);
            ps.setString(5, name);
            ps.setString(6, cat);
            ps.setBigDecimal(7, fee);
            ps.setString(8, status);
            ps.setString(9, result);
            ps.setString(10, normal);
            ps.setString(11, remarks);
            if ("COMPLETED".equals(status)) ps.setTimestamp(12, Timestamp.valueOf(LocalDateTime.now().minusHours(2)));
            else ps.setNull(12, java.sql.Types.TIMESTAMP);
            ps.setBoolean(13, billed);
            ps.executeUpdate();
        }
    }

    private static void seedHistoricalInvoice(Connection conn, String invNo, long pid, BigDecimal amount,
                                              String method, long cashId, LocalDateTime when) throws SQLException {
        long invId;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO invoices (invoice_no, patient_id, subtotal, discount, tax_amount, total_amount, paid_amount, status, notes, created_by, created_at) VALUES (?,?,?,0,0,?,?,'PAID','Hospital clinical settlement',?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, invNo);
            ps.setLong(2, pid);
            ps.setBigDecimal(3, amount);
            ps.setBigDecimal(4, amount);
            ps.setBigDecimal(5, amount);
            ps.setLong(6, cashId);
            ps.setTimestamp(7, Timestamp.valueOf(when));
            ps.executeUpdate();
            invId = generatedKey(ps);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO invoice_items (invoice_id, item_type, description, quantity, unit_price, line_total) VALUES (?,'CONSULTATION','Consultation & Clinical Services',1,?,?)")) {
            ps.setLong(1, invId);
            ps.setBigDecimal(2, amount);
            ps.setBigDecimal(3, amount);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO payments (invoice_id, amount, payment_method, reference_no, received_by, paid_at) VALUES (?,?,?,?,?,?)")) {
            ps.setLong(1, invId);
            ps.setBigDecimal(2, amount);
            ps.setString(3, method);
            ps.setString(4, "REF-" + invNo);
            ps.setLong(5, cashId);
            ps.setTimestamp(6, Timestamp.valueOf(when));
            ps.executeUpdate();
        }
    }

    private static long generatedKey(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) return rs.getLong(1);
            throw new SQLException("Failed to retrieve generated key.");
        }
    }
}
