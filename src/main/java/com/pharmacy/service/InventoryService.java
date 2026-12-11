// InventoryService.java — المسؤول: عبدالرحمن محمد (الأدوية والمخزون)
//
// خدمة المخزون: قواعد التحقق الخاصة بالأدوية + قائمة التصنيفات الثابتة.
// الفكرة: الشاشة بتعرض التصنيفات من هنا، ومفيش تصنيف جديد يتكتب بإيد —
// كده كل الأدوية بتقع في 6 تصنيفات معروفة والتقارير تفضل منظمة.

package com.pharmacy.service;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.model.Medicine;

import java.sql.SQLException;
import java.util.List;

public class InventoryService {

    // التصنيفات الستة الثابتة: مسكنات، مضادات حيوية، فيتامينات، برد وإنفلونزا، عناية بالبشرة، أخرى.
    // List.of بيعمل ليستة غير قابلة للتعديل (Immutable) — مفيش حد يضيف فيها بالغلط.
    public static final List<String> FIXED_CATEGORIES = List.of(
        "Painkillers",
        "Antibiotics",
        "Vitamins",
        "Cold and Flu",
        "Skincare",
        "Other"
    );

    // الشاشة بتاخد التصنيفات من هنا عشان تملأ القائمة المنسدلة والفلتر.
    public List<String> getAllowedCategories() {
        return FIXED_CATEGORIES;
    }

    // الخدمة بتلف على الـ DAO بعد ما تتحقق.
    private final MedicineDAO medicineDAO = new MedicineDAO();

    // قراءة الأدوية: تمرير مباشر للـ DAO.
    public List<Medicine> getMedicines(String query, String category, String status) throws SQLException {
        return medicineDAO.getMedicines(query, category, status);
    }

    // حفظ دواء (جديد أو تعديل): التحقق من الاسم والتصنيف والسعر وحد الطلب،
    // وبعدين فحص تكرار الباركود (مع استثناء الدواء نفسه لو تعديل)، وأخيرًا الإضافة أو التعديل.
    public void saveMedicine(Medicine medicine, boolean isNew) throws Exception {
        if (medicine.getMedicineName() == null || medicine.getMedicineName().trim().isBlank()) {
            throw new IllegalArgumentException("Medicine name is required.");
        }
        if (medicine.getCategory() == null || medicine.getCategory().isBlank()) {
            throw new IllegalArgumentException("Category selection is required.");
        }
        if (medicine.getSalePricePiasters() < 0) {
            throw new IllegalArgumentException("Sale price cannot be negative.");
        }
        if (medicine.getReorderLevel() < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }

        String barcode = medicine.getBarcode();
        if (barcode != null && !barcode.isBlank()) {
            barcode = barcode.trim();
            Integer excludeId = isNew ? null : medicine.getMedicineId();
            if (!medicineDAO.isBarcodeUnique(barcode, excludeId)) {
                throw new IllegalArgumentException("Barcode '" + barcode + "' is already registered to another medicine.");
            }
        }

        if (isNew) {
            medicineDAO.insertMedicine(medicine);
        } else {
            medicineDAO.updateMedicine(medicine);
        }
    }

    // تفعيل/تعطيل دواء.
    public void toggleStatus(int medicineId, boolean newActive) throws SQLException {
        medicineDAO.setStatus(medicineId, newActive);
    }

    public List<Medicine> getActiveSellableMedicines() throws SQLException {
        return medicineDAO.getActiveSellableMedicines();
    }
}
