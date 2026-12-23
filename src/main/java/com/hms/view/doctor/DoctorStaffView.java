package com.hms.view.doctor;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.hms.config.ThemeManager;
import com.hms.controller.DoctorStaffController;
import com.hms.model.BloodGroup;
import com.hms.model.Doctor;
import com.hms.model.Employee;
import com.hms.model.Gender;
import com.hms.model.Role;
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
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class DoctorStaffView extends JPanel implements RefreshableView {
    private final DoctorStaffController controller;

    private final JTextField txtDocSearch = UiFactory.searchField("Search doctors by name, specialization, NIC...");
    private final DefaultTableModel docModel = new DefaultTableModel(
            new Object[]{"Code", "Doctor Name", "Specialization", "NIC No", "Contact", "Visiting Hours", "Fee (LKR)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable docTable = new JTable(docModel);
    private List<Doctor> doctors = new ArrayList<>();

    private final JTextField txtStaffSearch = UiFactory.searchField("Search staff by name, role, department, NIC...");
    private final DefaultTableModel staffModel = new DefaultTableModel(
            new Object[]{"Code", "Staff Name", "Job Role", "Department", "NIC No", "Contact", "Joined"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable staffTable = new JTable(staffModel);
    private List<Employee> employees = new ArrayList<>();

    public DoctorStaffView(DoctorStaffController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[grow]", "[grow]"));
        setOpaque(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.fontBodyBold());
        tabs.addTab("Doctors & Visiting Schedules", buildDoctorPanel());
        tabs.addTab("Hospital Staff Directory", buildStaffPanel());
        add(tabs, "grow");
    }

    private JPanel buildDoctorPanel() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][][]"));
        top.setOpaque(false);

        boolean canManage = SessionContext.hasAnyRole(Role.ADMIN);
        JButton btnAdd = UiFactory.primaryButton("+ Add Doctor");
        JButton btnEdit = UiFactory.secondaryButton("Edit");
        JButton btnArchive = UiFactory.dangerButton("Deactivate");
        btnAdd.setVisible(canManage);
        btnEdit.setVisible(canManage);
        btnArchive.setVisible(canManage);

        btnAdd.addActionListener(e -> openDoctorDialog(null));
        btnEdit.addActionListener(e -> {
            Doctor d = selectedDoctor();
            if (d == null) ToastNotification.show(this, "Select a doctor row first.", ToastNotification.Type.WARNING);
            else openDoctorDialog(d);
        });
        btnArchive.addActionListener(e -> {
            Doctor d = selectedDoctor();
            if (d == null) return;
            if (JOptionPane.showConfirmDialog(this, "Deactivate " + d.getFullName() + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                AsyncTask.runVoid(() -> controller.archiveDoctor(d), () -> {
                    ToastNotification.show(this, "Deactivated " + d.getDoctorCode(), ToastNotification.Type.WARNING);
                    loadDoctors();
                }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
            }
        });

        addDocListener(txtDocSearch, this::loadDoctors);
        UiFactory.styleTable(docTable);
        docTable.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());

        top.add(txtDocSearch, "growx, h 36!");
        top.add(btnAdd, "h 36!");
        top.add(btnEdit, "h 36!");
        top.add(btnArchive, "h 36!");

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(docTable), "grow");
        return card;
    }

    private JPanel buildStaffPanel() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][][]"));
        top.setOpaque(false);

        boolean canManage = SessionContext.hasAnyRole(Role.ADMIN);
        JButton btnAdd = UiFactory.primaryButton("+ Add Staff");
        JButton btnEdit = UiFactory.secondaryButton("Edit");
        JButton btnArchive = UiFactory.dangerButton("Deactivate");
        btnAdd.setVisible(canManage);
        btnEdit.setVisible(canManage);
        btnArchive.setVisible(canManage);

        btnAdd.addActionListener(e -> openStaffDialog(null));
        btnEdit.addActionListener(e -> {
            Employee emp = selectedEmployee();
            if (emp == null) ToastNotification.show(this, "Select a staff row first.", ToastNotification.Type.WARNING);
            else openStaffDialog(emp);
        });
        btnArchive.addActionListener(e -> {
            Employee emp = selectedEmployee();
            if (emp == null) return;
            if (JOptionPane.showConfirmDialog(this, "Deactivate " + emp.getFullName() + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                AsyncTask.runVoid(() -> controller.archiveEmployee(emp), () -> {
                    ToastNotification.show(this, "Deactivated " + emp.getEmployeeCode(), ToastNotification.Type.WARNING);
                    loadStaff();
                }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
            }
        });

        addDocListener(txtStaffSearch, this::loadStaff);
        UiFactory.styleTable(staffTable);
        staffTable.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());

        top.add(txtStaffSearch, "growx, h 36!");
        top.add(btnAdd, "h 36!");
        top.add(btnEdit, "h 36!");
        top.add(btnArchive, "h 36!");

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(staffTable), "grow");
        return card;
    }

    private void openDoctorDialog(Doctor existing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add New Doctor" : "Edit Doctor — " + existing.getDoctorCode(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextField tfName = UiFactory.inputField("Dr. Full Name");
        JTextField tfNic = UiFactory.inputField("NIC Number");
        JTextField tfSpec = UiFactory.inputField("e.g., Cardiology, Pediatrics");
        JTextField tfLic = UiFactory.inputField("SLMC-XXXX");
        JTextField tfFee = UiFactory.inputField("2500.00");
        JTextField tfPhone = UiFactory.inputField("0771234567");
        JTextField tfEmail = UiFactory.inputField("doctor@smartcare.lk");
        JTextField tfDays = UiFactory.inputField("MON,TUE,WED,THU,FRI");
        JTextField tfStart = UiFactory.inputField("08:30");
        JTextField tfEnd = UiFactory.inputField("16:30");
        JComboBox<Gender> cbGender = new JComboBox<>(Gender.values());
        JComboBox<BloodGroup> cbBlood = new JComboBox<>(BloodGroup.values());
        DatePickerSettings dps = new DatePickerSettings();
        dps.setFormatForDatesCommonEra("yyyy-MM-dd");
        DatePicker dpJoin = new DatePicker(dps);
        dpJoin.setDate(LocalDate.now());
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        if (existing != null) {
            tfName.setText(existing.getFullName());
            tfNic.setText(existing.getNicNo());
            tfSpec.setText(existing.getSpecialization());
            tfLic.setText(existing.getLicenseNo() != null ? existing.getLicenseNo() : "");
            tfFee.setText(existing.getConsultationFee().toPlainString());
            tfPhone.setText(existing.getContactNo());
            tfEmail.setText(existing.getEmail() != null ? existing.getEmail() : "");
            tfDays.setText(existing.getVisitingDays());
            tfStart.setText(existing.getVisitStartTime().format(DateUtil.TIME_24));
            tfEnd.setText(existing.getVisitEndTime().format(DateUtil.TIME_24));
            cbGender.setSelectedItem(existing.getGender());
            cbBlood.setSelectedItem(existing.getBloodGroup());
            dpJoin.setDate(existing.getJoiningDate());
        } else {
            tfFee.setText("2500.00");
            tfDays.setText("MON,TUE,WED,THU,FRI");
            tfStart.setText("08:30");
            tfEnd.setText("16:30");
        }

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 2", "[grow, fill]14[grow, fill]"));
        p.add(UiFactory.mutedLabel("Full Name *")); p.add(UiFactory.mutedLabel("NIC No *"));
        p.add(tfName, "h 34!"); p.add(tfNic, "h 34!");
        p.add(UiFactory.mutedLabel("Specialization *")); p.add(UiFactory.mutedLabel("SLMC License No"));
        p.add(tfSpec, "h 34!"); p.add(tfLic, "h 34!");
        p.add(UiFactory.mutedLabel("Consultation Fee (LKR) *")); p.add(UiFactory.mutedLabel("Contact No *"));
        p.add(tfFee, "h 34!"); p.add(tfPhone, "h 34!");
        p.add(UiFactory.mutedLabel("Email")); p.add(UiFactory.mutedLabel("Visiting Days"));
        p.add(tfEmail, "h 34!"); p.add(tfDays, "h 34!");
        p.add(UiFactory.mutedLabel("Visit Start (HH:mm)")); p.add(UiFactory.mutedLabel("Visit End (HH:mm)"));
        p.add(tfStart, "h 34!"); p.add(tfEnd, "h 34!");
        p.add(UiFactory.mutedLabel("Gender")); p.add(UiFactory.mutedLabel("Blood Group"));
        p.add(cbGender, "h 34!"); p.add(cbBlood, "h 34!");
        p.add(UiFactory.mutedLabel("Joining Date"), "span 2");
        p.add(dpJoin, "span 2, h 34!");
        p.add(errLbl, "span 2, gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton("Save Doctor");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            try {
                Doctor d = existing != null ? existing : new Doctor();
                d.setFullName(tfName.getText().trim());
                d.setNicNo(tfNic.getText().trim());
                d.setSpecialization(tfSpec.getText().trim());
                d.setLicenseNo(tfLic.getText().trim());
                d.setConsultationFee(ValidationUtil.parseNonNegativeMoney(tfFee.getText(), "Consultation Fee"));
                d.setContactNo(tfPhone.getText().trim());
                d.setEmail(tfEmail.getText().trim());
                d.setVisitingDays(tfDays.getText().trim().toUpperCase());
                d.setVisitStartTime(LocalTime.parse(tfStart.getText().trim()));
                d.setVisitEndTime(LocalTime.parse(tfEnd.getText().trim()));
                d.setGender((Gender) cbGender.getSelectedItem());
                d.setBloodGroup((BloodGroup) cbBlood.getSelectedItem());
                d.setJoiningDate(dpJoin.getDate() != null ? dpJoin.getDate() : LocalDate.now());
                d.setAddress("Bibile, Sri Lanka");

                AsyncTask.run(() -> controller.saveDoctor(d), saved -> {
                    ToastNotification.show(this, "Saved " + saved.getFullName(), ToastNotification.Type.SUCCESS);
                    dlg.dispose();
                    loadDoctors();
                }, err -> errLbl.setText(err.getMessage()));
            } catch (Exception ex) {
                errLbl.setText(ex.getMessage());
            }
        });

        JPanel foot = new JPanel(new MigLayout("insets 6 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        foot.add(new JLabel(), "growx");
        foot.add(btnCancel);
        foot.add(btnSave, "gapleft 8");
        p.add(foot, "span 2, growx");

        dlg.setContentPane(p);
        dlg.setMinimumSize(new Dimension(620, 520));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void openStaffDialog(Employee existing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add Hospital Staff" : "Edit Staff — " + existing.getEmployeeCode(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextField tfName = UiFactory.inputField("Full Name");
        JTextField tfNic = UiFactory.inputField("NIC Number");
        JTextField tfRole = UiFactory.inputField("e.g., Nursing Officer, Pharmacist");
        JTextField tfDept = UiFactory.inputField("e.g., Inpatient Wards, Pharmacy");
        JTextField tfPhone = UiFactory.inputField("0771234567");
        JTextField tfEmail = UiFactory.inputField("staff@smartcare.lk");
        JComboBox<Gender> cbGender = new JComboBox<>(Gender.values());
        JComboBox<BloodGroup> cbBlood = new JComboBox<>(BloodGroup.values());
        DatePickerSettings dps = new DatePickerSettings();
        dps.setFormatForDatesCommonEra("yyyy-MM-dd");
        DatePicker dpJoin = new DatePicker(dps);
        dpJoin.setDate(LocalDate.now());
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        if (existing != null) {
            tfName.setText(existing.getFullName());
            tfNic.setText(existing.getNicNo());
            tfRole.setText(existing.getJobRole());
            tfDept.setText(existing.getDepartment());
            tfPhone.setText(existing.getContactNo());
            tfEmail.setText(existing.getEmail() != null ? existing.getEmail() : "");
            cbGender.setSelectedItem(existing.getGender());
            cbBlood.setSelectedItem(existing.getBloodGroup());
            dpJoin.setDate(existing.getJoiningDate());
        }

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 2", "[grow, fill]14[grow, fill]"));
        p.add(UiFactory.mutedLabel("Full Name *")); p.add(UiFactory.mutedLabel("NIC No *"));
        p.add(tfName, "h 34!"); p.add(tfNic, "h 34!");
        p.add(UiFactory.mutedLabel("Job Role *")); p.add(UiFactory.mutedLabel("Department *"));
        p.add(tfRole, "h 34!"); p.add(tfDept, "h 34!");
        p.add(UiFactory.mutedLabel("Contact No *")); p.add(UiFactory.mutedLabel("Email"));
        p.add(tfPhone, "h 34!"); p.add(tfEmail, "h 34!");
        p.add(UiFactory.mutedLabel("Gender")); p.add(UiFactory.mutedLabel("Blood Group"));
        p.add(cbGender, "h 34!"); p.add(cbBlood, "h 34!");
        p.add(UiFactory.mutedLabel("Joining Date"), "span 2");
        p.add(dpJoin, "span 2, h 34!");
        p.add(errLbl, "span 2, gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton("Save Staff");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            Employee emp = existing != null ? existing : new Employee();
            emp.setFullName(tfName.getText().trim());
            emp.setNicNo(tfNic.getText().trim());
            emp.setJobRole(tfRole.getText().trim());
            emp.setDepartment(tfDept.getText().trim());
            emp.setContactNo(tfPhone.getText().trim());
            emp.setEmail(tfEmail.getText().trim());
            emp.setGender((Gender) cbGender.getSelectedItem());
            emp.setBloodGroup((BloodGroup) cbBlood.getSelectedItem());
            emp.setJoiningDate(dpJoin.getDate() != null ? dpJoin.getDate() : LocalDate.now());
            emp.setAddress("Bibile, Sri Lanka");

            AsyncTask.run(() -> controller.saveEmployee(emp), saved -> {
                ToastNotification.show(this, "Saved " + saved.getFullName(), ToastNotification.Type.SUCCESS);
                dlg.dispose();
                loadStaff();
            }, err -> errLbl.setText(err.getMessage()));
        });

        JPanel foot = new JPanel(new MigLayout("insets 6 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        foot.add(new JLabel(), "growx");
        foot.add(btnCancel);
        foot.add(btnSave, "gapleft 8");
        p.add(foot, "span 2, growx");

        dlg.setContentPane(p);
        dlg.setMinimumSize(new Dimension(580, 460));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private Doctor selectedDoctor() {
        int r = docTable.getSelectedRow();
        if (r < 0) return null;
        return doctors.get(docTable.convertRowIndexToModel(r));
    }

    private Employee selectedEmployee() {
        int r = staffTable.getSelectedRow();
        if (r < 0) return null;
        return employees.get(staffTable.convertRowIndexToModel(r));
    }

    private void addDocListener(JTextField tf, Runnable r) {
        tf.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { r.run(); }
            @Override public void removeUpdate(DocumentEvent e) { r.run(); }
            @Override public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    private void loadDoctors() {
        String q = txtDocSearch.getText().trim();
        AsyncTask.run(() -> controller.listDoctors(q), list -> {
            doctors = list;
            docModel.setRowCount(0);
            for (Doctor d : list) {
                String hrs = d.getVisitStartTime().format(DateUtil.TIME_24) + " - " + d.getVisitEndTime().format(DateUtil.TIME_24);
                docModel.addRow(new Object[]{
                        d.getDoctorCode(), d.getFullName(), d.getSpecialization(), d.getNicNo(),
                        d.getContactNo(), hrs, ValidationUtil.formatCurrency(d.getConsultationFee())
                });
            }
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void loadStaff() {
        String q = txtStaffSearch.getText().trim();
        AsyncTask.run(() -> controller.listEmployees(q), list -> {
            employees = list;
            staffModel.setRowCount(0);
            for (Employee e : list) {
                staffModel.addRow(new Object[]{
                        e.getEmployeeCode(), e.getFullName(), e.getJobRole(), e.getDepartment(),
                        e.getNicNo(), e.getContactNo(), DateUtil.formatDate(e.getJoiningDate())
                });
            }
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void refreshData() {
        loadDoctors();
        loadStaff();
    }
}
