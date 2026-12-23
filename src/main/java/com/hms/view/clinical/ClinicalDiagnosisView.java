package com.hms.view.clinical;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.hms.config.ThemeManager;
import com.hms.controller.ClinicalController;
import com.hms.model.Diagnosis;
import com.hms.model.Doctor;
import com.hms.model.Medicine;
import com.hms.model.Patient;
import com.hms.model.PrescriptionItem;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
import com.hms.view.components.ClinicalAlertBanner;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.components.VitalMetricCard;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Clinical Diagnosis, Smart Vitals & e-Prescription Workspace (implements Mockup #2 Clinical Panel).
 * Features pinned Allergy Safety Banner + real-time color-coded BP/Temp/Pulse/BMI cards.
 */
public class ClinicalDiagnosisView extends JPanel implements RefreshableView {
    private final ClinicalController controller;

    private final ClinicalAlertBanner allergyBanner = new ClinicalAlertBanner();
    private final JComboBox<Patient> cmbPatient = new JComboBox<>();
    private final JComboBox<Doctor> cmbDoctor = new JComboBox<>();

    private final JTextField tfSys = UiFactory.inputField("120");
    private final JTextField tfDia = UiFactory.inputField("80");
    private final JTextField tfTemp = UiFactory.inputField("36.8");
    private final JTextField tfPulse = UiFactory.inputField("76");
    private final JTextField tfWeight = UiFactory.inputField("68");
    private final JTextField tfHeight = UiFactory.inputField("170");

    private final VitalMetricCard cardBp = new VitalMetricCard("Blood Pressure", "120/80 mmHg", "Normal");
    private final VitalMetricCard cardTemp = new VitalMetricCard("Temperature", "36.8 °C", "Normal");
    private final VitalMetricCard cardPulse = new VitalMetricCard("Pulse Rate", "76 bpm", "Normal");
    private final VitalMetricCard cardBmi = new VitalMetricCard("BMI", "23.5", "Auto-Calculated");

    private final JTextField tfSymptoms = UiFactory.inputField("e.g., Persistent Fever, Mild Headache, Fatigue");
    private final JTextArea taNotes = new JTextArea(3, 30);
    private final DatePicker followUpPicker;

    // Inline e-Prescription builder
    private final JComboBox<Medicine> cmbMed = new JComboBox<>();
    private final JTextField tfDosage = UiFactory.inputField("500mg");
    private final JTextField tfFreq = UiFactory.inputField("TID (3x/day)");
    private final JSpinner spQty = new JSpinner(new SpinnerNumberModel(10, 1, 200, 1));
    private final DefaultTableModel rxModel = new DefaultTableModel(new Object[]{"Medicine", "Dosage", "Freq", "Qty"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final List<PrescriptionItem> draftRxItems = new ArrayList<>();

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Date", "Patient", "Doctor", "BP", "Temp", "Symptoms", "Diagnosis"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public ClinicalDiagnosisView(ClinicalController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 18 24 18 24, fill, wrap 1", "[grow]", "[][grow 65][grow 35]"));
        setOpaque(false);

        DatePickerSettings dps = new DatePickerSettings();
        dps.setFormatForDatesCommonEra("yyyy-MM-dd");
        followUpPicker = new DatePicker(dps);
        followUpPicker.setDate(LocalDate.now().plusDays(7));

        add(allergyBanner, "growx, hidemode 3");

        JPanel workspace = new JPanel(new MigLayout("insets 0, fill", "[grow 58, fill]16[grow 42, fill]", "[grow]"));
        workspace.setOpaque(false);
        workspace.add(buildDiagnosisCard(), "grow");
        workspace.add(buildPrescriptionCard(), "grow");
        add(workspace, "grow, gaptop 8");

        add(buildHistoryCard(), "grow, gaptop 10");
        installVitalLiveListeners();
    }

    private RoundedCard buildDiagnosisCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 16 18 16 18, fillx, wrap 1", "[grow, fill]"));
        card.add(UiFactory.sectionTitle("Vitals & Clinical Diagnosis Entry"));

        JPanel selRow = new JPanel(new MigLayout("insets 6 0 6 0, fillx", "[grow, fill]12[grow, fill]"));
        selRow.setOpaque(false);
        cmbPatient.addActionListener(e -> allergyBanner.showForPatient((Patient) cmbPatient.getSelectedItem()));
        selRow.add(UiFactory.mutedLabel("Patient *"));
        selRow.add(UiFactory.mutedLabel("Consulting Doctor *"), "wrap");
        selRow.add(cmbPatient, "h 34!");
        selRow.add(cmbDoctor, "h 34!");
        card.add(selRow, "growx");

        // Live color-coded Vital Metric Cards
        JPanel vitalCards = new JPanel(new MigLayout("insets 4 0 6 0, fillx", "[grow, fill]8[grow, fill]8[grow, fill]8[grow, fill]"));
        vitalCards.setOpaque(false);
        vitalCards.add(cardBp);
        vitalCards.add(cardTemp);
        vitalCards.add(cardPulse);
        vitalCards.add(cardBmi);
        card.add(vitalCards, "growx");

        // Compact numeric vital inputs
        JPanel vInputs = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill]6[grow, fill]6[grow, fill]6[grow, fill]6[grow, fill]6[grow, fill]"));
        vInputs.setOpaque(false);
        vInputs.add(UiFactory.mutedLabel("BP Sys"));
        vInputs.add(UiFactory.mutedLabel("BP Dia"));
        vInputs.add(UiFactory.mutedLabel("Temp °C"));
        vInputs.add(UiFactory.mutedLabel("Pulse"));
        vInputs.add(UiFactory.mutedLabel("Wt (kg)"));
        vInputs.add(UiFactory.mutedLabel("Ht (cm)"), "wrap");
        tfSys.setText("120"); tfDia.setText("80"); tfTemp.setText("36.8");
        tfPulse.setText("76"); tfWeight.setText("68"); tfHeight.setText("170");
        vInputs.add(tfSys, "h 32!");
        vInputs.add(tfDia, "h 32!");
        vInputs.add(tfTemp, "h 32!");
        vInputs.add(tfPulse, "h 32!");
        vInputs.add(tfWeight, "h 32!");
        vInputs.add(tfHeight, "h 32!");
        card.add(vInputs, "growx");

        card.add(UiFactory.mutedLabel("Symptoms *"), "gaptop 6");
        card.add(tfSymptoms, "h 34!");

        taNotes.setLineWrap(true);
        taNotes.setWrapStyleWord(true);
        taNotes.setFont(ThemeManager.fontBody());
        card.add(UiFactory.mutedLabel("Clinical Diagnosis & Treatment Plan *"), "gaptop 6");
        card.add(new JScrollPane(taNotes), "h 68!");

        JPanel foot = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[][160!][grow][]"));
        foot.setOpaque(false);
        foot.add(UiFactory.mutedLabel("Follow-Up:"));
        foot.add(followUpPicker, "h 34!");
        foot.add(new JPanel() {{ setOpaque(false); }}, "growx");
        JButton btnSave = UiFactory.primaryButton("Save Diagnosis & Send Rx");
        btnSave.addActionListener(e -> handleSaveDiagnosis());
        foot.add(btnSave, "h 36!");
        card.add(foot, "growx");
        return card;
    }

    private RoundedCard buildPrescriptionCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow, fill]", "[][][][grow][]"));
        card.add(UiFactory.sectionTitle("e-Prescription (Auto-Routes to Pharmacy)"));
        card.add(UiFactory.mutedLabel("Select medicines from live inventory; stock checks run at dispense"));

        JPanel form = new JPanel(new MigLayout("insets 6 0 6 0, fillx", "[grow, fill]6[grow, fill]6[70!]"));
        form.setOpaque(false);
        form.add(UiFactory.mutedLabel("Medicine"), "span 3, wrap");
        form.add(cmbMed, "span 3, h 34!, wrap");
        form.add(UiFactory.mutedLabel("Dosage"));
        form.add(UiFactory.mutedLabel("Frequency"));
        form.add(UiFactory.mutedLabel("Qty"), "wrap");
        tfDosage.setText("500mg");
        tfFreq.setText("TID (3x/day)");
        form.add(tfDosage, "h 32!");
        form.add(tfFreq, "h 32!");
        form.add(spQty, "h 32!");
        card.add(form, "growx");

        JTable rxTable = new JTable(rxModel);
        UiFactory.styleTable(rxTable);
        rxTable.setRowHeight(32);
        card.add(UiFactory.cleanScroll(rxTable), "grow");

        JPanel btns = new JPanel(new MigLayout("insets 6 0 0 0, fillx", "[grow][]"));
        btns.setOpaque(false);
        JButton btnAddMed = UiFactory.primaryButton("+ Add Medicine");
        JButton btnClearRx = UiFactory.secondaryButton("Clear Rx");
        btnAddMed.addActionListener(e -> addDraftMedicine());
        btnClearRx.addActionListener(e -> {
            draftRxItems.clear();
            rxModel.setRowCount(0);
        });
        btns.add(btnAddMed, "growx, h 34!");
        btns.add(btnClearRx, "h 34!");
        card.add(btns, "growx");
        return card;
    }

    private RoundedCard buildHistoryCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 14 18 14 18, fill, wrap 1", "[grow]", "[][grow]"));
        card.add(UiFactory.sectionTitle("Recent Clinical Diagnoses"));
        JTable tbl = new JTable(historyModel);
        UiFactory.styleTable(tbl);
        card.add(UiFactory.cleanScroll(tbl), "grow, gaptop 6");
        return card;
    }

    private void addDraftMedicine() {
        Medicine med = (Medicine) cmbMed.getSelectedItem();
        if (med == null) return;
        Patient pt = (Patient) cmbPatient.getSelectedItem();
        if (pt != null && pt.hasAllergies()
                && med.getName().toLowerCase().contains("amoxicillin")
                && pt.getAllergies().toLowerCase().contains("penicillin")) {
            ToastNotification.show(this,
                    "SAFETY WARNING: Patient is allergic to Penicillin — cross-reactivity risk with " + med.getName() + "!",
                    ToastNotification.Type.ERROR);
        }
        int qty = (Integer) spQty.getValue();
        PrescriptionItem item = new PrescriptionItem();
        item.setMedicineId(med.getMedicineId());
        item.setMedicineName(med.getName());
        item.setDosage(tfDosage.getText().trim().isEmpty() ? "1 tab" : tfDosage.getText().trim());
        item.setFrequency(tfFreq.getText().trim().isEmpty() ? "BD" : tfFreq.getText().trim());
        item.setDurationDays(5);
        item.setQuantity(qty);
        item.setUnitPrice(med.getUnitPrice());
        draftRxItems.add(item);
        rxModel.addRow(new Object[]{med.getName(), item.getDosage(), item.getFrequency(), qty});
    }

    private void handleSaveDiagnosis() {
        Patient pt = (Patient) cmbPatient.getSelectedItem();
        Doctor doc = (Doctor) cmbDoctor.getSelectedItem();
        if (pt == null || doc == null) {
            ToastNotification.show(this, "Select Patient and Consulting Doctor.", ToastNotification.Type.WARNING);
            return;
        }
        try {
            Diagnosis dg = new Diagnosis();
            dg.setPatientId(pt.getPatientId());
            dg.setDoctorId(doc.getDoctorId());
            dg.setBpSystolic(parseIntNullable(tfSys.getText()));
            dg.setBpDiastolic(parseIntNullable(tfDia.getText()));
            dg.setTemperatureC(parseDecNullable(tfTemp.getText()));
            dg.setPulseBpm(parseIntNullable(tfPulse.getText()));
            dg.setWeightKg(parseDecNullable(tfWeight.getText()));
            dg.setHeightCm(parseDecNullable(tfHeight.getText()));
            dg.setSymptoms(tfSymptoms.getText().trim());
            dg.setDiagnosisNotes(taNotes.getText().trim());
            dg.setFollowUpDate(followUpPicker.getDate());

            List<PrescriptionItem> rxCopy = new ArrayList<>(draftRxItems);
            AsyncTask.run(() -> controller.saveDiagnosis(dg, rxCopy, "Issued via SmartHMS Clinical Care"),
                    saved -> {
                        String msg = rxCopy.isEmpty()
                                ? "Diagnosis saved for " + pt.getFullName()
                                : "Diagnosis & e-Prescription (" + rxCopy.size() + " meds) sent to Pharmacy!";
                        ToastNotification.show(this, msg, ToastNotification.Type.SUCCESS);
                        tfSymptoms.setText("");
                        taNotes.setText("");
                        draftRxItems.clear();
                        rxModel.setRowCount(0);
                        loadHistory();
                    },
                    err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
        } catch (Exception ex) {
            ToastNotification.show(this, "Check vital sign numbers: " + ex.getMessage(), ToastNotification.Type.ERROR);
        }
    }

    private void installVitalLiveListeners() {
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { recalculateVitalCards(); }
            @Override public void removeUpdate(DocumentEvent e) { recalculateVitalCards(); }
            @Override public void changedUpdate(DocumentEvent e) { recalculateVitalCards(); }
        };
        tfSys.getDocument().addDocumentListener(dl);
        tfDia.getDocument().addDocumentListener(dl);
        tfTemp.getDocument().addDocumentListener(dl);
        tfPulse.getDocument().addDocumentListener(dl);
        tfWeight.getDocument().addDocumentListener(dl);
        tfHeight.getDocument().addDocumentListener(dl);
        recalculateVitalCards();
    }

    private void recalculateVitalCards() {
        Diagnosis tmp = new Diagnosis();
        tmp.setBpSystolic(parseIntNullable(tfSys.getText()));
        tmp.setBpDiastolic(parseIntNullable(tfDia.getText()));
        tmp.setTemperatureC(parseDecNullable(tfTemp.getText()));
        tmp.setPulseBpm(parseIntNullable(tfPulse.getText()));
        tmp.setWeightKg(parseDecNullable(tfWeight.getText()));
        tmp.setHeightCm(parseDecNullable(tfHeight.getText()));

        String bpText = tmp.getFormattedBp();
        if (tmp.isBpCritical()) cardBp.setMetric(bpText, "Critical", "CRITICAL");
        else if (tmp.isBpElevated()) cardBp.setMetric(bpText, "Elevated", "ELEVATED");
        else cardBp.setMetric(bpText, "Normal", "NORMAL");

        String tText = tmp.getTemperatureC() != null ? tmp.getTemperatureC() + " °C" : "-";
        if (tmp.isFever()) cardTemp.setMetric(tText, "Fever Alert", "ELEVATED");
        else cardTemp.setMetric(tText, "Normal", "NORMAL");

        String pText = tmp.getPulseBpm() != null ? tmp.getPulseBpm() + " bpm" : "-";
        if (tmp.isPulseAbnormal()) cardPulse.setMetric(pText, "Abnormal", "ELEVATED");
        else cardPulse.setMetric(pText, "Normal", "NORMAL");

        BigDecimal bmi = tmp.calculateBmi();
        if (bmi == null) {
            cardBmi.setMetric("-", "Enter Wt & Ht", "INFO");
        } else if (bmi.compareTo(new BigDecimal("30.0")) >= 0 || bmi.compareTo(new BigDecimal("18.5")) < 0) {
            cardBmi.setMetric(bmi.toPlainString(), "Outside Range", "ELEVATED");
        } else {
            cardBmi.setMetric(bmi.toPlainString(), "Auto-Calculated", "INFO");
        }
    }

    private Integer parseIntNullable(String s) {
        try { return s == null || s.trim().isEmpty() ? null : Integer.parseInt(s.trim()); }
        catch (NumberFormatException ex) { return null; }
    }

    private BigDecimal parseDecNullable(String s) {
        try { return s == null || s.trim().isEmpty() ? null : new BigDecimal(s.trim()); }
        catch (NumberFormatException ex) { return null; }
    }

    private void loadHistory() {
        AsyncTask.run(controller::listRecentDiagnoses, list -> {
            historyModel.setRowCount(0);
            for (Diagnosis d : list) {
                historyModel.addRow(new Object[]{
                        DateUtil.formatDateTime(d.getDiagnosedAt()),
                        d.getPatientName() + " (" + d.getPatientCode() + ")",
                        d.getDoctorName(), d.getFormattedBp(),
                        d.getTemperatureC() != null ? d.getTemperatureC() + "°C" : "-",
                        d.getSymptoms(), d.getDiagnosisNotes()
                });
            }
        }, err -> {});
    }

    @Override
    public void refreshData() {
        AsyncTask.run(() -> new Object[]{controller.listPatients(), controller.listDoctors(), controller.listMedicines()}, res -> {
            @SuppressWarnings("unchecked") List<Patient> pts = (List<Patient>) res[0];
            @SuppressWarnings("unchecked") List<Doctor> docs = (List<Doctor>) res[1];
            @SuppressWarnings("unchecked") List<Medicine> meds = (List<Medicine>) res[2];
            cmbPatient.removeAllItems();
            for (Patient p : pts) cmbPatient.addItem(p);
            cmbDoctor.removeAllItems();
            for (Doctor d : docs) cmbDoctor.addItem(d);
            cmbMed.removeAllItems();
            for (Medicine m : meds) cmbMed.addItem(m);
            if (!pts.isEmpty()) allergyBanner.showForPatient(pts.get(0));
            loadHistory();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void onThemeChanged() {
        recalculateVitalCards();
        if (cmbPatient.getSelectedItem() instanceof Patient) {
            allergyBanner.showForPatient((Patient) cmbPatient.getSelectedItem());
        }
    }
}
