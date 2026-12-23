package com.hms.view.pharmacy;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.hms.config.ThemeManager;
import com.hms.controller.PharmacyController;
import com.hms.model.Medicine;
import com.hms.model.Prescription;
import com.hms.model.PrescriptionItem;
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
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Pharmacy Smart Inventory & Transactional e-Prescription Dispensing Workspace.
 */
public class PharmacyView extends JPanel implements RefreshableView {
    private final PharmacyController controller;

    private final JTextField txtSearch = UiFactory.searchField("Search medicine by name, batch, category...");
    private final DefaultTableModel medModel = new DefaultTableModel(
            new Object[]{"Code", "Medicine Name", "Category", "Batch", "Unit Price", "Stock", "Reorder", "Expiry", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable medTable = new JTable(medModel);
    private List<Medicine> medicines = new ArrayList<>();

    private final DefaultTableModel rxModel = new DefaultTableModel(
            new Object[]{"Rx ID", "Prescribed At", "Patient", "Doctor", "Allergies", "Items", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable rxTable = new JTable(rxModel);
    private final JTextArea txtRxDetails = new JTextArea();
    private List<Prescription> prescriptions = new ArrayList<>();

    public PharmacyView(PharmacyController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[grow]", "[grow]"));
        setOpaque(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.fontBodyBold());
        tabs.addTab("Medicine Inventory & Alerts", buildInventoryTab());
        tabs.addTab("e-Prescription Dispensing Queue", buildRxTab());
        add(tabs, "grow");
    }

    private JPanel buildInventoryTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][]"));
        top.setOpaque(false);

        boolean canEdit = SessionContext.hasAnyRole(Role.ADMIN, Role.PHARMACIST);
        JButton btnAdd = UiFactory.primaryButton("+ Add Medicine");
        JButton btnEdit = UiFactory.secondaryButton("Edit / Restock");
        btnAdd.setVisible(canEdit);
        btnEdit.setVisible(canEdit);
        btnAdd.addActionListener(e -> openMedicineDialog(null));
        btnEdit.addActionListener(e -> {
            int r = medTable.getSelectedRow();
            if (r < 0) ToastNotification.show(this, "Select a medicine row first.", ToastNotification.Type.WARNING);
            else openMedicineDialog(medicines.get(medTable.convertRowIndexToModel(r)));
        });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadMedicines(); }
            @Override public void removeUpdate(DocumentEvent e) { loadMedicines(); }
            @Override public void changedUpdate(DocumentEvent e) { loadMedicines(); }
        });

        UiFactory.styleTable(medTable);
        medTable.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        top.add(txtSearch, "growx, h 36!");
        top.add(btnAdd, "h 36!");
        top.add(btnEdit, "h 36!");

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(medTable), "grow");
        return card;
    }

    private JPanel buildRxTab() {
        JPanel split = new JPanel(new MigLayout("insets 0, fill", "[grow 64, fill]16[360!, fill]", "[grow]"));
        split.setOpaque(false);

        RoundedCard left = new RoundedCard(new MigLayout("insets 16, fill, wrap 1", "[grow]", "[][grow]"));
        JPanel head = new JPanel(new MigLayout("insets 0 0 8 0, fillx", "[grow][]"));
        head.setOpaque(false);
        head.add(UiFactory.sectionTitle("Prescriptions Queue"), "growx");
        JButton btnRefresh = UiFactory.secondaryButton("Refresh");
        btnRefresh.addActionListener(e -> loadPrescriptions());
        head.add(btnRefresh, "h 32!");

        UiFactory.styleTable(rxTable);
        rxTable.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());
        rxTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showSelectedRx();
        });

        left.add(head, "growx");
        left.add(UiFactory.cleanScroll(rxTable), "grow");

        RoundedCard right = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow][]"));
        right.add(UiFactory.sectionTitle("Prescription Details & Safety Check"));
        txtRxDetails.setEditable(false);
        txtRxDetails.setLineWrap(true);
        txtRxDetails.setWrapStyleWord(true);
        txtRxDetails.setFont(ThemeManager.fontBody());
        txtRxDetails.setText("Select a prescription to review medicines & dispense.");

        JButton btnDispense = UiFactory.primaryButton("Dispense & Deduct Stock");
        btnDispense.setVisible(SessionContext.hasAnyRole(Role.ADMIN, Role.PHARMACIST));
        btnDispense.addActionListener(e -> handleDispense());

        right.add(UiFactory.cleanScroll(txtRxDetails), "grow, gaptop 8");
        right.add(btnDispense, "growx, h 38!, gaptop 8");

        split.add(left, "grow");
        split.add(right, "grow");
        return split;
    }

    private void showSelectedRx() {
        int r = rxTable.getSelectedRow();
        if (r < 0) return;
        Prescription rx = prescriptions.get(rxTable.convertRowIndexToModel(r));
        StringBuilder sb = new StringBuilder();
        sb.append("Prescription: RX-").append(rx.getPrescriptionId()).append(" [").append(rx.getStatus()).append("]\n");
        sb.append("Patient: ").append(rx.getPatientName()).append(" (").append(rx.getPatientCode()).append(")\n");
        sb.append("Doctor: ").append(rx.getDoctorName()).append("\n");
        sb.append("ALLERGIES: ").append(rx.getPatientAllergies() != null ? rx.getPatientAllergies() : "None").append("\n\n");
        sb.append("Prescribed Medicines:\n");
        for (PrescriptionItem it : rx.getItems()) {
            sb.append("• ").append(it.getMedicineName())
                    .append(" — ").append(it.getDosage()).append(" (").append(it.getFrequency()).append(")")
                    .append("\n   Qty: ").append(it.getQuantity())
                    .append(" × ").append(ValidationUtil.formatCurrency(it.getUnitPrice()))
                    .append(" = ").append(ValidationUtil.formatCurrency(it.getLineTotal())).append("\n");
        }
        txtRxDetails.setText(sb.toString());
        txtRxDetails.setCaretPosition(0);
    }

    private void handleDispense() {
        int r = rxTable.getSelectedRow();
        if (r < 0) {
            ToastNotification.show(this, "Select a pending prescription first.", ToastNotification.Type.WARNING);
            return;
        }
        Prescription rx = prescriptions.get(rxTable.convertRowIndexToModel(r));
        AsyncTask.run(() -> controller.dispense(rx.getPrescriptionId()),
                done -> {
                    ToastNotification.show(this, "Dispensed RX-" + done.getPrescriptionId() + " & updated stock!", ToastNotification.Type.SUCCESS);
                    refreshData();
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void openMedicineDialog(Medicine existing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add New Medicine" : "Edit / Restock — " + existing.getMedicineCode(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextField tfName = UiFactory.inputField("e.g., Amoxicillin 500mg");
        JTextField tfCat = UiFactory.inputField("e.g., Antibiotic, Analgesic");
        JTextField tfBatch = UiFactory.inputField("Batch code");
        JTextField tfPrice = UiFactory.inputField("45.00");
        JSpinner spStock = new JSpinner(new SpinnerNumberModel(50, 0, 100000, 5));
        JSpinner spReorder = new JSpinner(new SpinnerNumberModel(20, 0, 10000, 5));
        DatePickerSettings dps = new DatePickerSettings();
        dps.setFormatForDatesCommonEra("yyyy-MM-dd");
        DatePicker dpExp = new DatePicker(dps);
        dpExp.setDate(LocalDate.now().plusMonths(12));
        JLabel errLbl = new JLabel(" ");
        errLbl.setForeground(ThemeManager.danger());

        if (existing != null) {
            tfName.setText(existing.getName());
            tfCat.setText(existing.getCategory());
            tfBatch.setText(existing.getBatchNo());
            tfPrice.setText(existing.getUnitPrice().toPlainString());
            spStock.setValue(existing.getStockQty());
            spReorder.setValue(existing.getReorderLevel());
            dpExp.setDate(existing.getExpiryDate());
        }

        JPanel p = new JPanel(new MigLayout("insets 20 24 18 24, fillx, wrap 2", "[grow, fill]14[grow, fill]"));
        p.add(UiFactory.mutedLabel("Medicine Name *")); p.add(UiFactory.mutedLabel("Category *"));
        p.add(tfName, "h 34!"); p.add(tfCat, "h 34!");
        p.add(UiFactory.mutedLabel("Batch No *")); p.add(UiFactory.mutedLabel("Unit Price (LKR) *"));
        p.add(tfBatch, "h 34!"); p.add(tfPrice, "h 34!");
        p.add(UiFactory.mutedLabel("Stock Quantity *")); p.add(UiFactory.mutedLabel("Reorder Alert Level *"));
        p.add(spStock, "h 34!"); p.add(spReorder, "h 34!");
        p.add(UiFactory.mutedLabel("Expiry Date *"), "span 2");
        p.add(dpExp, "span 2, h 34!");
        p.add(errLbl, "span 2, gaptop 6");

        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton("Save Medicine");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            try {
                Medicine m = existing != null ? existing : new Medicine();
                m.setName(tfName.getText().trim());
                m.setCategory(tfCat.getText().trim());
                m.setBatchNo(tfBatch.getText().trim());
                m.setUnitPrice(ValidationUtil.parseNonNegativeMoney(tfPrice.getText(), "Unit Price"));
                m.setStockQty((Integer) spStock.getValue());
                m.setReorderLevel((Integer) spReorder.getValue());
                m.setExpiryDate(dpExp.getDate());
                AsyncTask.run(() -> controller.saveMedicine(m), saved -> {
                    ToastNotification.show(this, "Saved " + saved.getName(), ToastNotification.Type.SUCCESS);
                    dlg.dispose();
                    loadMedicines();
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
        dlg.setMinimumSize(new Dimension(540, 400));
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void loadMedicines() {
        String q = txtSearch.getText().trim();
        AsyncTask.run(() -> controller.listMedicines(q), list -> {
            medicines = list;
            medModel.setRowCount(0);
            for (Medicine m : list) {
                medModel.addRow(new Object[]{
                        m.getMedicineCode(), m.getName(), m.getCategory(), m.getBatchNo(),
                        ValidationUtil.formatCurrency(m.getUnitPrice()), m.getStockQty(), m.getReorderLevel(),
                        DateUtil.formatDate(m.getExpiryDate()), m.getStockStatusLabel()
                });
            }
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void loadPrescriptions() {
        AsyncTask.run(() -> controller.listPrescriptions("ALL"), list -> {
            prescriptions = list;
            rxModel.setRowCount(0);
            for (Prescription rx : list) {
                rxModel.addRow(new Object[]{
                        "RX-" + rx.getPrescriptionId(), DateUtil.formatDateTime(rx.getPrescribedAt()),
                        rx.getPatientName() + " (" + rx.getPatientCode() + ")",
                        rx.getDoctorName(),
                        rx.getPatientAllergies() != null ? rx.getPatientAllergies() : "None",
                        rx.getItems().size() + " med(s)", rx.getStatus()
                });
            }
            if (!list.isEmpty()) rxTable.setRowSelectionInterval(0, 0);
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void refreshData() {
        loadMedicines();
        loadPrescriptions();
    }
}
