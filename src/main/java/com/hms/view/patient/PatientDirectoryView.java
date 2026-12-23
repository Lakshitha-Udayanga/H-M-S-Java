package com.hms.view.patient;

import com.hms.config.ThemeManager;
import com.hms.controller.PatientController;
import com.hms.model.Admission;
import com.hms.model.Appointment;
import com.hms.model.Diagnosis;
import com.hms.model.Invoice;
import com.hms.model.LabTest;
import com.hms.model.Patient;
import com.hms.model.Role;
import com.hms.service.PatientService;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
import com.hms.util.SessionContext;
import com.hms.util.SvgIcons;
import com.hms.util.ValidationUtil;
import com.hms.view.components.PillBadge;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.StatusBadgeRenderer;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;

import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * SmartHMS Patient Directory & Slide-Over Electronic Medical Record (EMR) Drawer.
 * Implements Mockup #3: Live filter pills, instant search, blood/status pills, QR preview & 5-tab EMR summary.
 */
public class PatientDirectoryView extends JPanel implements RefreshableView {
    private final PatientController controller;

    private final JTextField txtSearch = UiFactory.searchField("Search by patient name, NIC, phone, or code...");
    private final JToggleButton pillAll = UiFactory.filterPill("All Patients", true);
    private final JToggleButton pillAdmitted = UiFactory.filterPill("Admitted", false);
    private final JToggleButton pillOpd = UiFactory.filterPill("OPD Today", false);
    private final JToggleButton pillAllergy = UiFactory.filterPill("Allergy Flag", false);
    private String activeFilter = "ALL";

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Code", "Patient Name", "NIC No", "Blood", "Contact", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<Patient> currentPatients = new ArrayList<>();
    private Patient selectedPatient;

    // Right Slide-Over EMR Drawer
    private final RoundedCard emrDrawer = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]"));
    private final JLabel lblAvatar = new JLabel("NP", SwingConstants.CENTER);
    private final JLabel lblEmrName = new JLabel("Select a patient");
    private final JLabel lblEmrCode = new JLabel("Click any row to inspect EMR & QR card");
    private final PillBadge badgeAllergy = new PillBadge("No Allergies", ThemeManager.successBg(), ThemeManager.success());
    private final JLabel lblQrPreview = new JLabel();
    private final JLabel lblRecordCount = UiFactory.mutedLabel("0 Active Records");

    private final JTextArea txtOverview = new JTextArea();
    private final JTextArea txtDiagnoses = new JTextArea();
    private final JTextArea txtAdmissions = new JTextArea();
    private final JTextArea txtLabs = new JTextArea();
    private final JTextArea txtInvoices = new JTextArea();

    private final JButton btnEdit = UiFactory.secondaryButton("Edit");
    private final JButton btnArchive = UiFactory.dangerButton("Archive");
    private final JButton btnQrPdf = UiFactory.primaryButton("Print QR ID Card");

    public PatientDirectoryView(PatientController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[grow 64]18[380!, fill]", "[][grow]"));
        setOpaque(false);

        add(buildToolbar(), "span 2, growx, wrap");
        add(buildDirectoryCard(), "grow");
        add(buildEmrDrawer(), "grow");
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0 0 12 0, fillx", "[grow 50]12[][][][][grow][]"));
        bar.setOpaque(false);

        ButtonGroup grp = new ButtonGroup();
        grp.add(pillAll);
        grp.add(pillAdmitted);
        grp.add(pillOpd);
        grp.add(pillAllergy);

        pillAll.addActionListener(e -> { activeFilter = "ALL"; refreshData(); });
        pillAdmitted.addActionListener(e -> { activeFilter = "ADMITTED"; refreshData(); });
        pillOpd.addActionListener(e -> { activeFilter = "OPD_TODAY"; refreshData(); });
        pillAllergy.addActionListener(e -> { activeFilter = "ALLERGY"; refreshData(); });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshData(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshData(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshData(); }
        });

        JButton btnAdd = UiFactory.primaryButton("+ Register Patient");
        btnAdd.addActionListener(e -> openRegisterDialog());
        btnAdd.setVisible(SessionContext.hasAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.NURSE, Role.DOCTOR));

        bar.add(txtSearch, "growx, h 36!");
        bar.add(pillAll, "h 34!");
        bar.add(pillAdmitted, "h 34!");
        bar.add(pillOpd, "h 34!");
        bar.add(pillAllergy, "h 34!");
        bar.add(new JLabel(), "growx");
        bar.add(btnAdd, "h 36!");
        return bar;
    }

    private RoundedCard buildDirectoryCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow]", "[][grow]"));

        JPanel head = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        head.setOpaque(false);
        head.add(UiFactory.sectionTitle("Patient Directory"));
        head.add(lblRecordCount, "right");

        UiFactory.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(115);
        table.getColumnModel().getColumn(1).setPreferredWidth(175);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(105);
        table.getColumnModel().getColumn(5).setPreferredWidth(105);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = table.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = table.convertRowIndexToModel(viewRow);
                    if (modelRow >= 0 && modelRow < currentPatients.size()) {
                        loadPatientDrawer(currentPatients.get(modelRow));
                    }
                }
            }
        });

        card.add(head, "growx, gapbottom 8");
        card.add(UiFactory.cleanScroll(table), "grow");
        return card;
    }

    private RoundedCard buildEmrDrawer() {
        JPanel top = new JPanel(new MigLayout("insets 0, fillx", "[48!]12[grow][]"));
        top.setOpaque(false);

        lblAvatar.setOpaque(true);
        lblAvatar.setBackground(ThemeManager.primary());
        lblAvatar.setForeground(Color.WHITE);
        lblAvatar.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblAvatar.setPreferredSize(new Dimension(46, 46));

        JPanel nameBox = new JPanel(new MigLayout("insets 0, wrap 1, gapy 2"));
        nameBox.setOpaque(false);
        lblEmrName.setFont(ThemeManager.fontSection());
        lblEmrCode.setFont(ThemeManager.fontMono());
        lblEmrCode.setForeground(ThemeManager.textSecondary());
        nameBox.add(lblEmrName);
        nameBox.add(lblEmrCode);
        nameBox.add(badgeAllergy, "gaptop 4");

        lblQrPreview.setPreferredSize(new Dimension(78, 78));
        lblQrPreview.setHorizontalAlignment(SwingConstants.CENTER);

        top.add(lblAvatar, "top");
        top.add(nameBox, "growx, top");
        top.add(lblQrPreview, "top, right");

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Overview", UiFactory.cleanScroll(configureReadOnlyArea(txtOverview)));
        tabs.addTab("Diagnoses", UiFactory.cleanScroll(configureReadOnlyArea(txtDiagnoses)));
        tabs.addTab("Admissions", UiFactory.cleanScroll(configureReadOnlyArea(txtAdmissions)));
        tabs.addTab("Labs", UiFactory.cleanScroll(configureReadOnlyArea(txtLabs)));
        tabs.addTab("Invoices", UiFactory.cleanScroll(configureReadOnlyArea(txtInvoices)));

        btnEdit.setEnabled(false);
        btnArchive.setEnabled(false);
        btnQrPdf.setEnabled(false);
        btnQrPdf.setIcon(SvgIcons.of(SvgIcons.Name.QR, 16, Color.WHITE));

        btnEdit.setVisible(SessionContext.hasAnyRole(Role.ADMIN, Role.RECEPTIONIST, Role.NURSE, Role.DOCTOR));
        btnArchive.setVisible(SessionContext.hasAnyRole(Role.ADMIN, Role.RECEPTIONIST));

        btnEdit.addActionListener(e -> openEditDialog());
        btnArchive.addActionListener(e -> archiveSelected());
        btnQrPdf.addActionListener(e -> exportQrPdf());

        JPanel footer = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]"));
        footer.setOpaque(false);
        footer.add(btnQrPdf, "growx, h 36!");
        footer.add(btnEdit, "h 36!");
        footer.add(btnArchive, "h 36!");

        emrDrawer.add(top, "growx");
        emrDrawer.add(tabs, "grow, push, gaptop 10");
        emrDrawer.add(footer, "growx");
        return emrDrawer;
    }

    private JTextArea configureReadOnlyArea(JTextArea ta) {
        ta.setEditable(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setFont(ThemeManager.fontBody());
        ta.setOpaque(false);
        ta.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 6, 10, 6));
        return ta;
    }

    public void applyExternalSearch(String query) {
        txtSearch.setText(query != null ? query : "");
        refreshData();
    }

    public void openRegisterDialog() {
        PatientFormDialog dlg = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), null, p ->
                AsyncTask.run(
                        () -> controller.savePatient(p),
                        saved -> {
                            ToastNotification.show(this, "Patient " + saved.getPatientCode() + " registered!", ToastNotification.Type.SUCCESS);
                            refreshData();
                        },
                        err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR)
                ));
        dlg.setVisible(true);
    }

    private void openEditDialog() {
        if (selectedPatient == null) return;
        PatientFormDialog dlg = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), selectedPatient, p ->
                AsyncTask.run(
                        () -> controller.savePatient(p),
                        saved -> {
                            ToastNotification.show(this, "Updated " + saved.getFullName(), ToastNotification.Type.SUCCESS);
                            refreshData();
                        },
                        err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR)
                ));
        dlg.setVisible(true);
    }

    private void archiveSelected() {
        if (selectedPatient == null) return;
        int c = JOptionPane.showConfirmDialog(this,
                "Archive patient " + selectedPatient.getFullName() + " (" + selectedPatient.getPatientCode() + ")?\n"
                        + "Historical clinical & billing records remain safely preserved.",
                "Archive Patient Record", JOptionPane.YES_NO_OPTION);
        if (c != JOptionPane.YES_OPTION) return;
        Patient target = selectedPatient;
        AsyncTask.runVoid(
                () -> controller.archivePatient(target),
                () -> {
                    ToastNotification.show(this, "Archived " + target.getPatientCode(), ToastNotification.Type.WARNING);
                    selectedPatient = null;
                    refreshData();
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR)
        );
    }

    private void exportQrPdf() {
        if (selectedPatient == null) return;
        Patient target = selectedPatient;
        AsyncTask.run(
                () -> controller.exportQrIdCard(target),
                path -> {
                    ToastNotification.show(this, "QR ID Card saved: " + path.toAbsolutePath(), ToastNotification.Type.SUCCESS);
                    tryOpenFile(path);
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR)
        );
    }

    private void tryOpenFile(Path path) {
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(path.toFile());
        } catch (Exception ignored) {}
    }

    private void loadPatientDrawer(Patient p) {
        this.selectedPatient = p;
        lblAvatar.setText(p.getInitials());
        lblEmrName.setText(p.getFullName());
        lblEmrCode.setText(p.getPatientCode() + " • " + p.getNicNo());

        if (p.hasAllergies()) {
            badgeAllergy.setBadge("Allergy: " + p.getAllergies(), ThemeManager.dangerBg(), ThemeManager.danger());
        } else {
            badgeAllergy.setBadge("No Known Allergies", ThemeManager.successBg(), ThemeManager.success());
        }

        btnEdit.setEnabled(true);
        btnArchive.setEnabled(true);
        btnQrPdf.setEnabled(true);

        AsyncTask.run(() -> {
            PatientService.PatientEmrBundle bundle = controller.loadEmr(p.getPatientId());
            BufferedImage qr = controller.generateQrPreview(p);
            return new Object[]{bundle, qr};
        }, res -> {
            PatientService.PatientEmrBundle emr = (PatientService.PatientEmrBundle) res[0];
            BufferedImage qr = (BufferedImage) res[1];
            lblQrPreview.setIcon(new ImageIcon(qr.getScaledInstance(74, 74, java.awt.Image.SCALE_SMOOTH)));
            renderEmrTabs(emr);
        }, err -> ToastNotification.show(this, "Failed loading EMR: " + err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void renderEmrTabs(PatientService.PatientEmrBundle emr) {
        Patient p = emr.patient();
        txtOverview.setText(String.format(
                "Age / Gender: %d yrs - %s\n"
                + "Date of Birth: %s\n"
                + "Blood Group: %s\n"
                + "Care Status: %s %s\n"
                + "Contact: %s\n"
                + "Emergency: %s\n"
                + "Address: %s\n"
                + "Chronic Conditions: %s\n"
                + "Registered: %s\n",
                p.getAge(), p.getGender().getLabel(),
                DateUtil.formatDate(p.getDateOfBirth()),
                p.getBloodGroup().getLabel(),
                p.getCurrentCareStatus(),
                p.getActiveWardBed() != null ? "(" + p.getActiveWardBed() + ")" : "",
                p.getContactNo(),
                p.getEmergencyContact() != null && !p.getEmergencyContact().trim().isEmpty() ? p.getEmergencyContact() : "-",
                p.getAddress(),
                p.getChronicConditions() != null ? p.getChronicConditions() : "None",
                DateUtil.formatDateTime(p.getRegisteredAt())
        ));
        txtOverview.setCaretPosition(0);

        StringBuilder dgSb = new StringBuilder();
        if (emr.diagnoses().isEmpty()) {
            dgSb.append("No recorded clinical diagnoses yet.");
        } else {
            for (Diagnosis d : emr.diagnoses()) {
                dgSb.append("• ").append(DateUtil.formatDateTime(d.getDiagnosedAt()))
                        .append(" — ").append(d.getDoctorName()).append("\n")
                        .append("  Vitals: BP ").append(d.getFormattedBp())
                        .append(" | Temp ").append(d.getTemperatureC() != null ? d.getTemperatureC() + "°C" : "-")
                        .append(" | BMI ").append(d.calculateBmi() != null ? d.calculateBmi() : "-").append("\n")
                        .append("  Symptoms: ").append(d.getSymptoms()).append("\n")
                        .append("  Notes: ").append(d.getDiagnosisNotes()).append("\n\n");
            }
        }
        txtDiagnoses.setText(dgSb.toString());
        txtDiagnoses.setCaretPosition(0);

        StringBuilder admSb = new StringBuilder();
        if (emr.admissions().isEmpty()) {
            admSb.append("No inpatient ward admissions.");
        } else {
            for (Admission a : emr.admissions()) {
                admSb.append("• ").append(a.getAdmissionCode()).append(" [").append(a.getStatus()).append("]\n")
                        .append("  Ward/Bed: ").append(a.getWardName()).append(" — ").append(a.getBedNumber()).append("\n")
                        .append("  Doctor: ").append(a.getDoctorName()).append("\n")
                        .append("  Admitted: ").append(DateUtil.formatDateTime(a.getAdmittedAt()))
                        .append(" (").append(a.calculateStayDays()).append(" day/s)\n")
                        .append("  Reason: ").append(a.getAdmissionReason()).append("\n\n");
            }
        }
        txtAdmissions.setText(admSb.toString());
        txtAdmissions.setCaretPosition(0);

        StringBuilder labSb = new StringBuilder();
        if (emr.labTests().isEmpty()) {
            labSb.append("No laboratory tests ordered.");
        } else {
            for (LabTest lt : emr.labTests()) {
                labSb.append("• ").append(lt.getTestCode()).append(" — ").append(lt.getTestName())
                        .append(" [").append(lt.getStatus()).append("]\n")
                        .append("  Result: ").append(lt.getResultValue() != null ? lt.getResultValue() : "Pending").append("\n")
                        .append("  Range: ").append(lt.getNormalRange() != null ? lt.getNormalRange() : "-").append("\n\n");
            }
        }
        txtLabs.setText(labSb.toString());
        txtLabs.setCaretPosition(0);

        StringBuilder invSb = new StringBuilder();
        if (emr.invoices().isEmpty()) {
            invSb.append("No invoices generated for this patient yet.");
        } else {
            for (Invoice inv : emr.invoices()) {
                invSb.append("• ").append(inv.getInvoiceNo()).append(" [").append(inv.getStatus()).append("]\n")
                        .append("  Total: ").append(ValidationUtil.formatCurrency(inv.getTotalAmount()))
                        .append(" | Paid: ").append(ValidationUtil.formatCurrency(inv.getPaidAmount()))
                        .append(" | Due: ").append(ValidationUtil.formatCurrency(inv.getBalanceDue())).append("\n")
                        .append("  Date: ").append(DateUtil.formatDateTime(inv.getCreatedAt())).append("\n\n");
            }
        }
        txtInvoices.setText(invSb.toString());
        txtInvoices.setCaretPosition(0);
    }

    @Override
    public void refreshData() {
        String query = txtSearch.getText().trim();
        String filter = activeFilter;
        AsyncTask.run(
                () -> controller.searchPatients(query, filter),
                list -> {
                    currentPatients = list;
                    tableModel.setRowCount(0);
                    for (Patient p : list) {
                        tableModel.addRow(new Object[]{
                                p.getPatientCode(), p.getFullName(), p.getNicNo(),
                                p.getBloodGroup().getLabel(), p.getContactNo(), p.getCurrentCareStatus()
                        });
                    }
                    lblRecordCount.setText(list.size() + " Active Records");
                    if (!list.isEmpty()) {
                        table.setRowSelectionInterval(0, 0);
                    }
                },
                err -> ToastNotification.show(this, "Error loading patients: " + err.getMessage(), ToastNotification.Type.ERROR)
        );
    }

    @Override
    public void onThemeChanged() {
        lblEmrName.setForeground(ThemeManager.textPrimary());
        lblEmrCode.setForeground(ThemeManager.textSecondary());
        if (selectedPatient != null) loadPatientDrawer(selectedPatient);
        repaint();
    }
}
