-- SmartHMS Standalone MySQL 8 Setup Script
-- Run in MySQL Workbench / CLI to create the database before launching in MySQL mode.
-- Note: SmartHMS also auto-seeds realistic hospital data & BCrypt users on first startup!

CREATE DATABASE IF NOT EXISTS smart_hms
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_hms;

-- After creating the database, execute database/01_schema.sql
-- Default accounts created automatically by DatabaseInitializer on first run:
--   admin       / admin123   (ADMIN)
--   dr.fernando / doctor123  (DOCTOR)
--   reception   / recep123   (RECEPTIONIST)
--   nurse       / nurse123   (NURSE)
--   pharmacy    / pharm123   (PHARMACIST)
--   lab         / lab123     (LAB_TECH)
--   cashier     / cash123    (CASHIER)
