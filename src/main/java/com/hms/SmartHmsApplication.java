package com.hms;

import com.hms.config.DatabaseManager;
import com.hms.config.ThemeManager;
import com.hms.controller.AdminSettingsController;
import com.hms.controller.AppointmentController;
import com.hms.controller.AuthController;
import com.hms.controller.BillingController;
import com.hms.controller.ClinicalController;
import com.hms.controller.DashboardController;
import com.hms.controller.DoctorStaffController;
import com.hms.controller.MainNavigationController;
import com.hms.controller.PatientController;
import com.hms.controller.PharmacyController;
import com.hms.controller.WardController;
import com.hms.model.Role;
import com.hms.model.User;
import com.hms.service.AppointmentService;
import com.hms.service.AuthService;
import com.hms.service.BillingService;
import com.hms.service.ClinicalService;
import com.hms.service.DashboardService;
import com.hms.service.DoctorStaffService;
import com.hms.service.PatientService;
import com.hms.service.PdfQrExportService;
import com.hms.service.PharmacyService;
import com.hms.service.SystemAdminService;
import com.hms.service.WardService;
import com.hms.util.SessionContext;
import com.hms.util.SvgIcons;
import com.hms.view.appointment.AppointmentOpdView;
import com.hms.view.auth.LoginView;
import com.hms.view.billing.SmartBillingView;
import com.hms.view.clinical.ClinicalDiagnosisView;
import com.hms.view.clinical.LabTestView;
import com.hms.view.dashboard.DashboardView;
import com.hms.view.doctor.DoctorStaffView;
import com.hms.view.patient.PatientDirectoryView;
import com.hms.view.pharmacy.PharmacyView;
import com.hms.view.settings.AdminSettingsView;
import com.hms.view.shell.MainFrame;
import com.hms.view.ward.WardBedBoardView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * SmartHMS Main Entry Point.
 * Bootstraps FlatLaf clinical theme, initializes HikariCP DB + normalized schema, and launches MVC shell.
 */
public final class SmartHmsApplication {
    private static final Logger log = LoggerFactory.getLogger(SmartHmsApplication.class);

    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(DatabaseManager::shutdown));

        SwingUtilities.invokeLater(() -> {
            ThemeManager.setupInitialTheme();
            try {
                DatabaseManager.initialize();
            } catch (Exception ex) {
                log.error("Database initialization failed", ex);
                JOptionPane.showMessageDialog(null,
                        "Failed to connect to database:\n" + ex.getMessage(),
                        "SmartHMS Startup Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            launchLoginFlow();
        });
    }

    private static void launchLoginFlow() {
        AuthService authService = new AuthService();
        LoginView loginView = new LoginView();
        AuthController authController = new AuthController(authService, loginView,
                user -> launchMainWorkspace(user, authService));
        authController.showLogin();
    }

    private static void launchMainWorkspace(User user, AuthService authService) {
        // Instantiate Services (Business Layer)
        PatientService patientService = new PatientService();
        DoctorStaffService doctorStaffService = new DoctorStaffService();
        AppointmentService appointmentService = new AppointmentService();
        WardService wardService = new WardService();
        ClinicalService clinicalService = new ClinicalService();
        PharmacyService pharmacyService = new PharmacyService();
        BillingService billingService = new BillingService();
        DashboardService dashboardService = new DashboardService();
        PdfQrExportService pdfQrService = new PdfQrExportService();
        SystemAdminService adminService = new SystemAdminService();

        // Instantiate Controllers (MVC Control Layer)
        PatientController patientCtrl = new PatientController(patientService, pdfQrService, adminService);
        DoctorStaffController docStaffCtrl = new DoctorStaffController(doctorStaffService);
        AppointmentController apptCtrl = new AppointmentController(appointmentService, patientService, doctorStaffService);
        WardController wardCtrl = new WardController(wardService, patientService, doctorStaffService);
        ClinicalController clinicalCtrl = new ClinicalController(clinicalService, patientService, doctorStaffService,
                pharmacyService, pdfQrService, adminService);
        PharmacyController pharmacyCtrl = new PharmacyController(pharmacyService);
        BillingController billingCtrl = new BillingController(billingService, patientService, pdfQrService, adminService);
        DashboardController dashCtrl = new DashboardController(dashboardService);
        AdminSettingsController adminCtrl = new AdminSettingsController(adminService, authService);

        // Build Unified MainFrame Shell & Register Role-Filtered Views
        MainFrame mainFrame = new MainFrame(user);
        new MainNavigationController(mainFrame, authService, SmartHmsApplication::launchLoginFlow);

        DashboardView dashboardView = new DashboardView(dashCtrl, mainFrame::showModule, mainFrame::updateAlertCount);
        PatientDirectoryView patientView = new PatientDirectoryView(patientCtrl);
        AppointmentOpdView apptView = new AppointmentOpdView(apptCtrl);
        DoctorStaffView doctorStaffView = new DoctorStaffView(docStaffCtrl);
        WardBedBoardView wardView = new WardBedBoardView(wardCtrl);
        ClinicalDiagnosisView diagnosisView = new ClinicalDiagnosisView(clinicalCtrl);
        PharmacyView pharmacyView = new PharmacyView(pharmacyCtrl);
        LabTestView labView = new LabTestView(clinicalCtrl);
        SmartBillingView billingView = new SmartBillingView(billingCtrl);
        AdminSettingsView settingsView = new AdminSettingsView(adminCtrl);

        // Role-Adaptive Sidebar Visibility Matrix
        mainFrame.registerModule("dashboard", "Dashboard", "Hospital Operations Dashboard",
                "Real-time facility KPIs, 7-day analytics, OPD queue & alerts", SvgIcons.Name.DASHBOARD,
                dashboardView, true);
        mainFrame.registerModule("patients", "Patients (EMR)", "Patients & Electronic Medical Records",
                "Live directory, allergy alerts, tabbed EMR & QR ID cards", SvgIcons.Name.PATIENTS,
                patientView, SessionContext.hasAnyRole(Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST, Role.NURSE, Role.CASHIER));
        mainFrame.registerModule("appointments", "Appointments & OPD", "Smart Appointments & Live OPD Queue",
                "Conflict-free doctor slots & live token queue management", SvgIcons.Name.APPOINTMENTS,
                apptView, SessionContext.hasAnyRole(Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST, Role.NURSE));
        mainFrame.registerModule("doctors", "Doctors & Staff", "Doctors, Schedules & Staff Directory",
                "Manage consulting hours, fees & hospital personnel", SvgIcons.Name.DOCTORS,
                doctorStaffView, SessionContext.hasAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR));
        mainFrame.registerModule("wards", "Wards & Beds", "Visual Ward & Bed Occupancy Map",
                "Atomic inpatient admissions, bed allocation & discharges", SvgIcons.Name.WARDS,
                wardView, SessionContext.hasAnyRole(Role.ADMIN, Role.DOCTOR, Role.NURSE, Role.RECEPTIONIST));
        mainFrame.registerModule("diagnosis", "Diagnosis & Rx", "Clinical Care, Smart Vitals & e-Prescription",
                "Allergy safety alerts, auto-highlighting vitals & prescriptions", SvgIcons.Name.DIAGNOSIS,
                diagnosisView, SessionContext.hasAnyRole(Role.ADMIN, Role.DOCTOR, Role.NURSE));
        mainFrame.registerModule("pharmacy", "Pharmacy", "Pharmacy Inventory & e-Prescription Dispensing",
                "Live stock deduction, reorder warnings & expiry blocks", SvgIcons.Name.PHARMACY,
                pharmacyView, SessionContext.hasAnyRole(Role.ADMIN, Role.PHARMACIST, Role.DOCTOR));
        mainFrame.registerModule("lab", "Laboratory", "Diagnostic Laboratory & PDF Reports",
                "Order tests, record findings & export branded PDF lab reports", SvgIcons.Name.LAB,
                labView, SessionContext.hasAnyRole(Role.ADMIN, Role.LAB_TECH, Role.DOCTOR));
        mainFrame.registerModule("billing", "Smart Billing", "Auto-Itemized Billing & Payment Settlements",
                "Auto-synced charges, Cash/Card/Insurance & OpenPDF invoices", SvgIcons.Name.BILLING,
                billingView, SessionContext.hasAnyRole(Role.ADMIN, Role.CASHIER, Role.RECEPTIONIST));
        mainFrame.registerModule("settings", "Settings & Admin", "Hospital Profile, RBAC Users & SQL Backup",
                "Manage hospital identity, access control & audit logs", SvgIcons.Name.SETTINGS,
                settingsView, true);

        // Global Command Bar Hooks (Ctrl+K search, Alerts bell, + New Patient quick CTA)
        boolean canRegisterPatient = SessionContext.hasAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.NURSE, Role.DOCTOR);
        mainFrame.setQuickNewPatientVisible(canRegisterPatient);
        mainFrame.setOnQuickNewPatient(() -> {
            mainFrame.showModule("patients");
            patientView.openRegisterDialog();
        });
        mainFrame.setOnGlobalSearch(q -> {
            if (SessionContext.hasAnyRole(Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST, Role.NURSE, Role.CASHIER)) {
                mainFrame.showModule("patients");
                patientView.applyExternalSearch(q);
            }
        });
        mainFrame.setOnAlertsClicked(() -> mainFrame.showModule("dashboard"));

        // Default landing module by role
        String defaultTab;
        switch (user.getRole()) {
            case PHARMACIST: defaultTab = "pharmacy"; break;
            case LAB_TECH: defaultTab = "lab"; break;
            case CASHIER: defaultTab = "billing"; break;
            case NURSE: defaultTab = "wards"; break;
            default: defaultTab = "dashboard"; break;
        }
        mainFrame.showModule(defaultTab);
        mainFrame.setVisible(true);
    }
}
