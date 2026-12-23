package com.hms.view.settings;

import com.hms.config.DatabaseManager;
import com.hms.config.ThemeManager;
import com.hms.controller.AdminSettingsController;
import com.hms.model.AuditLog;
import com.hms.model.HospitalSettings;
import com.hms.model.Role;
import com.hms.model.User;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.StatusBadgeRenderer;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * Hospital Profile Settings (replaces legacy static About/Contact screenshots),
 * User & RBAC Account Management, Security Audit Trail, and 1-Click SQL Database Backup.
 */
public class AdminSettingsView extends JPanel implements RefreshableView {
    private final AdminSettingsController controller;

    private final JTextField tfHospName = UiFactory.inputField("Hospital Name");
    private final JTextField tfTagline = UiFactory.inputField("Hospital Tagline");
    private final JTextField tfAddress = UiFactory.inputField("Address");
    private final JTextField tfPhone = UiFactory.inputField("Contact Phone");
    private final JTextField tfEmail = UiFactory.inputField("Official Email");
    private final JTextField tfTax = UiFactory.inputField("0.00");
    private HospitalSettings currentSettings;

    private final DefaultTableModel userModel = new DefaultTableModel(
            new Object[]{"ID", "Username", "Full Name", "Role", "Last Login", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable userTable = new JTable(userModel);
    private List<User> users = new ArrayList<>();

    private final DefaultTableModel auditModel = new DefaultTableModel(
            new Object[]{"Time", "User", "Action", "Module", "Ref ID", "Details"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable auditTable = new JTable(auditModel);

    public AdminSettingsView(AdminSettingsController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[grow]", "[grow]"));
        setOpaque(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.fontBodyBold());
        tabs.addTab("Hospital Profile & Billing Settings", buildHospitalTab());
        if (SessionContext.hasAnyRole(Role.ADMIN)) {
            tabs.addTab("Users & Role-Based Access (RBAC)", buildUsersTab());
            tabs.addTab("Audit Trail & Database Backup", buildAuditBackupTab());
        }
        add(tabs, "grow");
    }

    private JPanel buildHospitalTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 24, fillx, wrap 2", "[grow, fill]16[grow, fill]"));
        card.add(UiFactory.sectionTitle("Hospital Identity & Invoice Branding"), "span 2");
        card.add(UiFactory.mutedLabel("Printed on all PDF Invoices, Lab Reports, and QR Patient ID Cards  •  Active DB: "
                + DatabaseManager.getActiveDatabaseLabel()), "span 2, gapbottom 12");

        card.add(UiFactory.mutedLabel("Hospital Name *")); card.add(UiFactory.mutedLabel("Tagline"));
        card.add(tfHospName, "h 36!"); card.add(tfTagline, "h 36!");

        card.add(UiFactory.mutedLabel("Address"), "gaptop 8"); card.add(UiFactory.mutedLabel("Telephone *"), "gaptop 8");
        card.add(tfAddress, "h 36!"); card.add(tfPhone, "h 36!");

        card.add(UiFactory.mutedLabel("Email Address"), "gaptop 8"); card.add(UiFactory.mutedLabel("Default Tax Rate (%)"), "gaptop 8");
        card.add(tfEmail, "h 36!"); card.add(tfTax, "h 36!");

        JButton btnSave = UiFactory.primaryButton("Save Hospital Settings");
        btnSave.setVisible(SessionContext.hasAnyRole(Role.ADMIN));
        btnSave.addActionListener(e -> saveHospitalProfile());
        card.add(btnSave, "span 2, right, gaptop 16, h 38!");
        return card;
    }

    private JPanel buildUsersTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][][]"));
        top.setOpaque(false);
        top.add(UiFactory.sectionTitle("Hospital System Users (BCrypt Protected)"), "growx");

        JButton btnAdd = UiFactory.primaryButton("+ New Staff User");
        JButton btnToggle = UiFactory.secondaryButton("Toggle Active");
        JButton btnResetPw = UiFactory.secondaryButton("Reset Password");

        btnAdd.addActionListener(e -> openNewUserDialog());
        btnToggle.addActionListener(e -> toggleSelectedUser());
        btnResetPw.addActionListener(e -> resetSelectedPassword());

        top.add(btnAdd, "h 34!");
        top.add(btnToggle, "h 34!");
        top.add(btnResetPw, "h 34!");

        UiFactory.styleTable(userTable);
        userTable.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        userTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(userTable), "grow");
        return card;
    }

    private JPanel buildAuditBackupTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][]"));
        top.setOpaque(false);
        top.add(UiFactory.sectionTitle("Security Audit Logs & Backup"), "growx");

        JButton btnBackup = UiFactory.primaryButton("Export Full SQL Backup");
        JButton btnRef = UiFactory.secondaryButton("Refresh Logs");
        btnBackup.addActionListener(e -> AsyncTask.run(controller::exportBackup,
                path -> ToastNotification.show(this, "SQL Backup saved to: " + path.toAbsolutePath(), ToastNotification.Type.SUCCESS),
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR)));
        btnRef.addActionListener(e -> loadAudit());

        top.add(btnBackup, "h 36!");
        top.add(btnRef, "h 36!");

        UiFactory.styleTable(auditTable);
        auditTable.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(auditTable), "grow");
        return card;
    }

    private void saveHospitalProfile() {
        try {
            HospitalSettings s = currentSettings != null ? currentSettings : new HospitalSettings();
            s.setHospitalName(tfHospName.getText().trim());
            s.setTagline(tfTagline.getText().trim());
            s.setAddress(tfAddress.getText().trim());
            s.setPhone(tfPhone.getText().trim());
            s.setEmail(tfEmail.getText().trim());
            s.setTaxRatePercent(ValidationUtil.parseNonNegativeMoney(tfTax.getText(), "Tax Rate"));
            AsyncTask.runVoid(() -> controller.saveSettings(s),
                    () -> ToastNotification.show(this, "Hospital profile updated!", ToastNotification.Type.SUCCESS),
                    err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
        } catch (Exception ex) {
            ToastNotification.show(this, ex.getMessage(), ToastNotification.Type.ERROR);
        }
    }

    private void openNewUserDialog() {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Create New Staff User",
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextField tfU = UiFactory.inputField("username");
        JTextField tfName = UiFactory.inputField("Full Name");
        JPasswordField tfPw = new JPasswordField();
        JComboBox<Role> cbRole = new JComboBox<>(Role.values());
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 1", "[grow, fill]"));
        p.add(UiFactory.mutedLabel("Username *")); p.add(tfU, "h 34!");
        p.add(UiFactory.mutedLabel("Full Name *"), "gaptop 6"); p.add(tfName, "h 34!");
        p.add(UiFactory.mutedLabel("Password (min 6 chars) *"), "gaptop 6"); p.add(tfPw, "h 34!");
        p.add(UiFactory.mutedLabel("Assigned Role *"), "gaptop 6"); p.add(cbRole, "h 34!");
        p.add(errLbl, "gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton("Create Account");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> AsyncTask.run(
                () -> controller.createUser(tfU.getText(), new String(tfPw.getPassword()), tfName.getText(), (Role) cbRole.getSelectedItem()),
                created -> {
                    ToastNotification.show(this, "Created account: " + created.getUsername(), ToastNotification.Type.SUCCESS);
                    dlg.dispose();
                    loadUsers();
                }, err -> errLbl.setText(err.getMessage())));

        JPanel foot = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        foot.add(new JLabel(), "growx");
        foot.add(btnCancel);
        foot.add(btnSave, "gapleft 8");
        p.add(foot, "growx");

        dlg.setContentPane(p);
        dlg.setMinimumSize(new Dimension(420, 340));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void toggleSelectedUser() {
        int r = userTable.getSelectedRow();
        if (r < 0) return;
        User u = users.get(userTable.convertRowIndexToModel(r));
        if (u.getUsername().equalsIgnoreCase(SessionContext.currentUsername())) {
            ToastNotification.show(this, "You cannot deactivate your own active session.", ToastNotification.Type.WARNING);
            return;
        }
        u.setActive(!u.isActive());
        AsyncTask.runVoid(() -> controller.updateUser(u), () -> {
            ToastNotification.show(this, u.getUsername() + " is now " + (u.isActive() ? "Active" : "Inactive"), ToastNotification.Type.INFO);
            loadUsers();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void resetSelectedPassword() {
        int r = userTable.getSelectedRow();
        if (r < 0) return;
        User u = users.get(userTable.convertRowIndexToModel(r));
        String pw = JOptionPane.showInputDialog(this, "Enter new password for " + u.getUsername() + " (min 6 chars):");
        if (pw == null || pw.trim().isEmpty()) return;
        AsyncTask.runVoid(() -> controller.resetPassword(u.getUserId(), pw),
                () -> ToastNotification.show(this, "Password updated for " + u.getUsername(), ToastNotification.Type.SUCCESS),
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void loadSettings() {
        AsyncTask.run(controller::getSettings, s -> {
            currentSettings = s;
            tfHospName.setText(s.getHospitalName());
            tfTagline.setText(s.getTagline() != null ? s.getTagline() : "");
            tfAddress.setText(s.getAddress() != null ? s.getAddress() : "");
            tfPhone.setText(s.getPhone() != null ? s.getPhone() : "");
            tfEmail.setText(s.getEmail() != null ? s.getEmail() : "");
            tfTax.setText(s.getTaxRatePercent() != null ? s.getTaxRatePercent().toPlainString() : "0.00");
        }, err -> {});
    }

    private void loadUsers() {
        if (!SessionContext.hasAnyRole(Role.ADMIN)) return;
        AsyncTask.run(controller::listUsers, list -> {
            users = list;
            userModel.setRowCount(0);
            for (User u : list) {
                userModel.addRow(new Object[]{
                        u.getUserId(), u.getUsername(), u.getFullName(),
                        u.getRole().getDisplayName(),
                        DateUtil.formatDateTime(u.getLastLoginAt()),
                        u.isActive() ? "Active" : "Inactive"
                });
            }
        }, err -> {});
    }

    private void loadAudit() {
        if (!SessionContext.hasAnyRole(Role.ADMIN)) return;
        AsyncTask.run(controller::loadAuditLogs, list -> {
            auditModel.setRowCount(0);
            for (AuditLog log : list) {
                auditModel.addRow(new Object[]{
                        DateUtil.formatDateTime(log.getCreatedAt()), log.getUsername(),
                        log.getAction(), log.getEntityType(),
                        log.getEntityId() != null ? log.getEntityId() : "-", log.getDetails()
                });
            }
        }, err -> {});
    }

    @Override
    public void refreshData() {
        loadSettings();
        loadUsers();
        loadAudit();
    }
}
