// Sale.java — المسؤول: عبدالله حسني (الجزء 4)
//
// رأس فاتورة البيع: الرقم، التاريخ، الإجمالي بالقروش، طريقة الدفع (CASH/CARD)،
// وقائمة البنود. نفس أعمدة جدول sales بالظبط.

package com.pharmacy.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    // saleId بيبقى 0 قبل الحفظ، وبعد الحفظ الـ DAO بيحط الرقم اللي الداتا بيز ولّدته.
    private int saleId;
    private String saleDate;
    private long totalAmountPiasters;
    private String paymentMethod; // طريقة الدفع: كاش ('CASH') أو كارت ('CARD')
    
    private List<SaleItem> items = new ArrayList<>();

    // constructor فاضي للاستخدام العادي، وواحد بكل القيم للقراءة من الداتا بيز.
    public Sale() {}

    public Sale(int saleId, String saleDate, long totalAmountPiasters, String paymentMethod) {
        this.saleId = saleId;
        this.saleDate = saleDate;
        this.totalAmountPiasters = totalAmountPiasters;
        this.paymentMethod = paymentMethod;
    }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public String getSaleDate() { return saleDate; }
    public void setSaleDate(String saleDate) { this.saleDate = saleDate; }

    public long getTotalAmountPiasters() { return totalAmountPiasters; }
    public void setTotalAmountPiasters(long totalAmountPiasters) { this.totalAmountPiasters = totalAmountPiasters; }

    // تحويل القروش لجنيه للعرض، والعكس في setTotalAmountEgp
    // (movePointRight(2) معناها اضرب في 100، وlongValueExact بترفض أي كسر).
    public BigDecimal getTotalAmountEgp() {
        return BigDecimal.valueOf(totalAmountPiasters, 2);
    }

    public void setTotalAmountEgp(BigDecimal egp) {
        if (egp != null) {
            this.totalAmountPiasters = egp.movePointRight(2).longValueExact();
        }
    }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> items) { this.items = items; }
}
