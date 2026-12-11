// ReportDAO.java — المسؤول: عبدالله أحمد عبدالمنعم الشامي (الجزء 3: لوحة التحكم)
//
// كل استعلامات الأرقام اللي بتظهر في لوحة التحكم. مفيش هنا أي تعديل بيانات — قراءة بس.
// الملف فيه 3 كلاسات صغيرة جوه (static nested classes) بتشيل النتائج:
//   DashboardKPIs : الأرقام الأربعة اللي فوق.
//   BatchAlert    : تنبيه تشغيلة (اسم الدواء، التشغيلة، الصلاحية، المتبقي، الحالة).
//   LowStockItem  : دواء ناقص (الاسم، الرصيد الصالح، حد إعادة الطلب).
// ليه كلاسات مش جدول في الداتا بيز؟ لأنها حوامل نتائج للتقارير، مش كيانات ليها جدول.
// أسئلة متوقعة: ليه كلاسات مساعدة؟ إيه معنى COALESCE وSUM وsubstr؟ إزاي الرصيد الصالح بيتحسب؟

package com.pharmacy.dao;

import com.pharmacy.database.Database;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportDAO {

    // حامل نتيجة: 4 قيم بس. الحقول final والقراءة بجيت — يعني الكائن ميتغيرش بعد إنشائه.
    public static class DashboardKPIs {
        private final int totalMedicines;
        private final int totalSellableStock;
        private final BigDecimal todaySalesEgp;
        private final int lowStockCount;

        public DashboardKPIs(int totalMedicines, int totalSellableStock, BigDecimal todaySalesEgp, int lowStockCount) {
            this.totalMedicines = totalMedicines;
            this.totalSellableStock = totalSellableStock;
            this.todaySalesEgp = todaySalesEgp;
            this.lowStockCount = lowStockCount;
        }

        public int totalMedicines() { return totalMedicines; }
        public int totalSellableStock() { return totalSellableStock; }
        public BigDecimal todaySalesEgp() { return todaySalesEgp; }
        public int lowStockCount() { return lowStockCount; }
    }

    // حامل نتيجة لسطر تنبيه صلاحية واحد.
    public static class BatchAlert {
        private final String medicineName;
        private final String batchNumber;
        private final String expiryDate;
        private final int remainingQuantity;
        private final String status;

        public BatchAlert(String medicineName, String batchNumber, String expiryDate, int remainingQuantity, String status) {
            this.medicineName = medicineName;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.remainingQuantity = remainingQuantity;
            this.status = status;
        }

        public String medicineName() { return medicineName; }
        public String batchNumber() { return batchNumber; }
        public String expiryDate() { return expiryDate; }
        public int remainingQuantity() { return remainingQuantity; }
        public String status() { return status; }
    }

    // حامل نتيجة لسطر نقص مخزون واحد.
    public static class LowStockItem {
        private final String medicineName;
        private final int sellableStock;
        private final int reorderLevel;

        public LowStockItem(String medicineName, int sellableStock, int reorderLevel) {
            this.medicineName = medicineName;
            this.sellableStock = sellableStock;
            this.reorderLevel = reorderLevel;
        }

        public String medicineName() { return medicineName; }
        public int sellableStock() { return sellableStock; }
        public int reorderLevel() { return reorderLevel; }
    }

    // أهم دالة في الملف: بتفتح اتصال واحد وتنفّذ 4 استعلامات وترجع الأرقام الأربعة:
    //  1) عدد الأدوية النشطة.
    //  2) مجموع الرصيد الصالح للبيع (مجموع quantity_remaining للتشغيلات غير المنتهية).
    //  3) مبيعات النهاردة (مجموع total_amount_piasters لليوم).
    //  4) عدد الأدوية اللي وصلت لحد إعادة الطلب.
    public DashboardKPIs getDashboardKPIs() throws SQLException {
        String today = LocalDate.now().toString();
        int totalMedicines = 0;
        int totalSellableStock = 0;
        long todaySalesPiasters = 0;
        int lowStockCount = 0;

        try (Connection conn = Database.getConnection()) {
            // الرقم الأول: عدد الأصناف النشطة بس (is_active = 1).
            try (Statement s = conn.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM medicines WHERE is_active = 1;")) {
                if (rs.next()) totalMedicines = rs.getInt(1);
            }

            // الرقم الثاني: الرصيد الصالح للبيع. مش عمود في جدول الأدوية —
            // بيتحسب بجمع quantity_remaining من التشغيلات اللي لسه صلاحيتها سارية.
            // COALESCE معناها: لو مفيش صفوف (NULL) رجّع 0 بدل NULL.
            try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COALESCE(SUM(pi.quantity_remaining), 0)
                FROM purchase_items pi
                JOIN medicines m ON pi.medicine_id = m.medicine_id
                WHERE m.is_active = 1
                  AND pi.expiry_date >= ?
                  AND pi.quantity_remaining > 0;
            """)) {
                ps.setString(1, today);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) totalSellableStock = rs.getInt(1);
                }
            }

            // الرقم الثالث: مبيعات النهاردة. substr بترجع أول 10 حروف من التاريخ (yyyy-MM-dd)
            // عشان نقارن بالتاريخ بس ونستغنى عن الساعة لو موجودة.
            try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COALESCE(SUM(total_amount_piasters), 0)
                FROM sales
                WHERE substr(sale_date, 1, 10) = ?;
            """)) {
                ps.setString(1, today);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) todaySalesPiasters = rs.getLong(1);
                }
            }

            // الرقم الرابع: عدد النواقص. المنطق: حد إعادة الطلب أكبر من أو يساوي الرصيد الحالي.
            // لاحظ إن الاستعلام الفرعي (Subquery) بيتكرر مرتين — مرة للحساب ومرة للعرض.
            try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COUNT(*)
                FROM medicines m
                WHERE m.is_active = 1
                  AND m.reorder_level >= COALESCE((
                      SELECT SUM(pi.quantity_remaining)
                      FROM purchase_items pi
                      WHERE pi.medicine_id = m.medicine_id
                        AND pi.expiry_date >= ?
                        AND pi.quantity_remaining > 0
                  ), 0);
            """)) {
                ps.setString(1, today);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) lowStockCount = rs.getInt(1);
                }
            }
        }

        // تجميع النتيجة في كائن واحد. السعر بيتحول من قروش لجنيه بالقسمة على 100
        // (BigDecimal.valueOf(piasters, 2) يعني رقمين عشريين).
        return new DashboardKPIs(
            totalMedicines,
            totalSellableStock,
            BigDecimal.valueOf(todaySalesPiasters, 2),
            lowStockCount
        );
    }

    // جدول النواقص: نفس منطق الرقم الرابع لكن بيرجع صفوف مفصّلة، مرتبة بالأقل رصيدًا.
    public List<LowStockItem> getLowStockMedicines() throws SQLException {
        List<LowStockItem> list = new ArrayList<>();
        String today = LocalDate.now().toString();

        String sql = """
            SELECT m.medicine_name, m.reorder_level,
                   COALESCE((
                       SELECT SUM(pi.quantity_remaining)
                       FROM purchase_items pi
                       WHERE pi.medicine_id = m.medicine_id
                         AND pi.expiry_date >= ?
                         AND pi.quantity_remaining > 0
                   ), 0) AS stock
            FROM medicines m
            WHERE m.is_active = 1
              AND m.reorder_level >= COALESCE((
                  SELECT SUM(pi.quantity_remaining)
                  FROM purchase_items pi
                  WHERE pi.medicine_id = m.medicine_id
                    AND pi.expiry_date >= ?
                    AND pi.quantity_remaining > 0
              ), 0)
            ORDER BY stock ASC;
        """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, today);
            ps.setString(2, today);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new LowStockItem(
                        rs.getString("medicine_name"),
                        rs.getInt("stock"),
                        rs.getInt("reorder_level")
                    ));
                }
            }
        }
        return list;
    }

    // رادار الصلاحية: بيجيب التشغيلات اللي فيها رصيد وتاريخ انتهائها قبل (النهاردة + عدد الأيام).
    // الحالة بتتحسب في الجافا: لو التاريخ قبل النهاردة يبقى EXPIRED، وإلا EXPIRING_SOON.
    public List<BatchAlert> getExpirationAlerts(int maxDaysAhead) throws SQLException {
        List<BatchAlert> list = new ArrayList<>();
        String today = LocalDate.now().toString();
        String limitDate = LocalDate.now().plusDays(maxDaysAhead).toString();

        String sql = """
            SELECT m.medicine_name, pi.batch_number, pi.expiry_date, pi.quantity_remaining
            FROM purchase_items pi
            JOIN medicines m ON pi.medicine_id = m.medicine_id
            WHERE pi.quantity_remaining > 0
              AND pi.expiry_date <= ?
            ORDER BY pi.expiry_date ASC;
        """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, limitDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String exp = rs.getString("expiry_date");
                    String status = exp.compareTo(today) < 0 ? "EXPIRED" : "EXPIRING_SOON";
                    list.add(new BatchAlert(
                        rs.getString("medicine_name"),
                        rs.getString("batch_number"),
                        exp,
                        rs.getInt("quantity_remaining"),
                        status
                    ));
                }
            }
        }
        return list;
    }

    // الرسم البياني: بنجهّز خريطة فيها آخر 7 أيام كلها بصفر الأول (LinkedHashMap بيحافظ على الترتيب)،
    // وبعدين نملأ الأيام اللي فيها مبيعات. كده الأيام الفاضية تظهر بصفر مش ناقصة من الرسم.
    public Map<String, BigDecimal> getLast7DaysSalesChartData() throws SQLException {
        Map<String, BigDecimal> chartMap = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        // بنجهّز السبعة أيام بصفر الأول، عشان اليوم اللي مفيهوش بيع يظهر صفر بدل ما يختفي من الرسم.
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            chartMap.put(d.toString(), BigDecimal.ZERO);
        }

        String sql = """
            SELECT substr(sale_date, 1, 10) as sdate, SUM(total_amount_piasters) as daily_total
            FROM sales
            WHERE substr(sale_date, 1, 10) >= ?
            GROUP BY substr(sale_date, 1, 10)
            ORDER BY sdate ASC;
        """;

        String sevenDaysAgo = today.minusDays(6).toString();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sevenDaysAgo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String d = rs.getString("sdate");
                    long piasters = rs.getLong("daily_total");
                    if (chartMap.containsKey(d)) {
                        chartMap.put(d, BigDecimal.valueOf(piasters, 2));
                    }
                }
            }
        }
        return chartMap;
    }
}
