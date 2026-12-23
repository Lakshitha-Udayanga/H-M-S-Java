package com.hms.controller;

import com.hms.model.Invoice;
import com.hms.model.Patient;
import com.hms.model.Payment;
import com.hms.model.PaymentMethod;
import com.hms.service.BillingService;
import com.hms.service.PatientService;
import com.hms.service.PdfQrExportService;
import com.hms.service.SystemAdminService;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class BillingController {
    private final BillingService billingService;
    private final PatientService patientService;
    private final PdfQrExportService pdfService;
    private final SystemAdminService adminService;

    public BillingController(BillingService billingService, PatientService patientService,
                             PdfQrExportService pdfService, SystemAdminService adminService) {
        this.billingService = billingService;
        this.patientService = patientService;
        this.pdfService = pdfService;
        this.adminService = adminService;
    }

    public List<Patient> listPatients() { return patientService.searchPatients(null, "ALL"); }

    public Invoice buildAutoDraft(long patientId) {
        return billingService.buildAutoDraftForPatient(patientId);
    }

    public void recalculate(Invoice draft, BigDecimal discount) {
        billingService.recalculateTotals(draft, discount, adminService.getHospitalSettings().getTaxRatePercent());
    }

    public Invoice finalizeInvoice(Invoice draft, BigDecimal discount, BigDecimal payAmount,
                                   PaymentMethod method, String refNo, String notes) {
        return billingService.finalizeInvoice(draft, discount, payAmount, method, refNo, notes);
    }

    public Invoice recordPayment(long invoiceId, BigDecimal amount, PaymentMethod method, String refNo) {
        return billingService.recordPayment(invoiceId, amount, method, refNo);
    }

    public List<Invoice> listInvoices(String query, String status) {
        return billingService.listInvoices(query, status);
    }

    public List<Payment> listPayments(String query) {
        return billingService.listPayments(query);
    }

    public Invoice getInvoice(long invoiceId) {
        return billingService.getInvoiceById(invoiceId);
    }

    public Path exportInvoicePdf(Invoice inv) {
        Invoice full = inv.getInvoiceId() != null ? billingService.getInvoiceById(inv.getInvoiceId()) : inv;
        Path out = Paths.get("exports", "Invoice_" + full.getInvoiceNo() + ".pdf");
        return pdfService.exportInvoicePdf(full, adminService.getHospitalSettings(), out);
    }
}
