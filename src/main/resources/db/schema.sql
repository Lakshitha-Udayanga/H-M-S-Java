-- SmartHMS - Normalized Relational Schema (Classpath copy for auto-initialization)
-- Kept identical to database/01_schema.sql

CREATE TABLE IF NOT EXISTS hospital_settings (
    setting_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hospital_name VARCHAR(150) NOT NULL,
    tagline VARCHAR(200),
    address VARCHAR(255),
    phone VARCHAR(50),
    email VARCHAR(120),
    tax_rate_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    currency_code VARCHAR(10) NOT NULL DEFAULT 'LKR',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(30) NOT NULL,
    theme_preference VARCHAR(15) NOT NULL DEFAULT 'LIGHT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS patients (
    patient_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_code VARCHAR(30) NOT NULL UNIQUE,
    nic_no VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(15) NOT NULL,
    blood_group VARCHAR(10) NOT NULL,
    contact_no VARCHAR(25) NOT NULL,
    emergency_contact VARCHAR(120),
    address VARCHAR(255) NOT NULL,
    allergies VARCHAR(500),
    chronic_conditions VARCHAR(500),
    registered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS doctors (
    doctor_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_code VARCHAR(30) NOT NULL UNIQUE,
    user_id BIGINT NULL,
    nic_no VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    gender VARCHAR(15) NOT NULL,
    blood_group VARCHAR(10) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    license_no VARCHAR(60),
    consultation_fee DECIMAL(10,2) NOT NULL DEFAULT 2500.00,
    contact_no VARCHAR(25) NOT NULL,
    email VARCHAR(120),
    address VARCHAR(255),
    visiting_days VARCHAR(100) NOT NULL DEFAULT 'MON,TUE,WED,THU,FRI',
    visit_start_time TIME NOT NULL DEFAULT '08:30:00',
    visit_end_time TIME NOT NULL DEFAULT '16:30:00',
    joining_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS employees (
    employee_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    user_id BIGINT NULL,
    nic_no VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    gender VARCHAR(15) NOT NULL,
    blood_group VARCHAR(10) NOT NULL,
    job_role VARCHAR(80) NOT NULL,
    department VARCHAR(80) NOT NULL,
    contact_no VARCHAR(25) NOT NULL,
    email VARCHAR(120),
    address VARCHAR(255),
    date_of_birth DATE,
    joining_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS wards (
    ward_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ward_code VARCHAR(20) NOT NULL UNIQUE,
    ward_name VARCHAR(100) NOT NULL,
    ward_type VARCHAR(30) NOT NULL,
    daily_rate DECIMAL(10,2) NOT NULL,
    floor_no VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS beds (
    bed_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ward_id BIGINT NOT NULL,
    bed_number VARCHAR(20) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_beds_ward FOREIGN KEY (ward_id) REFERENCES wards(ward_id)
);

CREATE TABLE IF NOT EXISTS appointments (
    appointment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_no INT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'SCHEDULED',
    reason VARCHAR(255),
    is_billed BOOLEAN NOT NULL DEFAULT FALSE,
    created_by BIGINT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_appt_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_appt_user FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS admissions (
    admission_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admission_code VARCHAR(30) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    bed_id BIGINT NOT NULL,
    attending_doctor_id BIGINT NOT NULL,
    admitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    discharged_at TIMESTAMP NULL,
    admission_reason VARCHAR(255),
    discharge_summary VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ADMITTED',
    is_billed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_adm_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_adm_bed FOREIGN KEY (bed_id) REFERENCES beds(bed_id),
    CONSTRAINT fk_adm_doctor FOREIGN KEY (attending_doctor_id) REFERENCES doctors(doctor_id)
);

CREATE TABLE IF NOT EXISTS diagnoses (
    diagnosis_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_id BIGINT NULL,
    admission_id BIGINT NULL,
    bp_systolic INT NULL,
    bp_diastolic INT NULL,
    temperature_c DECIMAL(4,1) NULL,
    pulse_bpm INT NULL,
    weight_kg DECIMAL(5,2) NULL,
    height_cm DECIMAL(5,2) NULL,
    symptoms VARCHAR(500) NOT NULL,
    diagnosis_notes VARCHAR(1000) NOT NULL,
    follow_up_date DATE NULL,
    diagnosed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_diag_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_diag_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_diag_appt FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id) ON DELETE SET NULL,
    CONSTRAINT fk_diag_adm FOREIGN KEY (admission_id) REFERENCES admissions(admission_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS medicines (
    medicine_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    medicine_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    batch_no VARCHAR(50) NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    stock_qty INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 20,
    expiry_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS prescriptions (
    prescription_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    diagnosis_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes VARCHAR(500),
    prescribed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    dispensed_at TIMESTAMP NULL,
    dispensed_by BIGINT NULL,
    CONSTRAINT fk_rx_diag FOREIGN KEY (diagnosis_id) REFERENCES diagnoses(diagnosis_id),
    CONSTRAINT fk_rx_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_rx_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_rx_user FOREIGN KEY (dispensed_by) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS prescription_items (
    item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prescription_id BIGINT NOT NULL,
    medicine_id BIGINT NOT NULL,
    dosage VARCHAR(60) NOT NULL,
    frequency VARCHAR(60) NOT NULL,
    duration_days INT NOT NULL DEFAULT 1,
    quantity INT NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    is_billed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_rxi_rx FOREIGN KEY (prescription_id) REFERENCES prescriptions(prescription_id) ON DELETE CASCADE,
    CONSTRAINT fk_rxi_med FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id)
);

CREATE TABLE IF NOT EXISTS lab_tests (
    lab_test_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_code VARCHAR(30) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    diagnosis_id BIGINT NULL,
    ordered_by_doctor_id BIGINT NULL,
    test_name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    fee DECIMAL(10,2) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ORDERED',
    result_value VARCHAR(255),
    normal_range VARCHAR(120),
    remarks VARCHAR(500),
    ordered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    is_billed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_lab_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_lab_diag FOREIGN KEY (diagnosis_id) REFERENCES diagnoses(diagnosis_id) ON DELETE SET NULL,
    CONSTRAINT fk_lab_doc FOREIGN KEY (ordered_by_doctor_id) REFERENCES doctors(doctor_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS invoices (
    invoice_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_no VARCHAR(30) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    admission_id BIGINT NULL,
    subtotal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    discount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
    notes VARCHAR(500),
    created_by BIGINT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_inv_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_inv_adm FOREIGN KEY (admission_id) REFERENCES admissions(admission_id) ON DELETE SET NULL,
    CONSTRAINT fk_inv_user FOREIGN KEY (created_by) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS invoice_items (
    invoice_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    item_type VARCHAR(30) NOT NULL,
    reference_id BIGINT NULL,
    description VARCHAR(255) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(10,2) NOT NULL,
    line_total DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_invi_inv FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS payments (
    payment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    payment_method VARCHAR(25) NOT NULL,
    reference_no VARCHAR(80),
    received_by BIGINT NULL,
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pay_inv FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id),
    CONSTRAINT fk_pay_user FOREIGN KEY (received_by) REFERENCES users(user_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS audit_logs (
    log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    username VARCHAR(60) NOT NULL,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(60),
    details VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
