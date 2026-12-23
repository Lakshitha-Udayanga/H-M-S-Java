package com.hms.view.clinical;

import com.hms.config.ThemeManager;
import com.hms.controller.ClinicalController;
import com.hms.model.Doctor;
import com.hms.model.LabTest;
import com.hms.model.Patient;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
import com.hms.util.SvgIcons;
import com.hms.util.ValidationUtil;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.StatusBadgeRenderer;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * Diagnostic Laboratory Orders, Result Entry & Branded PDF Report Export Workspace.
 */
public class LabTestView extends JPanel implements RefreshableView {
    private final ClinicalController controller;
    private String activeFilter = "ALL";

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Lab Code", "Ordered At", "Patient", "Test Name", "Category", "Fee", "Result", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private List<LabTest> labTests = new ArrayList<>();

    public LabTestView(ClinicalController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill, wrap 1", "[grow]", "[][grow]"));
        setOpaque(false);

        add(buildToolbar(), "growx");

        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[grow][]"));
        UiFactory.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());

        JPanel foot = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        JButton btnUpdate = UiFactory.primaryButton("Enter / Update Result");
        JButton btnPdf = UiFactory.secondaryButton("Export PDF Lab Report");
        btnPdf.setIcon(SvgIcons.of(SvgIcons.Name.PDF, 15, ThemeManager.primary()));

        btnUpdate.addActionListener(e -> openResultDialog());
        btnPdf.addActionListener(e -> exportSelectedPdf());

        foot.add(new JLabel(), "growx");
        foot.add(btnPdf, "h 36!");
        foot.add(btnUpdate, "gapleft 8, h 36!");

        card.add(UiFactory.cleanScroll(table), "grow");
        card.add(foot, "growx");
        add(card, "grow");
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0 0 12 0, fillx", "[][][][][grow][]"));
        bar.setOpaque(false);

        JToggleButton pAll = UiFactory.filterPill("All Tests", true);
        JToggleButton pOrd = UiFactory.filterPill("Ordered", false);
        JToggleButton pSam = UiFactory.filterPill("Sample Collected", false);
        JToggleButton pCom = UiFactory.filterPill("Completed", false);
        ButtonGroup grp = new ButtonGroup();
        grp.add(pAll); grp.add(pOrd); grp.add(pSam); grp.add(pCom);

        pAll.addActionListener(e -> { activeFilter = "ALL"; refreshData(); });
        pOrd.addActionListener(e -> { activeFilter = "ORDERED"; refreshData(); });
        pSam.addActionListener(e -> { activeFilter = "SAMPLE_COLLECTED"; refreshData(); });
        pCom.addActionListener(e -> { activeFilter = "COMPLETED"; refreshData(); });

        JButton btnOrder = UiFactory.primaryButton("+ Order Lab Test");
        btnOrder.addActionListener(e -> openOrderDialog());

        bar.add(pAll, "h 34!");
        bar.add(pOrd, "h 34!");
        bar.add(pSam, "h 34!");
        bar.add(pCom, "h 34!");
        bar.add(new JLabel(), "growx");
        bar.add(btnOrder, "h 36!");
        return bar;
    }

    private void openOrderDialog() {
        AsyncTask.run(() -> new Object[]{controller.listPatients(), controller.listDoctors()}, res -> {
            @SuppressWarnings("unchecked") List<Patient> pts = (List<Patient>) res[0];
            @SuppressWarnings("unchecked") List<Doctor> docs = (List<Doctor>) res[1];

            JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Order Diagnostic Lab Test",
                    JDialog.ModalityType.APPLICATION_MODAL);
            dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

            JComboBox<Patient> cbPt = new JComboBox<>(pts.toArray(new Patient[0]));
            JComboBox<Doctor> cbDoc = new JComboBox<>(docs.toArray(new Doctor[0]));
            JTextField tfName = UiFactory.inputField("e.g., Complete Blood Count (CBC), Lipid Profile");
            JTextField tfCat = UiFactory.inputField("e.g., Hematology, Biochemistry, Microbiology");
            JTextField tfFee = UiFactory.inputField("1800.00");
            JTextField tfRange = UiFactory.inputField("e.g., WBC 4.0-11.0 | Hb 13.0-17.0");
            JTextField tfRem = UiFactory.inputField("Fasting / special instructions");
            JLabel errLbl = new JLabel(" ");
            errLbl.setForeground(ThemeManager.danger());

            JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 2", "[grow, fill]14[grow, fill]"));
            p.add(UiFactory.mutedLabel("Patient *")); p.add(UiFactory.mutedLabel("Ordering Doctor"));
            p.add(cbPt, "h 34!"); p.add(cbDoc, "h 34!");
            p.add(UiFactory.mutedLabel("Test Name *")); p.add(UiFactory.mutedLabel("Category *"));
            p.add(tfName, "h 34!"); p.add(tfCat, "h 34!");
            p.add(UiFactory.mutedLabel("Fee (LKR) *")); p.add(UiFactory.mutedLabel("Reference Range"));
            p.add(tfFee, "h 34!"); p.add(tfRange, "h 34!");
            p.add(UiFactory.mutedLabel("Remarks"), "span 2");
            p.add(tfRem, "span 2, h 34!");
            p.add(errLbl, "span 2, gaptop 6");

            JButton btnCancel = UiFactory.secondaryButton("Cancel");
            JButton btnSave = UiFactory.primaryButton("Place Lab Order");
            btnCancel.addActionListener(e -> dlg.dispose());
            btnSave.addActionListener(e -> {
                try {
                    Patient pt = (Patient) cbPt.getSelectedItem();
                    Doctor doc = (Doctor) cbDoc.getSelectedItem();
                    if (pt == null) return;
                    AsyncTask.run(() -> controller.orderLabTest(pt.getPatientId(),
                                    doc != null ? doc.getDoctorId() : null,
                                    tfName.getText(), tfCat.getText(),
                                    ValidationUtil.parseNonNegativeMoney(tfFee.getText(), "Fee"),
                                    tfRange.getText(), tfRem.getText()),
                            saved -> {
                                ToastNotification.show(this, "Ordered " + saved.getTestCode() + " — " + saved.getTestName(), ToastNotification.Type.SUCCESS);
                                dlg.dispose();
                                refreshData();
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
            dlg.setMinimumSize(new Dimension(560, 410));
            dlg.pack();
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void openResultDialog() {
        int r = table.getSelectedRow();
        if (r < 0) {
            ToastNotification.show(this, "Select a lab test row first.", ToastNotification.Type.WARNING);
            return;
        }
        LabTest lt = labTests.get(table.convertRowIndexToModel(r));
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Update Result — " + lt.getTestCode(), JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"ORDERED", "SAMPLE_COLLECTED", "COMPLETED"});
        cbStatus.setSelectedItem(lt.getStatus());
        JTextField tfResult = UiFactory.inputField("Measured findings / values");
        tfResult.setText(lt.getResultValue() != null ? lt.getResultValue() : "");
        JTextField tfRange = UiFactory.inputField("Normal reference range");
        tfRange.setText(lt.getNormalRange() != null ? lt.getNormalRange() : "");
        JTextField tfRem = UiFactory.inputField("Pathologist remarks");
        tfRem.setText(lt.getRemarks() != null ? lt.getRemarks() : "");
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 1", "[grow, fill]"));
        p.add(UiFactory.sectionTitle(lt.getTestName() + " — " + lt.getPatientName()));
        p.add(UiFactory.mutedLabel("Status *"), "gaptop 8"); p.add(cbStatus, "h 34!");
        p.add(UiFactory.mutedLabel("Result Findings *"), "gaptop 6"); p.add(tfResult, "h 34!");
        p.add(UiFactory.mutedLabel("Normal Reference Range"), "gaptop 6"); p.add(tfRange, "h 34!");
        p.add(UiFactory.mutedLabel("Remarks"), "gaptop 6"); p.add(tfRem, "h 34!");
        p.add(errLbl, "gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton("Save Lab Result");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> AsyncTask.runVoid(
                () -> controller.updateLabResult(lt.getLabTestId(), lt.getTestCode(),
                        (String) cbStatus.getSelectedItem(), tfResult.getText(), tfRange.getText(), tfRem.getText()),
                () -> {
                    ToastNotification.show(this, "Updated lab test " + lt.getTestCode(), ToastNotification.Type.SUCCESS);
                    dlg.dispose();
                    refreshData();
                }, err -> errLbl.setText(err.getMessage())));

        JPanel foot = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        foot.add(new JLabel(), "growx");
        foot.add(btnCancel);
        foot.add(btnSave, "gapleft 8");
        p.add(foot, "growx");

        dlg.setContentPane(p);
        dlg.setMinimumSize(new Dimension(500, 380));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void exportSelectedPdf() {
        int r = table.getSelectedRow();
        if (r < 0) {
            ToastNotification.show(this, "Select a lab test first.", ToastNotification.Type.WARNING);
            return;
        }
        LabTest lt = labTests.get(table.convertRowIndexToModel(r));
        AsyncTask.run(() -> controller.exportLabPdf(lt), path -> {
            ToastNotification.show(this, "Lab Report PDF saved: " + path.toAbsolutePath(), ToastNotification.Type.SUCCESS);
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(path.toFile()); } catch (Exception ignored) {}
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void refreshData() {
        String filter = activeFilter;
        AsyncTask.run(() -> controller.listLabTests(filter), list -> {
            labTests = list;
            model.setRowCount(0);
            for (LabTest lt : list) {
                model.addRow(new Object[]{
                        lt.getTestCode(), DateUtil.formatDateTime(lt.getOrderedAt()),
                        lt.getPatientName() + " (" + lt.getPatientCode() + ")",
                        lt.getTestName(), lt.getCategory(), ValidationUtil.formatCurrency(lt.getFee()),
                        lt.getResultValue() != null ? lt.getResultValue() : "Pending", lt.getStatus()
                });
            }
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }
}
