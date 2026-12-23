package com.hms.model;

import java.math.BigDecimal;

public class InvoiceItem {
    private Long invoiceItemId;
    private Long invoiceId;
    private String itemType; // CONSULTATION, WARD_STAY, MEDICINE, LAB_TEST, OTHER
    private Long referenceId;
    private String description;
    private int quantity = 1;
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private BigDecimal lineTotal = BigDecimal.ZERO;

    public InvoiceItem() {}

    public InvoiceItem(String itemType, Long referenceId, String description, int quantity, BigDecimal unitPrice) {
        this.itemType = itemType;
        this.referenceId = referenceId;
        this.description = description;
        this.quantity = Math.max(1, quantity);
        this.unitPrice = unitPrice == null ? BigDecimal.ZERO : unitPrice;
        this.lineTotal = this.unitPrice.multiply(BigDecimal.valueOf(this.quantity));
    }

    public Long getInvoiceItemId() { return invoiceItemId; }
    public void setInvoiceItemId(Long invoiceItemId) { this.invoiceItemId = invoiceItemId; }

    public Long getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public Long getReferenceId() { return referenceId; }
    public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}
