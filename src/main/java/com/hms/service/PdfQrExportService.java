package com.hms.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.hms.model.HmsException;
import com.hms.model.HospitalSettings;
import com.hms.model.Invoice;
import com.hms.model.InvoiceItem;
import com.hms.model.LabTest;
import com.hms.model.Patient;
import com.hms.model.Payment;
import com.hms.util.DateUtil;
import com.hms.util.ValidationUtil;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

public class PdfQrExportService {
    private static final Color BRAND_TEAL = new Color(0x0D, 0x94, 0x88);
    private static final Color DARK_SLATE = new Color(0x0F, 0x17, 0x2A);
    private static final Color MUTED_GRAY = new Color(0x64, 0x74, 0x8B);
    private static final Color LIGHT_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color DANGER_RED = new Color(0xDC, 0x26, 0x26);

    public BufferedImage generateQrImage(String payload, int sizePx) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx,
                    Collections.singletonMap(EncodeHintType.MARGIN, 1));
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (Exception ex) {
            throw new HmsException("Failed generating QR code: " + ex.getMessage(), ex);
        }
    }

    public Path exportPatientQrCardPdf(Patient p, HospitalSettings settings, Path outputPath) {
        try {
            if (outputPath.getParent() != null) Files.createDirectories(outputPath.getParent());
            Document doc = new Document(PageSize.A6.rotate(), 18, 18, 16, 16);
            PdfWriter.getInstance(doc, new FileOutputStream(outputPath.toFile()));
            doc.open();

            // Header bar
            PdfPTable header = new PdfPTable(1);
            header.setWidthPercentage(100);
            PdfPCell hCell = new PdfPCell();
            hCell.setBackgroundColor(BRAND_TEAL);
            hCell.setBorder(Rectangle.NO_BORDER);
            hCell.setPadding(8);
            Paragraph title = new Paragraph(settings.getHospitalName(), new Font(Font.HELVETICA, 12, Font.BOLD, Color.WHITE));
            Paragraph sub = new Paragraph("SMART PATIENT HEALTH ID CARD  |  " + settings.getPhone(),
                    new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(0xCC, 0xFB, 0xF1)));
            hCell.addElement(title);
            hCell.addElement(sub);
            header.addCell(hCell);
            doc.add(header);

            PdfPTable body = new PdfPTable(new float[]{2.3f, 1.1f});
            body.setWidthPercentage(100);
            body.setSpacingBefore(10);

            PdfPCell infoCell = new PdfPCell();
            infoCell.setBorder(Rectangle.NO_BORDER);
            infoCell.setPadding(4);
            Font bold = new Font(Font.HELVETICA, 11, Font.BOLD, DARK_SLATE);
            Font label = new Font(Font.HELVETICA, 8, Font.BOLD, MUTED_GRAY);
            Font val = new Font(Font.HELVETICA, 9, Font.NORMAL, DARK_SLATE);

            infoCell.addElement(new Paragraph(p.getFullName(), bold));
            infoCell.addElement(new Paragraph("Patient ID: " + p.getPatientCode() + "   |   Blood: " + p.getBloodGroup().getLabel(), label));
            infoCell.addElement(new Paragraph("NIC No: " + p.getNicNo(), val));
            infoCell.addElement(new Paragraph("DOB / Age: " + DateUtil.formatDate(p.getDateOfBirth()) + " (" + p.getAge() + " yrs) • " + p.getGender().getLabel(), val));
            infoCell.addElement(new Paragraph("Contact: " + p.getContactNo(), val));
            infoCell.addElement(new Paragraph("Emergency: " + (p.getEmergencyContact() != null ? p.getEmergencyContact() : "-"), val));
            if (p.hasAllergies()) {
                Paragraph alert = new Paragraph("ALLERGY ALERT: " + p.getAllergies(), new Font(Font.HELVETICA, 8.5f, Font.BOLD, DANGER_RED));
                alert.setSpacingBefore(4);
                infoCell.addElement(alert);
            }
            body.addCell(infoCell);

            // QR Code column
            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            String qrText = "SMARTHMS|" + p.getPatientCode() + "|" + p.getNicNo() + "|" + p.getFullName() + "|" + p.getBloodGroup().getLabel();
            BufferedImage qrBuf = generateQrImage(qrText, 180);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(qrBuf, "png", baos);
            Image qrImg = Image.getInstance(baos.toByteArray());
            qrImg.scaleToFit(95, 95);
            qrImg.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrImg);
            Paragraph codeCap = new Paragraph(p.getPatientCode(), new Font(Font.COURIER, 8, Font.BOLD, DARK_SLATE));
            codeCap.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(codeCap);
            body.addCell(qrCell);

            doc.add(body);
            doc.close();
            return outputPath;
        } catch (Exception ex) {
            throw new HmsException("Failed exporting Patient QR ID Card PDF: " + ex.getMessage(), ex);
        }
    }

    public Path exportInvoicePdf(Invoice inv, HospitalSettings settings, Path outputPath) {
        try {
            if (outputPath.getParent() != null) Files.createDirectories(outputPath.getParent());
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(outputPath.toFile()));
            doc.open();

            // Header Banner
            PdfPTable banner = new PdfPTable(new float[]{2.5f, 1.2f});
            banner.setWidthPercentage(100);
            PdfPCell left = new PdfPCell();
            left.setBackgroundColor(DARK_SLATE);
            left.setBorder(Rectangle.NO_BORDER);
            left.setPadding(14);
            left.addElement(new Paragraph(settings.getHospitalName(), new Font(Font.HELVETICA, 16, Font.BOLD, Color.WHITE)));
            left.addElement(new Paragraph(settings.getAddress(), new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(0xCB, 0xD5, 0xE1))));
            left.addElement(new Paragraph("Tel: " + settings.getPhone() + "  |  " + settings.getEmail(), new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(0x94, 0xA3, 0xB8))));

            PdfPCell right = new PdfPCell();
            right.setBackgroundColor(BRAND_TEAL);
            right.setBorder(Rectangle.NO_BORDER);
            right.setPadding(14);
            Paragraph invTitle = new Paragraph("TAX INVOICE", new Font(Font.HELVETICA, 14, Font.BOLD, Color.WHITE));
            invTitle.setAlignment(Element.ALIGN_RIGHT);
            Paragraph invNo = new Paragraph(inv.getInvoiceNo(), new Font(Font.COURIER, 11, Font.BOLD, Color.WHITE));
            invNo.setAlignment(Element.ALIGN_RIGHT);
            Paragraph invStatus = new Paragraph("STATUS: " + inv.getStatus(), new Font(Font.HELVETICA, 9, Font.BOLD, new Color(0xEC, 0xFD, 0xF5)));
            invStatus.setAlignment(Element.ALIGN_RIGHT);
            right.addElement(invTitle);
            right.addElement(invNo);
            right.addElement(invStatus);

            banner.addCell(left);
            banner.addCell(right);
            doc.add(banner);

            // Patient & Invoice Metadata
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(14);
            Font mLabel = new Font(Font.HELVETICA, 9, Font.BOLD, MUTED_GRAY);
            Font mVal = new Font(Font.HELVETICA, 10, Font.NORMAL, DARK_SLATE);

            PdfPCell pCell = new PdfPCell();
            pCell.setBorder(Rectangle.NO_BORDER);
            pCell.addElement(new Paragraph("BILLED TO", mLabel));
            pCell.addElement(new Paragraph(inv.getPatientName() + " (" + inv.getPatientCode() + ")", new Font(Font.HELVETICA, 11, Font.BOLD, DARK_SLATE)));
            pCell.addElement(new Paragraph("NIC: " + inv.getPatientNic() + "  |  Tel: " + inv.getPatientContact(), mVal));

            PdfPCell dCell = new PdfPCell();
            dCell.setBorder(Rectangle.NO_BORDER);
            dCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph dateP = new Paragraph("Issued: " + DateUtil.formatDateTime(inv.getCreatedAt()), mVal);
            dateP.setAlignment(Element.ALIGN_RIGHT);
            dCell.addElement(dateP);
            meta.addCell(pCell);
            meta.addCell(dCell);
            doc.add(meta);

            // Line Items Table
            PdfPTable table = new PdfPTable(new float[]{0.9f, 3.2f, 0.7f, 1.1f, 1.2f});
            table.setWidthPercentage(100);
            table.setSpacingBefore(16);
            String[] cols = {"Category", "Description", "Qty", "Unit Price", "Amount"};
            for (String c : cols) {
                PdfPCell hc = new PdfPCell(new Phrase(c, new Font(Font.HELVETICA, 9, Font.BOLD, DARK_SLATE)));
                hc.setBackgroundColor(LIGHT_BG);
                hc.setPadding(8);
                hc.setBorderColor(new Color(0xE2, 0xE8, 0xF0));
                table.addCell(hc);
            }

            Font cellFont = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, DARK_SLATE);
            for (InvoiceItem it : inv.getItems()) {
                table.addCell(styledCell(it.getItemType(), cellFont, Element.ALIGN_LEFT));
                table.addCell(styledCell(it.getDescription(), cellFont, Element.ALIGN_LEFT));
                table.addCell(styledCell(String.valueOf(it.getQuantity()), cellFont, Element.ALIGN_CENTER));
                table.addCell(styledCell(ValidationUtil.formatCurrency(it.getUnitPrice()), cellFont, Element.ALIGN_RIGHT));
                table.addCell(styledCell(ValidationUtil.formatCurrency(it.getLineTotal()), cellFont, Element.ALIGN_RIGHT));
            }
            doc.add(table);

            // Summary Box
            PdfPTable totals = new PdfPTable(new float[]{3.5f, 1.5f, 1.5f});
            totals.setWidthPercentage(100);
            totals.setSpacingBefore(14);
            addTotalRow(totals, "Subtotal", ValidationUtil.formatCurrency(inv.getSubtotal()), false);
            addTotalRow(totals, "Discount", "- " + ValidationUtil.formatCurrency(inv.getDiscount()), false);
            addTotalRow(totals, "Tax", ValidationUtil.formatCurrency(inv.getTaxAmount()), false);
            addTotalRow(totals, "Grand Total", ValidationUtil.formatCurrency(inv.getTotalAmount()), true);
            addTotalRow(totals, "Amount Paid", ValidationUtil.formatCurrency(inv.getPaidAmount()), false);
            addTotalRow(totals, "Balance Due", ValidationUtil.formatCurrency(inv.getBalanceDue()), true);
            doc.add(totals);

            if (inv.getPayments() != null && !inv.getPayments().isEmpty()) {
                Paragraph payTitle = new Paragraph("Payment Transactions", new Font(Font.HELVETICA, 10, Font.BOLD, DARK_SLATE));
                payTitle.setSpacingBefore(16);
                doc.add(payTitle);
                for (Payment p : inv.getPayments()) {
                    doc.add(new Paragraph("• " + DateUtil.formatDateTime(p.getPaidAt())
                            + " — " + ValidationUtil.formatCurrency(p.getAmount())
                            + " via " + p.getPaymentMethod().getLabel()
                            + (p.getReferenceNo() != null && !p.getReferenceNo().trim().isEmpty() ? " (Ref: " + p.getReferenceNo() + ")" : ""),
                            new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED_GRAY)));
                }
            }

            Paragraph footer = new Paragraph("\nThank you for trusting " + settings.getHospitalName()
                    + ". Wishing you a speedy recovery.\nComputer-generated receipt — valid without signature.",
                    new Font(Font.HELVETICA, 8.5f, Font.ITALIC, MUTED_GRAY));
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(22);
            doc.add(footer);

            doc.close();
            return outputPath;
        } catch (Exception ex) {
            throw new HmsException("Failed exporting PDF invoice: " + ex.getMessage(), ex);
        }
    }

    public Path exportLabReportPdf(LabTest lt, Patient patient, HospitalSettings settings, Path outputPath) {
        try {
            if (outputPath.getParent() != null) Files.createDirectories(outputPath.getParent());
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(outputPath.toFile()));
            doc.open();

            Paragraph head = new Paragraph(settings.getHospitalName() + "\nDIAGNOSTIC LABORATORY REPORT",
                    new Font(Font.HELVETICA, 15, Font.BOLD, BRAND_TEAL));
            head.setAlignment(Element.ALIGN_CENTER);
            doc.add(head);
            doc.add(new Paragraph(settings.getAddress() + "  |  " + settings.getPhone() + "\n\n",
                    new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED_GRAY)));

            PdfPTable table = new PdfPTable(new float[]{1.4f, 2.6f});
            table.setWidthPercentage(100);
            Font k = new Font(Font.HELVETICA, 10, Font.BOLD, DARK_SLATE);
            Font v = new Font(Font.HELVETICA, 10, Font.NORMAL, DARK_SLATE);
            addKv(table, "Report Code", lt.getTestCode(), k, v);
            addKv(table, "Patient", patient.getFullName() + " (" + patient.getPatientCode() + " | NIC: " + patient.getNicNo() + ")", k, v);
            addKv(table, "Age / Gender", patient.getAge() + " yrs / " + patient.getGender().getLabel(), k, v);
            addKv(table, "Test Name", lt.getTestName() + " [" + lt.getCategory() + "]", k, v);
            addKv(table, "Status", lt.getStatus(), k, v);
            addKv(table, "Ordered Date", DateUtil.formatDateTime(lt.getOrderedAt()), k, v);
            addKv(table, "Completed Date", DateUtil.formatDateTime(lt.getCompletedAt()), k, v);
            addKv(table, "Result Findings", lt.getResultValue() != null ? lt.getResultValue() : "Pending", k, v);
            addKv(table, "Reference Range", lt.getNormalRange() != null ? lt.getNormalRange() : "-", k, v);
            addKv(table, "Lab Remarks", lt.getRemarks() != null ? lt.getRemarks() : "-", k, v);
            doc.add(table);

            doc.close();
            return outputPath;
        } catch (Exception ex) {
            throw new HmsException("Failed exporting Lab Report PDF: " + ex.getMessage(), ex);
        }
    }

    private PdfPCell styledCell(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text != null ? text : "", font));
        c.setPadding(7);
        c.setHorizontalAlignment(align);
        c.setBorderColor(new Color(0xE2, 0xE8, 0xF0));
        return c;
    }

    private void addTotalRow(PdfPTable t, String label, String value, boolean highlight) {
        PdfPCell empty = new PdfPCell(new Phrase(""));
        empty.setBorder(Rectangle.NO_BORDER);
        t.addCell(empty);

        Font f = highlight
                ? new Font(Font.HELVETICA, 10.5f, Font.BOLD, BRAND_TEAL)
                : new Font(Font.HELVETICA, 9.5f, Font.NORMAL, DARK_SLATE);
        PdfPCell lc = new PdfPCell(new Phrase(label, f));
        lc.setBorder(Rectangle.NO_BORDER);
        lc.setPadding(4);
        lc.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(lc);

        PdfPCell vc = new PdfPCell(new Phrase(value, f));
        vc.setBorder(Rectangle.NO_BORDER);
        vc.setPadding(4);
        vc.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(vc);
    }

    private void addKv(PdfPTable t, String key, String val, Font kf, Font vf) {
        PdfPCell c1 = new PdfPCell(new Phrase(key, kf));
        c1.setBackgroundColor(LIGHT_BG);
        c1.setPadding(8);
        c1.setBorderColor(new Color(0xE2, 0xE8, 0xF0));
        PdfPCell c2 = new PdfPCell(new Phrase(val != null ? val : "-", vf));
        c2.setPadding(8);
        c2.setBorderColor(new Color(0xE2, 0xE8, 0xF0));
        t.addCell(c1);
        t.addCell(c2);
    }
}
