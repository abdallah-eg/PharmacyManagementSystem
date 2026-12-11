// SalesService.java — المسؤول: عبدالله حسني (الجزء 4)
//
// طبقة الخدمة: كل قواعد التحقق قبل الحفظ. الكنترولر بينده هنا، وهنا بننده على الـ DAO.
// الترتيب: السلة مش فاضية ← طريقة الدفع صح ← الكميات معقولة ← الإجمالي مظبوط ← الحفظ.
// أسئلة متوقعة: ليه فيه Service بين الكنترولر والـ DAO؟ إيه فايدة الطبقة دي؟

package com.pharmacy.service;

import com.pharmacy.dao.SalesDAO;
import com.pharmacy.model.CartItem;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class SalesService {

    // الخدمة بتمسك الـ DAO — والشاشة بتمسك الخدمة. كده الشاشة مش عارفة حاجة عن SQL.
    private final SalesDAO salesDAO = new SalesDAO();

    // أهم دالة: بتتحقق من كل حاجة الأول، وبعد كده تنادي processSale اللي بتعمل البيع فعلًا.
    // لو أي تحقق فشل، بنرمي IllegalArgumentException برسالة عربية للمستخدم.
    public void completeSale(Sale sale, List<CartItem> cart) throws Exception {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("لا يمكن إتمام البيع بسلة مشتريات فارغة.");
        }
        // طريقة الدفع لازم تكون CASH أو CARD — أي قيمة تانية مرفوضة.
        if (sale.getPaymentMethod() == null || (!sale.getPaymentMethod().equals("CASH") && !sale.getPaymentMethod().equals("CARD"))) {
            throw new IllegalArgumentException("يجب اختيار طريقة دفع صحيحة (نقداً CASH أو بطاقة CARD).");
        }

        if (sale.getSaleDate() == null || sale.getSaleDate().isBlank()) {
            sale.setSaleDate(LocalDate.now().toString());
        }

        long grossPiasters = 0;
        for (CartItem item : cart) {
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("كمية الدواء يجب أن تكون أكبر من الصفر: " + item.getMedicineName());
            }
            if (item.getQuantity() > item.getMedicine().getSellableStock()) {
                throw new IllegalArgumentException("الكمية المطلوبة (" + item.getQuantity() 
                    + ") تتجاوز الرصيد الصالح للبيع (" + item.getMedicine().getSellableStock() 
                    + ") لدواء: " + item.getMedicineName());
            }
            // بنحسب إجمالي السلة من بنودها، وبنرفض أي كمية أكبر من الرصيد الصالح للبيع.
            // بعدها لو الإجمالي مش محدد أو أكبر من الحساب، بنصحّحه للإجمالي الحقيقي.
            grossPiasters = Math.addExact(grossPiasters, item.getSubtotalPiasters());
        }

        // لو الإجمالي مش متحدد (أو صفر)، بنحسبه من مجموع البنود قبل أي خصم.
        if (sale.getTotalAmountPiasters() <= 0) {
            sale.setTotalAmountPiasters(grossPiasters);
        } else if (sale.getTotalAmountPiasters() > grossPiasters) {
            // مينفعش نحصّل أكتر من الإجمالي، فلو الرقم أكبر من الإجمالي بنرجّعه للإجمالي.
            sale.setTotalAmountPiasters(grossPiasters);
        }

        salesDAO.processSale(sale, cart);
    }

    // قراءة سجل المبيعات وتفاصيل فاتورة — تمرير مباشر للـ DAO.
    public List<Sale> getHistory(String start, String end) throws SQLException {
        return salesDAO.getSalesHistory(start, end);
    }

    public List<SaleItem> getDetails(int saleId) throws SQLException {
        return salesDAO.getSaleDetails(saleId);
    }
}
