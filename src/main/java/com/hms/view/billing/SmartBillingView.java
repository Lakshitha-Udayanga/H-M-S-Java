package com.hms.view.billing;

import com.hms.config.ThemeManager;
import com.hms.controller.BillingController;
import com.hms.model.Invoice;
import com.hms.model.InvoiceItem;
import com.hms.model.Patient;
import com.hms.model.Payment;
import com.hms.model.PaymentMethod;
import com.hms.util.AsyncTask;
import com.hms.util.DateUtil;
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
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Desktop;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Smart Auto-Itemized Billing, Multi-Method Payment & Branded OpenPDF Invoicing Workspace.
 * Replaces legacy BillAndPaymentSystem.java (zero NumberFormatException crashes, real BigDecimal math).
 */
public class SmartBillingView extends JPanel implements RefreshableView {
    private final BillingController controller;

    // Tab 1: Auto-Itemized Generator
    private final JComboBox<Patient> cmbPatient = new JComboBox<>();
    private final DefaultTableModel draftModel = new DefaultTableModel(
            new Object[]{"Category", "Item Description", "Qty", "Unit Price", "Line Total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable draftTable = new JTable(draftModel);
    private Invoice currentDraft;
    private Invoice lastFinalizedInvoice;

    private final JTextField tfCustomDesc = UiFactory.inputField("Extra service / procedure description");
    private final JTextField tfCustomAmount = UiFactory.inputField("Amount (LKR)");
    private final JTextField tfDiscount = UiFactory.inputField("0.00");
    private final JTextField tfPayNow = UiFactory.inputField("0.00");
    private final JTextField tfRefNo = UiFactory.inputField("Card / Insurance / Bank ref (optional)");

    private final JLabel lblSubtotal = new JLabel("LKR 0.00");
    private final JLabel lblTax = new JLabel("LKR 0.00");
    private final JLabel lblGrandTotal = new JLabel("LKR 0.00");
    private final JLabel lblChangeOrDue = new JLabel("Balance Due: LKR 0.00");
    private PaymentMethod selectedMethod = PaymentMethod.CASH;
    private final JButton btnExportLastPdf = UiFactory.secondaryButton("Export PDF Invoice");

    // Tab 2: Invoices & Settlements
    private final JTextField txtInvSearch = UiFactory.searchField("Search by invoice #, patient name, NIC, phone...");
    private final DefaultTableModel invModel = new DefaultTableModel(
            new Object[]{"Invoice No", "Date", "Patient", "Total", "Paid", "Balance Due", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable invTable = new JTable(invModel);
    private List<Invoice> invoices = new ArrayList<>();

    // Tab 3: Payment Ledger
    private final DefaultTableModel payModel = new DefaultTableModel(
            new Object[]{"Paid At", "Invoice No", "Patient", "Amount", "Method", "Reference", "Cashier"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable payTable = new JTable(payModel);

    public SmartBillingView(BillingController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[grow]", "[grow]"));
        setOpaque(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.fontBodyBold());
        tabs.addTab("Smart Auto-Itemized Billing", buildGeneratorTab());
        tabs.addTab("Invoices & Settlements", buildInvoicesTab());
        tabs.addTab("Payment History Ledger", buildPaymentsTab());
        add(tabs, "grow");
    }

    private JPanel buildGeneratorTab() {
        JPanel split = new JPanel(new MigLayout("insets 0, fill", "[grow 60, fill]16[390!, fill]", "[grow]"));
        split.setOpaque(false);

        // Left: Patient selector + Auto-Synced Items table + Custom item adder
        RoundedCard left = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][][grow][]"));
        JPanel header = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        header.setOpaque(false);
        header.add(UiFactory.sectionTitle("Smart Auto-Synced Charges"), "growx");
        header.add(new PillBadge("● Auto-Synced", ThemeManager.successBg(), ThemeManager.success()));

        JPanel selRow = new JPanel(new MigLayout("insets 8 0 8 0, fillx", "[grow][]"));
        selRow.setOpaque(false);
        JButton btnSync = UiFactory.primaryButton("Auto-Sync Unbilled Charges");
        btnSync.addActionListener(e -> syncPatientCharges());
        cmbPatient.addActionListener(e -> {
            if (cmbPatient.getSelectedItem() != null) syncPatientCharges();
        });
        selRow.add(cmbPatient, "growx, h 36!");
        selRow.add(btnSync, "h 36!, gapleft 8");

        UiFactory.styleTable(draftTable);
        draftTable.getColumnModel().getColumn(0).setCellRenderer(new StatusBadgeRenderer());

        JPanel addCustom = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "[grow][120!][][]"));
        addCustom.setOpaque(false);
        JButton btnAddCustom = UiFactory.secondaryButton("+ Add Line");
        JButton btnRemoveLine = UiFactory.dangerButton("Remove");
        btnAddCustom.addActionListener(e -> addCustomLine());
        btnRemoveLine.addActionListener(e -> removeSelectedLine());
        addCustom.add(tfCustomDesc, "growx, h 34!");
        addCustom.add(tfCustomAmount, "growx, h 34!");
        addCustom.add(btnAddCustom, "h 34!");
        addCustom.add(btnRemoveLine, "h 34!");

        left.add(header, "growx");
        left.add(selRow, "growx");
        left.add(UiFactory.cleanScroll(draftTable), "grow");
        left.add(addCustom, "growx");

        // Right: Live Totals, Payment Method Pills, Save & Pay, PDF Export
        RoundedCard right = new RoundedCard(new MigLayout("insets 20, fillx, wrap 1", "[grow, fill]"));
        right.add(UiFactory.sectionTitle("Invoice Settlement Summary"));
        right.add(UiFactory.mutedLabel("Supports Cash, Card, Insurance & Partial Payments"), "gapbottom 12");

        lblSubtotal.setFont(ThemeManager.fontMono());
        lblTax.setFont(ThemeManager.fontMono());
        lblGrandTotal.setFont(ThemeManager.fontTitle());
        lblGrandTotal.setForeground(ThemeManager.primary());
        lblChangeOrDue.setFont(ThemeManager.fontBodyBold());

        tfDiscount.setText("0.00");
        tfPayNow.setText("0.00");
        DocumentListener recalcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateLiveSummary(); }
            @Override public void removeUpdate(DocumentEvent e) { updateLiveSummary(); }
            @Override public void changedUpdate(DocumentEvent e) { updateLiveSummary(); }
        };
        tfDiscount.getDocument().addDocumentListener(recalcListener);
        tfPayNow.getDocument().addDocumentListener(recalcListener);

        JPanel summary = new JPanel(new MigLayout("insets 10 12 10 12, fillx", "[grow][]"));
        summary.setOpaque(false);
        summary.add(UiFactory.mutedLabel("Subtotal")); summary.add(lblSubtotal, "right, wrap");
        summary.add(UiFactory.mutedLabel("Tax")); summary.add(lblTax, "right, wrap");
        summary.add(UiFactory.sectionTitle("Grand Total"), "gaptop 6"); summary.add(lblGrandTotal, "right, gaptop 6, wrap");

        right.add(summary, "growx");
        right.add(UiFactory.mutedLabel("Discount (LKR)"), "gaptop 6");
        right.add(tfDiscount, "h 34!");

        right.add(UiFactory.mutedLabel("Payment Method"), "gaptop 10");
        JPanel methods = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill]6[grow, fill]"));
        methods.setOpaque(false);
        ButtonGroup bg = new ButtonGroup();
        for (PaymentMethod pm : PaymentMethod.values()) {
            JToggleButton pill = UiFactory.filterPill(pm.getLabel(), pm == PaymentMethod.CASH);
            pill.addActionListener(e -> selectedMethod = pm);
            bg.add(pill);
            methods.add(pill, "h 32!" + (pm == PaymentMethod.CARD ? ", wrap" : ""));
        }
        right.add(methods, "growx");

        right.add(UiFactory.mutedLabel("Pay Now Amount (LKR)"), "gaptop 8");
        right.add(tfPayNow, "h 36!");
        right.add(lblChangeOrDue, "gaptop 4");
        right.add(UiFactory.mutedLabel("Reference No (Card / Policy / Transfer)"), "gaptop 6");
        right.add(tfRefNo, "h 34!");

        JButton btnFinalize = UiFactory.primaryButton("Save & Pay Invoice");
        btnFinalize.addActionListener(e -> handleFinalize());
        btnExportLastPdf.setIcon(SvgIcons.of(SvgIcons.Name.PDF, 15, ThemeManager.primary()));
        btnExportLastPdf.setEnabled(false);
        btnExportLastPdf.addActionListener(e -> {
            if (lastFinalizedInvoice != null) exportPdf(lastFinalizedInvoice);
        });

        right.add(btnFinalize, "h 40!, gaptop 14");
        right.add(btnExportLastPdf, "h 36!, gaptop 6");

        split.add(left, "grow");
        split.add(right, "growy");
        return split;
    }

    private JPanel buildInvoicesTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow][]"));
        JPanel top = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][]"));
        top.setOpaque(false);
        txtInvSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadInvoices(); }
            @Override public void removeUpdate(DocumentEvent e) { loadInvoices(); }
            @Override public void changedUpdate(DocumentEvent e) { loadInvoices(); }
        });
        JButton btnRef = UiFactory.secondaryButton("Refresh");
        btnRef.addActionListener(e -> loadInvoices());
        top.add(txtInvSearch, "growx, h 36!");
        top.add(btnRef, "h 36!");

        UiFactory.styleTable(invTable);
        invTable.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());

        JPanel foot = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "[grow][][]"));
        foot.setOpaque(false);
        JButton btnSettle = UiFactory.primaryButton("Record Additional Payment");
        JButton btnPdf = UiFactory.secondaryButton("Export Selected PDF");
        btnPdf.setIcon(SvgIcons.of(SvgIcons.Name.PDF, 15, ThemeManager.primary()));
        btnSettle.addActionListener(e -> handleRecordAdditionalPayment());
        btnPdf.addActionListener(e -> {
            int r = invTable.getSelectedRow();
            if (r < 0) ToastNotification.show(this, "Select an invoice first.", ToastNotification.Type.WARNING);
            else exportPdf(invoices.get(invTable.convertRowIndexToModel(r)));
        });
        foot.add(new JLabel(), "growx");
        foot.add(btnPdf, "h 36!");
        foot.add(btnSettle, "gapleft 8, h 36!");

        card.add(top, "growx");
        card.add(UiFactory.cleanScroll(invTable), "grow");
        card.add(foot, "growx");
        return card;
    }

    private JPanel buildPaymentsTab() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow]"));
        card.add(UiFactory.sectionTitle("All Payment Transactions"));
        UiFactory.styleTable(payTable);
        payTable.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        card.add(UiFactory.cleanScroll(payTable), "grow, gaptop 8");
        return card;
    }

    private void syncPatientCharges() {
        Patient pt = (Patient) cmbPatient.getSelectedItem();
        if (pt == null) return;
        AsyncTask.run(() -> controller.buildAutoDraft(pt.getPatientId()), draft -> {
            currentDraft = draft;
            refreshDraftTable();
            tfDiscount.setText("0.00");
            tfPayNow.setText(draft.getTotalAmount().toPlainString());
            updateLiveSummary();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void refreshDraftTable() {
        draftModel.setRowCount(0);
        if (currentDraft == null) return;
        for (InvoiceItem it : currentDraft.getItems()) {
            draftModel.addRow(new Object[]{
                    it.getItemType(), it.getDescription(), it.getQuantity(),
                    ValidationUtil.formatCurrency(it.getUnitPrice()),
                    ValidationUtil.formatCurrency(it.getLineTotal())
            });
        }
    }

    private void addCustomLine() {
        if (currentDraft == null) {
            ToastNotification.show(this, "Select a patient first.", ToastNotification.Type.WARNING);
            return;
        }
        try {
            String desc = ValidationUtil.requireNonBlank(tfCustomDesc.getText(), "Description");
            BigDecimal amt = ValidationUtil.parseNonNegativeMoney(tfCustomAmount.getText(), "Amount");
            currentDraft.getItems().add(new InvoiceItem("OTHER", null, desc, 1, amt));
            tfCustomDesc.setText("");
            tfCustomAmount.setText("");
            refreshDraftTable();
            updateLiveSummary();
            tfPayNow.setText(currentDraft.getTotalAmount().toPlainString());
        } catch (Exception ex) {
            ToastNotification.show(this, ex.getMessage(), ToastNotification.Type.ERROR);
        }
    }

    private void removeSelectedLine() {
        if (currentDraft == null) return;
        int r = draftTable.getSelectedRow();
        if (r < 0) return;
        int modelRow = draftTable.convertRowIndexToModel(r);
        currentDraft.getItems().remove(modelRow);
        refreshDraftTable();
        updateLiveSummary();
    }

    private void updateLiveSummary() {
        if (currentDraft == null) return;
        BigDecimal disc = parseSafe(tfDiscount.getText());
        controller.recalculate(currentDraft, disc);
        lblSubtotal.setText(ValidationUtil.formatCurrency(currentDraft.getSubtotal()));
        lblTax.setText(ValidationUtil.formatCurrency(currentDraft.getTaxAmount()));
        lblGrandTotal.setText(ValidationUtil.formatCurrency(currentDraft.getTotalAmount()));

        BigDecimal pay = parseSafe(tfPayNow.getText());
        BigDecimal diff = pay.subtract(currentDraft.getTotalAmount());
        if (diff.compareTo(BigDecimal.ZERO) >= 0) {
            lblChangeOrDue.setText("Change Return: " + ValidationUtil.formatCurrency(diff));
            lblChangeOrDue.setForeground(ThemeManager.success());
        } else {
            lblChangeOrDue.setText("Remaining Due: " + ValidationUtil.formatCurrency(diff.abs()));
            lblChangeOrDue.setForeground(ThemeManager.warning());
        }
    }

    private void handleFinalize() {
        if (currentDraft == null || currentDraft.getItems().isEmpty()) {
            ToastNotification.show(this, "No billable line items. Auto-sync or add a custom charge first.", ToastNotification.Type.WARNING);
            return;
        }
        BigDecimal disc = parseSafe(tfDiscount.getText());
        BigDecimal pay = parseSafe(tfPayNow.getText());
        AsyncTask.run(() -> controller.finalizeInvoice(currentDraft, disc, pay, selectedMethod, tfRefNo.getText().trim(), "SmartHMS Billing"),
                saved -> {
                    lastFinalizedInvoice = saved;
                    btnExportLastPdf.setEnabled(true);
                    ToastNotification.show(this, "Invoice " + saved.getInvoiceNo() + " saved (" + saved.getStatus() + ")!", ToastNotification.Type.SUCCESS);
                    tfRefNo.setText("");
                    syncPatientCharges();
                    loadInvoices();
                    loadPayments();
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void handleRecordAdditionalPayment() {
        int r = invTable.getSelectedRow();
        if (r < 0) {
            ToastNotification.show(this, "Select an Unpaid or Partial invoice first.", ToastNotification.Type.WARNING);
            return;
        }
        Invoice inv = invoices.get(invTable.convertRowIndexToModel(r));
        if ("PAID".equalsIgnoreCase(inv.getStatus())) {
            ToastNotification.show(this, "Invoice " + inv.getInvoiceNo() + " is already PAID.", ToastNotification.Type.INFO);
            return;
        }
        String input = JOptionPane.showInputDialog(this,
                "Balance Due for " + inv.getInvoiceNo() + ": " + ValidationUtil.formatCurrency(inv.getBalanceDue()) + "\nEnter payment amount (LKR):",
                inv.getBalanceDue().toPlainString());
        if (input == null || input.trim().isEmpty()) return;
        try {
            BigDecimal amt = ValidationUtil.parseNonNegativeMoney(input, "Payment Amount");
            PaymentMethod method = (PaymentMethod) JOptionPane.showInputDialog(this, "Select Payment Method:",
                    "Payment Method", JOptionPane.QUESTION_MESSAGE, null, PaymentMethod.values(), PaymentMethod.CASH);
            if (method == null) return;
            AsyncTask.run(() -> controller.recordPayment(inv.getInvoiceId(), amt, method, "SETTLE-" + inv.getInvoiceNo()),
                    updated -> {
                        ToastNotification.show(this, "Payment recorded! Invoice " + updated.getInvoiceNo() + " is now " + updated.getStatus(), ToastNotification.Type.SUCCESS);
                        loadInvoices();
                        loadPayments();
                    }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
        } catch (Exception ex) {
            ToastNotification.show(this, ex.getMessage(), ToastNotification.Type.ERROR);
        }
    }

    private void exportPdf(Invoice inv) {
        AsyncTask.run(() -> controller.exportInvoicePdf(inv), path -> {
            ToastNotification.show(this, "PDF Invoice exported: " + path.toAbsolutePath(), ToastNotification.Type.SUCCESS);
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(path.toFile()); } catch (Exception ignored) {}
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private BigDecimal parseSafe(String s) {
        try { return s == null || s.trim().isEmpty() ? BigDecimal.ZERO : new BigDecimal(s.trim().replace(",", "")); }
        catch (NumberFormatException ex) { return BigDecimal.ZERO; }
    }

    private void loadInvoices() {
        String q = txtInvSearch.getText().trim();
        AsyncTask.run(() -> controller.listInvoices(q, "ALL"), list -> {
            invoices = list;
            invModel.setRowCount(0);
            for (Invoice i : list) {
                invModel.addRow(new Object[]{
                        i.getInvoiceNo(), DateUtil.formatDateTime(i.getCreatedAt()),
                        i.getPatientName() + " (" + i.getPatientCode() + ")",
                        ValidationUtil.formatCurrency(i.getTotalAmount()),
                        ValidationUtil.formatCurrency(i.getPaidAmount()),
                        ValidationUtil.formatCurrency(i.getBalanceDue()),
                        i.getStatus()
                });
            }
        }, err -> {});
    }

    private void loadPayments() {
        AsyncTask.run(() -> controller.listPayments(null), list -> {
            payModel.setRowCount(0);
            for (Payment p : list) {
                payModel.addRow(new Object[]{
                        DateUtil.formatDateTime(p.getPaidAt()), p.getInvoiceNo(), p.getPatientName(),
                        ValidationUtil.formatCurrency(p.getAmount()), p.getPaymentMethod().getLabel(),
                        p.getReferenceNo() != null ? p.getReferenceNo() : "-",
                        p.getReceivedByName() != null ? p.getReceivedByName() : "-"
                });
            }
        }, err -> {});
    }

    @Override
    public void refreshData() {
        AsyncTask.run(controller::listPatients, pts -> {
            cmbPatient.removeAllItems();
            for (Patient p : pts) cmbPatient.addItem(p);
            loadInvoices();
            loadPayments();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }
}
