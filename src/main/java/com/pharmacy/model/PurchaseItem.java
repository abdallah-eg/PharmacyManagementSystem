// PurchaseItem.java — المسؤول: عبدالرحمن يسري (الجزء 5)
//
// ده أهم كلاس في جزء المشتريات: بند الفاتورة = تشغيلة (Batch).
// فيه: الدواء، رقم التشغيلة، تاريخ الصلاحية، الكمية الموردة، الكمية المتبقية، سعر الشراء.
// quantity_received بيفضل ثابت للأبد، وquantity_remaining هو اللي بينقص مع كل بيع —
// والفرق بينهم هو اللي اتصرف. الرصيد كله في البرنامج مبني على العمود التاني.

package com.pharmacy.model;

import java.math.BigDecimal;

public class PurchaseItem {
    // purchaseItemId هو نفس اللي بيتسجل في sale_items كـ purchase_item_id،
    // يعني من خلاله تعرف كل بيع خرج من أنهي تشغيلة.
    private int purchaseItemId;
    private int purchaseId;
    private int medicineId;
    private String medicineName; // اسم الدواء جاي مع الاستعلام (JOIN) للعرض بس.
    private String batchNumber;
    private String expiryDate; // تاريخ الصلاحية كنص بالشكل سنة-شهر-يوم.
    private int quantityReceived;
    private int quantityRemaining;
    private long unitCostPiasters;

    // constructor فاضي للإنشاء من شاشة التوريد، وواحد بكل القيم للقراءة من الداتا بيز.
    public PurchaseItem() {}

    public PurchaseItem(int purchaseItemId, int purchaseId, int medicineId, String batchNumber, 
                        String expiryDate, int quantityReceived, int quantityRemaining, long unitCostPiasters) {
        this.purchaseItemId = purchaseItemId;
        this.purchaseId = purchaseId;
        this.medicineId = medicineId;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.quantityReceived = quantityReceived;
        this.quantityRemaining = quantityRemaining;
        this.unitCostPiasters = unitCostPiasters;
    }

    public int getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(int purchaseItemId) { this.purchaseItemId = purchaseItemId; }

    public int getPurchaseId() { return purchaseId; }
    public void setPurchaseId(int purchaseId) { this.purchaseId = purchaseId; }

    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public int getQuantityReceived() { return quantityReceived; }
    public void setQuantityReceived(int quantityReceived) { this.quantityReceived = quantityReceived; }

    public int getQuantityRemaining() { return quantityRemaining; }
    public void setQuantityRemaining(int quantityRemaining) { this.quantityRemaining = quantityRemaining; }

    public long getUnitCostPiasters() { return unitCostPiasters; }
    public void setUnitCostPiasters(long unitCostPiasters) { this.unitCostPiasters = unitCostPiasters; }

    public BigDecimal getUnitCostEgp() {
        return BigDecimal.valueOf(unitCostPiasters, 2);
    }

    public void setUnitCostEgp(BigDecimal egp) {
        if (egp != null) {
            this.unitCostPiasters = egp.movePointRight(2).longValueExact();
        }
    }

    // إجمالي البند = سعر الشراء × الكمية الموردة (مش المتبقية).
    // ده اللي بيتجمع في PurchaseService ليطلع إجمالي الفاتورة.
    public BigDecimal getSubtotalEgp() {
        return getUnitCostEgp().multiply(BigDecimal.valueOf(quantityReceived));
    }
}
