// Medicine.java — المسؤول: عبدالرحمن محمد (الجزء 7: الأدوية والمخزون)
//
// كلاس الدواء: بيانات الصنف (الاسم، التصنيف، الباركود، سعر البيع، حد إعادة الطلب، الحالة).
// مهم للمناقشة: sellableStock مش عمود في الداتا بيز — ده حقل محسوب،
// بيتملا من استعلام الرصيد الصالح للبيع، ومش بيتحفظ ولا بيتعدل من الشاشة.

package com.pharmacy.model;

import java.math.BigDecimal;

public class Medicine {
    // الحقول الأساسية بنفس أعمدة جدول medicines.
    // السعر مخزّن بالقروش (integer) عشان الفلوس مايبقاش فيها أخطاء كسور.
    private int medicineId;
    private String medicineName;
    private String category;
    private String barcode;
    private long salePricePiasters;
    private int reorderLevel;
    private boolean active;
    
    // حقل محسوب (Calculated) مش مخزّن: مجموع quantity_remaining للتشغيلات غير المنتهية.
    // عشان كده الشاشة بتقول "المخزون يُحسب تلقائيًا من دفعات الشراء".
    private int sellableStock;

    // constructor فاضي للإنشاء من شاشة الإضافة، وواحد بكل القيم للقراءة من الداتا بيز.
    public Medicine() {}

    public Medicine(int medicineId, String medicineName, String category, String barcode, 
                    long salePricePiasters, int reorderLevel, boolean active) {
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.category = category;
        this.barcode = barcode;
        this.salePricePiasters = salePricePiasters;
        this.reorderLevel = reorderLevel;
        this.active = active;
    }

    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public long getSalePricePiasters() { return salePricePiasters; }
    public void setSalePricePiasters(long salePricePiasters) { this.salePricePiasters = salePricePiasters; }

    // تحويل السعر من قروش لجنيه للعرض، والعكس في setSalePriceEgp (× 100).
    public BigDecimal getSalePriceEgp() {
        return BigDecimal.valueOf(salePricePiasters, 2);
    }

    public void setSalePriceEgp(BigDecimal egp) {
        if (egp != null) {
            this.salePricePiasters = egp.movePointRight(2).longValueExact();
        }
    }

    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getSellableStock() { return sellableStock; }
    public void setSellableStock(int sellableStock) { this.sellableStock = sellableStock; }

    // قاعدة النقص في مكان واحد: الرصيد <= حد إعادة الطلب.
    public boolean isLowStock() {
        return sellableStock <= reorderLevel;
    }

    @Override
    // اللي بيتعرض في القوائم المنسدلة: اسم الدواء وسعره.
    public String toString() {
        return medicineName + " (" + getSalePriceEgp() + " EGP)";
    }
}
