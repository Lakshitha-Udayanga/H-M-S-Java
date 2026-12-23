package com.hms.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Medicine {
    private Long medicineId;
    private String medicineCode;
    private String name;
    private String category;
    private String batchNo;
    private BigDecimal unitPrice;
    private int stockQty;
    private int reorderLevel = 20;
    private LocalDate expiryDate;
    private boolean active = true;

    public boolean isLowStock() {
        return stockQty <= reorderLevel;
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }

    public boolean isExpiringSoon(int days) {
        if (expiryDate == null || isExpired()) return false;
        return !expiryDate.isAfter(LocalDate.now().plusDays(days));
    }

    public String getStockStatusLabel() {
        if (isExpired()) return "Expired";
        if (stockQty <= 0) return "Out of Stock";
        if (isLowStock()) return "Low Stock";
        if (isExpiringSoon(30)) return "Expiring Soon";
        return "In Stock";
    }

    public Long getMedicineId() { return medicineId; }
    public void setMedicineId(Long medicineId) { this.medicineId = medicineId; }

    public String getMedicineCode() { return medicineCode; }
    public void setMedicineCode(String medicineCode) { this.medicineCode = medicineCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public int getStockQty() { return stockQty; }
    public void setStockQty(int stockQty) { this.stockQty = stockQty; }

    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return name + " (Stock: " + stockQty + ", Batch: " + batchNo + ")";
    }
}
