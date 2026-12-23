package com.hms.view.ward;

import com.hms.config.ThemeManager;
import com.hms.controller.WardController;
import com.hms.model.Admission;
import com.hms.model.Bed;
import com.hms.model.BedStatus;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.model.Ward;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
import com.hms.util.ValidationUtil;
import com.hms.view.components.BedTileCard;
import com.hms.view.components.PillBadge;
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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Interactive Visual Ward & Bed Occupancy Map (implements Mockup #2 Bed Grid).
 * Clicking Available bed opens Admit modal; clicking Occupied bed opens Discharge modal.
 */
public class WardBedBoardView extends JPanel implements RefreshableView {
    private final WardController controller;
    private final JPanel bedGridContainer = new JPanel(new MigLayout("insets 6, fillx, wrap 1", "[grow]"));
    private final DefaultTableModel admModel = new DefaultTableModel(
            new Object[]{"Adm Code", "Patient", "Ward & Bed", "Attending Doctor", "Admitted", "Stay Days", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable admTable = new JTable(admModel);

    public WardBedBoardView(WardController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill, wrap 1", "[grow]", "[][grow 65][grow 35]"));
        setOpaque(false);

        add(buildHeaderBar(), "growx");

        RoundedCard mapCard = new RoundedCard(new MigLayout("insets 16, fill", "[grow]", "[grow]"));
        bedGridContainer.setOpaque(false);
        mapCard.add(UiFactory.cleanScroll(bedGridContainer), "grow");
        add(mapCard, "grow");

        RoundedCard tableCard = new RoundedCard(new MigLayout("insets 16, fill, wrap 1", "[grow]", "[][grow]"));
        tableCard.add(UiFactory.sectionTitle("Currently Admitted Inpatients"));
        UiFactory.styleTable(admTable);
        admTable.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());
        tableCard.add(UiFactory.cleanScroll(admTable), "grow, gaptop 6");
        add(tableCard, "grow, gaptop 10");
    }

    private JPanel buildHeaderBar() {
        JPanel bar = new JPanel(new MigLayout("insets 0 0 8 0, fillx", "[grow][][][][]"));
        bar.setOpaque(false);
        bar.add(UiFactory.mutedLabel("Click any green bed to Admit, red bed to Discharge, or amber bed to toggle Maintenance"), "growx");
        bar.add(new PillBadge("● Available", ThemeManager.successBg(), ThemeManager.success()));
        bar.add(new PillBadge("● Occupied", ThemeManager.dangerBg(), ThemeManager.danger()));
        bar.add(new PillBadge("● Maintenance", ThemeManager.warningBg(), ThemeManager.warning()));
        JButton btnRefresh = UiFactory.secondaryButton("Refresh Map");
        btnRefresh.addActionListener(e -> refreshData());
        bar.add(btnRefresh, "gapleft 8");
        return bar;
    }

    private void onBedClicked(Bed bed) {
        if (bed.getStatus() == BedStatus.AVAILABLE) {
            openAdmitOrMaintenanceDialog(bed);
        } else if (bed.getStatus() == BedStatus.OCCUPIED) {
            openDischargeDialog(bed);
        } else {
            int c = JOptionPane.showConfirmDialog(this,
                    "Mark bed " + bed.getBedNumber() + " as AVAILABLE again?",
                    "Bed Maintenance", JOptionPane.YES_NO_OPTION);
            if (c == JOptionPane.YES_OPTION) {
                AsyncTask.runVoid(() -> controller.setMaintenance(bed.getBedId(), false), () -> {
                    ToastNotification.show(this, "Bed " + bed.getBedNumber() + " is now Available", ToastNotification.Type.SUCCESS);
                    refreshData();
                }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
            }
        }
    }

    private void openAdmitOrMaintenanceDialog(Bed bed) {
        AsyncTask.run(() -> new Object[]{controller.listPatients(), controller.listDoctors()}, res -> {
            @SuppressWarnings("unchecked")
            List<Patient> pts = (List<Patient>) res[0];
            @SuppressWarnings("unchecked")
            List<Doctor> docs = (List<Doctor>) res[1];

            JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                    "Admit Patient to " + bed.getWardName() + " — " + bed.getBedNumber(),
                    JDialog.ModalityType.APPLICATION_MODAL);
            dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

            JComboBox<Patient> cbPt = new JComboBox<>(pts.toArray(new Patient[0]));
            JComboBox<Doctor> cbDoc = new JComboBox<>(docs.toArray(new Doctor[0]));
            JTextField tfReason = UiFactory.inputField("Admission diagnosis / clinical reason");
            JLabel errLbl = new JLabel(" ");
            errLbl.setForeground(ThemeManager.danger());

            JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 1", "[grow, fill]"));
            p.add(UiFactory.sectionTitle("Bed " + bed.getBedNumber() + " (" + ValidationUtil.formatCurrency(bed.getDailyRate()) + "/day)"));
            p.add(UiFactory.mutedLabel("Select Patient *"), "gaptop 10");
            p.add(cbPt, "h 36!");
            p.add(UiFactory.mutedLabel("Attending Doctor *"), "gaptop 8");
            p.add(cbDoc, "h 36!");
            p.add(UiFactory.mutedLabel("Admission Reason *"), "gaptop 8");
            p.add(tfReason, "h 36!");
            p.add(errLbl, "gaptop 6");

            JButton btnMaint = UiFactory.secondaryButton("Mark Maintenance");
            JButton btnCancel = UiFactory.secondaryButton("Cancel");
            JButton btnAdmit = UiFactory.primaryButton("Admit Patient");

            btnMaint.addActionListener(e -> AsyncTask.runVoid(() -> controller.setMaintenance(bed.getBedId(), true), () -> {
                ToastNotification.show(this, "Bed " + bed.getBedNumber() + " set to Maintenance", ToastNotification.Type.WARNING);
                dlg.dispose();
                refreshData();
            }, err -> errLbl.setText(err.getMessage())));

            btnCancel.addActionListener(e -> dlg.dispose());
            btnAdmit.addActionListener(e -> {
                Patient pt = (Patient) cbPt.getSelectedItem();
                Doctor doc = (Doctor) cbDoc.getSelectedItem();
                if (pt == null || doc == null) return;
                AsyncTask.run(() -> controller.admit(pt.getPatientId(), bed.getBedId(), doc.getDoctorId(), tfReason.getText()),
                        adm -> {
                            ToastNotification.show(this, "Admitted " + pt.getFullName() + " to " + bed.getBedNumber(), ToastNotification.Type.SUCCESS);
                            dlg.dispose();
                            refreshData();
                        }, err -> errLbl.setText(err.getMessage()));
            });

            JPanel foot = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[][grow][][]"));
            foot.setOpaque(false);
            foot.add(btnMaint);
            foot.add(new JLabel(), "growx");
            foot.add(btnCancel);
            foot.add(btnAdmit, "gapleft 8");
            p.add(foot, "growx");

            dlg.setContentPane(p);
            dlg.setMinimumSize(new Dimension(520, 340));
            dlg.pack();
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void openDischargeDialog(Bed bed) {
        if (bed.getActiveAdmissionId() == null) return;
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Discharge Patient — Bed " + bed.getBedNumber(), JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextArea txtSummary = new JTextArea(4, 34);
        txtSummary.setLineWrap(true);
        txtSummary.setWrapStyleWord(true);
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 1", "[grow, fill]"));
        p.add(UiFactory.sectionTitle(bed.getOccupiedByPatientName() + " (" + bed.getOccupiedByPatientCode() + ")"));
        p.add(UiFactory.mutedLabel("Ward: " + bed.getWardName() + " • Bed: " + bed.getBedNumber()
                + " — Stay charges auto-sync to Smart Billing!"), "gapbottom 10");
        p.add(UiFactory.mutedLabel("Discharge Summary & Instructions *"));
        p.add(new JScrollPane(txtSummary), "h 100!");
        p.add(errLbl, "gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnDischarge = UiFactory.dangerButton("Confirm Discharge & Free Bed");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnDischarge.addActionListener(e -> AsyncTask.run(
                () -> controller.discharge(bed.getActiveAdmissionId(), txtSummary.getText()),
                adm -> {
                    ToastNotification.show(this, "Discharged " + adm.getPatientName() + " (" + adm.calculateStayDays() + " day/s). Bed freed!", ToastNotification.Type.SUCCESS);
                    dlg.dispose();
                    refreshData();
                }, err -> errLbl.setText(err.getMessage())));

        JPanel foot = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        foot.add(new JLabel(), "growx");
        foot.add(btnCancel);
        foot.add(btnDischarge, "gapleft 8");
        p.add(foot, "growx");

        dlg.setContentPane(p);
        dlg.setMinimumSize(new Dimension(500, 300));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    @Override
    public void refreshData() {
        AsyncTask.run(() -> new Object[]{controller.listWards(), controller.listBeds(null), controller.listActiveAdmissions()},
                res -> {
                    @SuppressWarnings("unchecked")
                    List<Ward> wards = (List<Ward>) res[0];
                    @SuppressWarnings("unchecked")
                    List<Bed> beds = (List<Bed>) res[1];
                    @SuppressWarnings("unchecked")
                    List<Admission> admissions = (List<Admission>) res[2];

                    bedGridContainer.removeAll();
                    for (Ward w : wards) {
                        List<Bed> wardBeds = beds.stream().filter(b -> b.getWardId().equals(w.getWardId())).collect(Collectors.toList());
                        long occ = wardBeds.stream().filter(b -> b.getStatus() == BedStatus.OCCUPIED).count();
                        JLabel wardHead = UiFactory.sectionTitle(w.getWardName() + " (" + occ + "/" + wardBeds.size()
                                + " Occupied  •  " + ValidationUtil.formatCurrency(w.getDailyRate()) + "/day)");
                        bedGridContainer.add(wardHead, "gaptop 8");

                        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
                        row.setOpaque(false);
                        for (Bed b : wardBeds) {
                            row.add(new BedTileCard(b, this::onBedClicked));
                        }
                        bedGridContainer.add(row, "growx");
                    }
                    bedGridContainer.revalidate();
                    bedGridContainer.repaint();

                    admModel.setRowCount(0);
                    for (Admission a : admissions) {
                        admModel.addRow(new Object[]{
                                a.getAdmissionCode(), a.getPatientName() + " (" + a.getPatientCode() + ")",
                                a.getWardName() + " • " + a.getBedNumber(), a.getDoctorName(),
                                DateUtil.formatDateTime(a.getAdmittedAt()), a.calculateStayDays() + " day(s)", a.getStatus()
                        });
                    }
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void onThemeChanged() {
        refreshData();
    }
}
