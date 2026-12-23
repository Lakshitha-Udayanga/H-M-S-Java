# SmartHMS — Smart Hospital Management System (Layered MVC)

A modernized, production-grade **Smart Hospital Management System** re-engineered from the legacy NetBeans `H-M-S-Java` codebase into a clean **Java 1.8+ (JDK 8 / JDK 17) + Maven (3.0.5+ / NetBeans 8.2 & 17) + Swing (FlatLaf) + MySQL 8** desktop application following strict **Layered MVC Architecture** (`View → Controller → Service → DAO → Database`).

*(Original legacy NetBeans files are safely preserved inside `legacy-archive/`.)*

---

## Key Highlights & Smart Features

- **Strict Layered MVC Architecture**:
  - `com.hms.model` — Pure domain models, enums, and DTOs (zero Swing/SQL dependencies)
  - `com.hms.dao` — 100% parameterized `PreparedStatement` + `try-with-resources` + HikariCP connection pool
  - `com.hms.service` — Business logic, atomic transactions, RBAC guards, validation, PDF/QR & backup engines
  - `com.hms.controller` — Clean MVC controllers offloading all DB/IO off the Swing EDT via `AsyncTask` (`SwingWorker`)
  - `com.hms.view` — Modern FlatLaf Light & Night-Shift Dark responsive UI with reusable Smart Components
- **Modern Clinical Smart UI**:
  - Single unified `MainFrame` shell with role-filtered dark-slate sidebar, `TopCommandBar` (`Ctrl+K` Global Search), live **Light/Dark Mode toggle** (`Ctrl+Shift+D`), and non-blocking Toast notifications
  - **Operations Dashboard**: 4 live KPI cards, 7-day Revenue & Visits **XChart** area chart, Live OPD Token Queue, Ward Occupancy progress bars, and Actionable Smart Alerts
  - **Patient EMR & QR ID Cards**: Live filter pills (`All`, `Admitted`, `OPD Today`, `Allergy Flag`), Slide-Over EMR Drawer (5 clinical tabs), live ZXing QR preview, and OpenPDF printable **Patient QR ID Card**
  - **Smart Appointments & OPD Queue**: Auto-generated 30-min doctor slots, double-booking conflict prevention, sequential daily OPD tokens
  - **Visual Ward & Bed Map**: Interactive color-coded bed tiles (`Available` / `Occupied` / `Maintenance`) with atomic Admit & Discharge modals
  - **Clinical Care & Safety**: Pinned crimson **Allergy Alert Banner**, live auto-highlighting Vitals (`BP`, `Temp`, `Pulse`, `Auto BMI`), and integrated e-Prescriptions
  - **Pharmacy & Laboratory**: Atomic stock deduction, automatic expired-batch dispensing block, low-stock/expiry alerts, and branded PDF Lab Reports
  - **Smart Auto-Itemized Billing**: 1-click auto-sync of unbilled Consultations, Ward Stay (`days × rate`), Dispensed Medicines, and Lab Tests with `BigDecimal` math, Cash/Card/Insurance/Partial payments, and branded **OpenPDF Tax Invoices**
- **Security Hardening**:
  - BCrypt salted password hashing (`jBCrypt`), 7 RBAC roles, full Audit Trail, and 1-click portable SQL database backups

---

## Default Demo Staff Accounts

| Role | Username | Password |
| :--- | :--- | :--- |
| Administrator | `admin` | `admin123` |
| Doctor | `dr.fernando` | `doctor123` |
| Receptionist | `reception` | `recep123` |
| Nurse | `nurse` | `nurse123` |
| Pharmacist | `pharmacy` | `pharm123` |
| Lab Technician | `lab` | `lab123` |
| Billing & Cashier | `cashier` | `cash123` |

---

## Quick Start (Build & Run)

### 1. Database Configuration (MySQL 8 or Zero-Setup H2 Auto Mode)
By default (`db.mode=AUTO`), SmartHMS attempts to connect to **MySQL 8** (`jdbc:mysql://localhost:3306/smart_hms`) and, if MySQL is stopped, automatically falls back to an embedded **H2 MySQL-compatible database** (`./data/smart_hms_db`) with full schema & realistic sample data seeded on first run!

To connect to your local MySQL 8 server with custom credentials, copy `src/main/resources/config.properties.example` to `config.properties` in the project root and set your `db.mysql.username` / `db.mysql.password`. Standalone SQL DDL is also provided in `database/01_schema.sql`.

### 2. Build & Run Tests
```powershell
mvn clean package
```
*(Or using NetBeans 17's bundled Maven: `& "C:\Program Files\NetBeans-17\netbeans\java\maven\bin\mvn.cmd" clean package`)*

### 3. Launch SmartHMS
Double-click `run.bat` or run:
```powershell
java -jar target/smart-hms-1.0.0.jar
```

### Keyboard Shortcuts
- `Ctrl+K` — Focus Global Search
- `Ctrl+Shift+D` — Toggle Clinical Light / Night-Shift Dark Theme
- `F5` — Refresh active workspace
