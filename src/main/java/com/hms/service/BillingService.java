package com.hms.service;

import com.hms.config.DatabaseManager;
import com.hms.dao.AppointmentDao;
import com.hms.dao.AuditLogDao;
import com.hms.dao.BillingDao;
import com.hms.dao.HospitalSettingsDao;
import com.hms.dao.LabTestDao;
import com.hms.dao.PatientDao;
import com.hms.dao.PharmacyDao;
import com.hms.dao.WardBedDao;
import com.hms.model.Admission;
import com.hms.model.Appointment;
import com.hms.model.HmsException;
import com.hms.model.HospitalSettings;
import com.hms.model.Invoice;
import com.hms.model.InvoiceItem;
import com.hms.model.LabTest;
import com.hms.model.Patient;
import com.hms.model.Payment;
import com.hms.model.PaymentMethod;
import com.hms.model.PrescriptionItem;
import com.hms.model.Role;
import com.hms.util.SessionContext;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class BillingService {
    private final BillingDao billingDao;
    private final PatientDao patientDao;
    private final AppointmentDao appointmentDao;
    private final WardBedDao wardBedDao;
    private final PharmacyDao pharmacyDao;
    private final LabTestDao labTestDao;
    private final HospitalSettingsDao settingsDao;
    private final AuditLogDao auditLogDao;

    public BillingService() {
        this(new BillingDao(), new PatientDao(), new AppointmentDao(), new WardBedDao(),
                new PharmacyDao(), new LabTestDao(), new HospitalSettingsDao(), new AuditLogDao());
    }

    public BillingService(BillingDao billingDao, PatientDao patientDao, AppointmentDao appointmentDao,
                          WardBedDao wardBedDao, PharmacyDao pharmacyDao, LabTestDao labTestDao,
                          HospitalSettingsDao settingsDao, AuditLogDao auditLogDao) {
        this.billingDao = billingDao;
        this.patientDao = patientDao;
        this.appointmentDao = appointmentDao;
        this.wardBedDao = wardBedDao;
        this.pharmacyDao = pharmacyDao;
        this.labTestDao = labTestDao;
        this.settingsDao = settingsDao;
        this.auditLogDao = auditLogDao;
    }

    /**
     * Smart Auto-Itemized Draft Builder:
     * Automatically pulls unbilled Doctor Consultations, Ward Bed Stay Days, Dispensed Medicines, and Lab Tests.
     */
    public Invoice buildAutoDraftForPatient(long patientId) {
        Patient patient = patientDao.findById(patientId)
                .orElseThrow(() -> new HmsException("Patient not found."));
        HospitalSettings settings = settingsDao.getSettings();

        Invoice draft = new Invoice();
        draft.setPatientId(patientId);
        draft.setPatientName(patient.getFullName());
        draft.setPatientCode(patient.getPatientCode());
        draft.setPatientNic(patient.getNicNo());
        draft.setPatientContact(patient.getContactNo());

        List<InvoiceItem> items = new ArrayList<>();

        // 1. Unbilled Appointments (Consultations)
        for (Appointment ap : appointmentDao.findUnbilledByPatient(patientId)) {
            BigDecimal fee = ap.getConsultationFee() != null ? ap.getConsultationFee() : new BigDecimal("2500.00");
            items.add(new InvoiceItem(
                    "CONSULTATION",
                    ap.getAppointmentId(),
                    "Doctor Consultation — " + ap.getDoctorName() + " (" + ap.getDoctorSpecialization() + ")",
                    1,
                    fee));
        }

        // 2. Unbilled Admissions (Ward Stay Days x Daily Rate)
        for (Admission adm : wardBedDao.findUnbilledAdmissionsByPatient(patientId)) {
            int days = adm.calculateStayDays();
            BigDecimal rate = adm.getWardDailyRate() != null ? adm.getWardDailyRate() : new BigDecimal("4500.00");
            draft.setAdmissionId(adm.getAdmissionId());
            items.add(new InvoiceItem(
                    "WARD_STAY",
                    adm.getAdmissionId(),
                    "Ward Stay — " + adm.getWardName() + " (" + adm.getBedNumber() + ", " + days + " day" + (days > 1 ? "s" : "") + ")",
                    days,
                    rate));
        }

        // 3. Unbilled Dispensed Medicines
        for (PrescriptionItem pi : pharmacyDao.findUnbilledDispensedItemsByPatient(patientId)) {
            items.add(new InvoiceItem(
                    "MEDICINE",
                    pi.getItemId(),
                    "Medicine — " + pi.getMedicineName() + " (" + pi.getDosage() + ")",
                    pi.getQuantity(),
                    pi.getUnitPrice()));
        }

        // 4. Unbilled Lab Tests
        for (LabTest lt : labTestDao.findUnbilledByPatient(patientId)) {
            items.add(new InvoiceItem(
                    "LAB_TEST",
                    lt.getLabTestId(),
                    "Lab Test — " + lt.getTestName() + " (" + lt.getTestCode() + ")",
                    1,
                    lt.getFee()));
        }

        draft.setItems(items);
        recalculateTotals(draft, BigDecimal.ZERO, settings.getTaxRatePercent());
        return draft;
    }

    public void recalculateTotals(Invoice invoice, BigDecimal discount, BigDecimal taxPercent) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceItem it : invoice.getItems()) {
            BigDecimal line = it.getUnitPrice().multiply(BigDecimal.valueOf(it.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            it.setLineTotal(line);
            subtotal = subtotal.add(line);
        }
        BigDecimal safeDiscount = discount == null ? BigDecimal.ZERO : discount.max(BigDecimal.ZERO);
        if (safeDiscount.compareTo(subtotal) > 0) {
            safeDiscount = subtotal;
        }
        BigDecimal taxable = subtotal.subtract(safeDiscount);
        BigDecimal safeTaxRate = taxPercent == null ? BigDecimal.ZERO : taxPercent.max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(safeTaxRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

        invoice.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        invoice.setDiscount(safeDiscount.setScale(2, RoundingMode.HALF_UP));
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(total);
    }

    public Invoice finalizeInvoice(Invoice draft, BigDecimal discount, BigDecimal payAmount,
                                   PaymentMethod paymentMethod, String referenceNo, String notes) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.CASHIER, Role.RECEPTIONIST);
        if (draft.getPatientId() == null) throw new HmsException("Please select a patient.");
        if (draft.getItems() == null || draft.getItems().isEmpty()) {
            throw new HmsException("Invoice must contain at least one billable item.");
        }

        HospitalSettings settings = settingsDao.getSettings();
        recalculateTotals(draft, discount, settings.getTaxRatePercent());

        BigDecimal pay = payAmount == null ? BigDecimal.ZERO : payAmount.setScale(2, RoundingMode.HALF_UP);
        if (pay.compareTo(BigDecimal.ZERO) < 0) {
            throw new HmsException("Payment amount cannot be negative.");
        }
        if (pay.compareTo(draft.getTotalAmount()) > 0) {
            // Cap applied amount at total while allowing cashier to see change in UI
            pay = draft.getTotalAmount();
        }

        final BigDecimal appliedPayment = pay;
        Invoice saved = DatabaseManager.executeInTransaction(conn -> {
            draft.setInvoiceNo(billingDao.generateNextInvoiceNo(conn));
            draft.setPaidAmount(appliedPayment);
            draft.setStatus(resolveStatus(draft.getTotalAmount(), appliedPayment));
            draft.setNotes(notes);
            draft.setCreatedBy(SessionContext.currentUserId());

            Invoice created = billingDao.createInvoice(conn, draft);

            // Mark synced clinical items as billed atomically so they are never double-billed
            for (InvoiceItem it : created.getItems()) {
                if (it.getReferenceId() == null) continue;
                switch (it.getItemType()) {
                    case "CONSULTATION": appointmentDao.markBilled(conn, it.getReferenceId()); break;
                    case "WARD_STAY": wardBedDao.markAdmissionBilled(conn, it.getReferenceId()); break;
                    case "MEDICINE": pharmacyDao.markPrescriptionItemBilled(conn, it.getReferenceId()); break;
                    case "LAB_TEST": labTestDao.markBilled(conn, it.getReferenceId()); break;
                    default: break;
                }
            }

            if (appliedPayment.compareTo(BigDecimal.ZERO) > 0) {
                Payment p = new Payment();
                p.setInvoiceId(created.getInvoiceId());
                p.setAmount(appliedPayment);
                p.setPaymentMethod(paymentMethod != null ? paymentMethod : PaymentMethod.CASH);
                p.setReferenceNo(referenceNo);
                p.setReceivedBy(SessionContext.currentUserId());
                billingDao.addPayment(conn, p);
            }
            return created;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "CREATE_INVOICE", "INVOICE", saved.getInvoiceNo(),
                "Total: LKR " + saved.getTotalAmount() + " | Paid: LKR " + saved.getPaidAmount() + " (" + saved.getStatus() + ")");
        return billingDao.findInvoiceById(saved.getInvoiceId()).orElse(saved);
    }

    public Invoice recordPayment(long invoiceId, BigDecimal amount, PaymentMethod method, String referenceNo) {
        SessionContext.requireAnyRole(Role.ADMIN, Role.CASHIER, Role.RECEPTIONIST);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new HmsException("Payment amount must be greater than zero.");
        }

        Invoice updated = DatabaseManager.executeInTransaction(conn -> {
            Invoice inv = billingDao.findInvoiceById(invoiceId)
                    .orElseThrow(() -> new HmsException("Invoice not found."));
            if ("PAID".equalsIgnoreCase(inv.getStatus())) {
                throw new HmsException("This invoice is already fully paid.");
            }
            BigDecimal due = inv.getBalanceDue();
            BigDecimal applied = amount.compareTo(due) > 0 ? due : amount.setScale(2, RoundingMode.HALF_UP);

            Payment p = new Payment();
            p.setInvoiceId(invoiceId);
            p.setAmount(applied);
            p.setPaymentMethod(method != null ? method : PaymentMethod.CASH);
            p.setReferenceNo(referenceNo);
            p.setReceivedBy(SessionContext.currentUserId());
            billingDao.addPayment(conn, p);

            BigDecimal newPaid = inv.getPaidAmount().add(applied).setScale(2, RoundingMode.HALF_UP);
            String newStatus = resolveStatus(inv.getTotalAmount(), newPaid);
            billingDao.updateInvoicePaymentState(conn, invoiceId, newPaid, newStatus);
            inv.setPaidAmount(newPaid);
            inv.setStatus(newStatus);
            return inv;
        });

        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "RECORD_PAYMENT", "INVOICE", updated.getInvoiceNo(),
                "Received LKR " + amount + " via " + (method != null ? method.getLabel() : "Cash"));
        return billingDao.findInvoiceById(invoiceId).orElse(updated);
    }

    public List<Invoice> listInvoices(String query, String statusFilter) {
        return billingDao.findAllInvoices(query, statusFilter);
    }

    public List<Payment> listPayments(String query) {
        return billingDao.findAllPayments(query);
    }

    public Invoice getInvoiceById(long invoiceId) {
        return billingDao.findInvoiceById(invoiceId)
                .orElseThrow(() -> new HmsException("Invoice not found."));
    }

    private String resolveStatus(BigDecimal total, BigDecimal paid) {
        if (total.compareTo(BigDecimal.ZERO) == 0 || paid.compareTo(total) >= 0) return "PAID";
        if (paid.compareTo(BigDecimal.ZERO) > 0) return "PARTIAL";
        return "UNPAID";
    }
}
