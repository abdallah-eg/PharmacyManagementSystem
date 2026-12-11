// CartItem.java — المسؤول: عبدالله حسني (الجزء 4: نقطة البيع)
//
// سطر واحد في سلة الكاشير: الدواء + الكمية + سعر الوحدة وقت الإضافة.
// مهم: السلة عايشة في الذاكرة بس، مفيش أي حفظ في الداتا بيز قبل إتمام البيع.

package com.pharmacy.model;

import java.math.BigDecimal;

public class CartItem {
    // الحقول الثلاثة: الدواء نفسه (كائن كامل)، الكمية، وسعر الوحدة بالقروش.
    // بنخزّن السعر وقت الإضافة عشان لو السعر اتغير بعدين، الفاتورة تفضل بسعرها.
    private Medicine medicine;
    private int quantity;
    private long unitPricePiasters;

    // وقت الإنشاء بناخد سعر البيع الحالي من كارت الدواء نفسه.
    public CartItem(Medicine medicine, int quantity) {
        this.medicine = medicine;
        this.quantity = quantity;
        this.unitPricePiasters = medicine.getSalePricePiasters();
    }

    public Medicine getMedicine() { return medicine; }
    public void setMedicine(Medicine medicine) { this.medicine = medicine; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public long getUnitPricePiasters() { return unitPricePiasters; }
    public void setUnitPricePiasters(long unitPricePiasters) { this.unitPricePiasters = unitPricePiasters; }

    // إجمالي السطر = السعر × الكمية. multiplyExact بيمنع لف الرقم لو النتيجة كبيرة.
    // والدالتين اللي بعدها بيرجّعوا نفس القيمة بالجنيه (قسمة على 100) للعرض.
    public long getSubtotalPiasters() {
        return Math.multiplyExact(unitPricePiasters, (long) quantity);
    }

    public BigDecimal getUnitPriceEgp() {
        return BigDecimal.valueOf(unitPricePiasters, 2);
    }

    public BigDecimal getSubtotalEgp() {
        return BigDecimal.valueOf(getSubtotalPiasters(), 2);
    }

    public String getMedicineName() {
        return medicine.getMedicineName();
    }
}
