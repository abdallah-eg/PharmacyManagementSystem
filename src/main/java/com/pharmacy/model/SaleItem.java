// SaleItem.java — المسؤول: عبدالله حسني (الجزء 4)
//
// بند في فاتورة بيع: مربوط بتشغيلة معينة (purchase_item_id)، وله كمية وسعر وإجمالي.
// ده اللي بيخلّي الفاتورة دقيقة: كل بند بيقول الدوا خرج من أنهي تشغيلة.

package com.pharmacy.model;

import java.math.BigDecimal;

public class SaleItem {
    // الحقول: رقم البند، رقم الفاتورة، رقم التشغيلة، والكمية والسعر والإجمالي بالقروش.
    // وفيه حقلين للعرض بس (اسم الدواء ورقم التشغيلة) بيتحطوا بعد الـ JOIN مش من الجدول.
    private int saleItemId;
    private int saleId;
    private int purchaseItemId;
    private String medicineName; // اسم الدواء جاي مع الاستعلام (JOIN) للعرض بس.
    private String batchNumber;  // رقم التشغيلة جاي مع الاستعلام (JOIN) للعرض بس.
    private int quantity;
    private long unitPricePiasters;
    private long lineTotalPiasters;

    // constructor فاضي + constructor بكل القيم اللي بيستخدمه SalesDAO عند القراءة.
    public SaleItem() {}

    public SaleItem(int saleItemId, int saleId, int purchaseItemId, int quantity, 
                    long unitPricePiasters, long lineTotalPiasters) {
        this.saleItemId = saleItemId;
        this.saleId = saleId;
        this.purchaseItemId = purchaseItemId;
        this.quantity = quantity;
        this.unitPricePiasters = unitPricePiasters;
        this.lineTotalPiasters = lineTotalPiasters;
    }

    public int getSaleItemId() { return saleItemId; }
    public void setSaleItemId(int saleItemId) { this.saleItemId = saleItemId; }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public int getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(int purchaseItemId) { this.purchaseItemId = purchaseItemId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public long getUnitPricePiasters() { return unitPricePiasters; }
    public void setUnitPricePiasters(long unitPricePiasters) { this.unitPricePiasters = unitPricePiasters; }

    public long getLineTotalPiasters() { return lineTotalPiasters; }
    public void setLineTotalPiasters(long lineTotalPiasters) { this.lineTotalPiasters = lineTotalPiasters; }

    public BigDecimal getUnitPriceEgp() {
        return BigDecimal.valueOf(unitPricePiasters, 2);
    }

    public BigDecimal getLineTotalEgp() {
        return BigDecimal.valueOf(lineTotalPiasters, 2);
    }
}
