package com.pharmacy.dao;
// الملف ده في باكيدج dao، يعني الطبقة اللي بتكتب وتقرا في الداتابيز، والـ Service هي اللي بتنادي عليها.

import com.pharmacy.database.Database;
// بنحتاج Database عشان ناخد منها اتصال جاهز، وفيه الـ foreign keys شغالة.
import com.pharmacy.model.CartItem;
// CartItem هو البند اللي في سلة الكاشير: دواء وكمية وسعر.
import com.pharmacy.model.Sale;
// Sale هو رأس الفاتورة اللي هيتحفظ في جدول sales.
import com.pharmacy.model.SaleItem;
// SaleItem هو بند البيع اللي هيتحفظ في sale_items، ومربوط بتشغيلة معينة.

import java.sql.*;
// النجمة بتجيب كل حاجات الداتابيز مرة واحدة: Connection و PreparedStatement و ResultSet و SQLException.
import java.time.LocalDate;
// LocalDate بنجيب بيها تاريخ النهاردة، وده اللي بنقارن بيه الصلاحية.
import java.util.ArrayList;
// ArrayList عشان نبني بيها لستة التشغيلات ولستة الفواتير.
import java.util.List;
// List هو النوع العام اللي بنرجع بيه اللستات.

public class SalesDAO {
// كلاس SalesDAO فيه الـ FEFO وتنفيذ البيع، ومفيش فيه أي كود واجهة ولا أزرار.

    // الميثود الرئيسية: بتنفذ البيع كله أو مفيش حاجة خالص، ودي أهم ميثود في المشروع كله.
    /**
     * Executes a complete sale transaction with FEFO batch allocation.
     * All operations occur in ONE atomic database transaction.
     */
    public boolean processSale(Sale sale, List<CartItem> cart) throws SQLException {
    // بترجع true لو البيع نجح، وبترمي SQLException لو فشلت بعد ما تعمل rollback.
    // لو الدكتور سأل: ليه throws SQLException؟ عشان اللي بينده هو اللي يقرر يعرض إيه للكاشير، والـ DAO ما يعرفش حاجة عن الشاشات.
        String today = LocalDate.now().toString();
        // تاريخ النهاردة كنص بالشكل سنة-شهر-يوم، وهو اللي بنقارن بيه الصلاحية في كل استعلام تحت.

        // استعلام إدخال رأس الفاتورة. سطر سطر:
        //   INSERT INTO sales ← بنحط صف جديد في جدول الفواتير.
        //   (sale_date, total_amount_piasters, payment_method) ← التاريخ والإجمالي بالقروش وطريقة الدفع.
        //   VALUES (?, ?, ?) ← التلاتة دول بنبعتهم من الكود، والعلامة ? بتتحول لقيمة آمنة وما بتفتحش باب لـ SQL Injection.
        String insertSaleSql = """
            INSERT INTO sales (sale_date, total_amount_piasters, payment_method)
            VALUES (?, ?, ?);
        """;

        // استعلام الـ FEFO نفسه، وده أهم استعلام في المشروع. سطر سطر:
        //   SELECT purchase_item_id, quantity_remaining, expiry_date ← بنجيب رقم التشغيلة والرصيد المتبقي وتاريخ الصلاحية.
        //   FROM purchase_items ← من جدول التشغيلات، وكل صف فيه تشغيلة واحدة.
        //   WHERE medicine_id = ? ← للدواء اللي بنبيعه بس.
        //   AND quantity_remaining > 0 ← التشغيلات اللي فيها رصيد فعلاً، اللي خلصت ما بتظهرش.
        //   AND expiry_date >= ? ← اللي صلاحيتها لسه سارية، يعني تاريخها النهاردة أو بعده.
        //   ORDER BY expiry_date ASC, purchase_item_id ASC ← الأقرب انتهاءً الأول، وده قلب الـ FEFO.
        // لو الدكتور سأل: فين الـ FEFO في الكود؟ في سطر ORDER BY expiry_date ASC جوه الاستعلام ده، وكله بيخصم من أول صف في الترتيب.
        String findBatchesSql = """
            SELECT purchase_item_id, quantity_remaining, expiry_date
            FROM purchase_items
            WHERE medicine_id = ?
              AND quantity_remaining > 0
              AND expiry_date >= ?
            ORDER BY expiry_date ASC, purchase_item_id ASC;
        """;

        // استعلام الخصم المحمي، وده اللي بيمنع الرصيد يبقى سالب. سطر سطر:
        //   UPDATE purchase_items ← بنعدل صف التشغيلة.
        //   SET quantity_remaining = quantity_remaining - ? ← بننقص الكمية اللي هناخدها.
        //   WHERE purchase_item_id = ? ← على التشغيلة المحددة بس.
        //   AND quantity_remaining >= ? ← الخصم ينجح بس لو الرصيد لسه كافي.
        //   AND expiry_date >= ? ← ولسه صالح، فحتى لو حصل تغيير بين القراءة والكتابة ما ينفعش يخرج.
        // لو الدكتور سأل: ليه الشرط على الرصيد جوه الـ UPDATE مش في الكود بس؟ عشان الشرط يبقى جزء من العملية نفسها في الداتابيز، فمافيش لحظة بين القراءة والكتابة حد يقدر يخصم فيها قبلك.
        String guardedDeductionSql = """
            UPDATE purchase_items
            SET quantity_remaining = quantity_remaining - ?
            WHERE purchase_item_id = ?
              AND quantity_remaining >= ?
              AND expiry_date >= ?;
        """;

        // استعلام تسجيل بند البيع. سطر سطر:
        //   INSERT INTO sale_items ← صف جديد في بنود البيع.
        //   (sale_id, purchase_item_id, quantity, unit_price_piasters, line_total_piasters) ← الفاتورة والتشغيلة والكمية وسعر الوحدة وإجمالي البند.
        // لو الدكتور سأل: ليه بنسجل purchase_item_id في البند؟ عشان نعرف كل علبة خرجت من أنهي تشغيلة، ودي اللي بتخلي التتبع ممكن.
        String insertSaleItemSql = """
            INSERT INTO sale_items (sale_id, purchase_item_id, quantity, unit_price_piasters, line_total_piasters)
            VALUES (?, ?, ?, ?, ?);
        """;

        Connection conn = null;
        // بنعرف الاتصال بره الـ try عشان نقدر نستخدمه في الـ catch والـ finally.
        try {
        // من هنا لآخر الميثود كل حاجة جوه try واحدة، فأي غلط بيروح للـ catch.
            conn = Database.getConnection();
            // بنفتح اتصال جديد من Database، والـ foreign keys شغالة عليه.
            conn.setAutoCommit(false); // Atomic Transaction
            // بنقفل الحفظ التلقائي، يعني من اللحظة دي مفيش حاجة بتتحفظ فعليًا غير لما نقول commit.
            // لو الدكتور سأل: ليه setAutoCommit(false)؟ عشان البيع كله معاملة واحدة: يا الفاتورة وخصم المخزون يتحفظوا مع بعض، يا مفيش حاجة خالص.

            // الخطوة الأولى: إدخال رأس الفاتورة وأخذ الرقم اللي الداتابيز ولّدته.
            // 1. Insert Sales Header
            int saleId;
            // المتغير ده هيشيل رقم الفاتورة الجديد، وعشان كده معرفينه بره الـ try بتاعت الـ PreparedStatement.
            try (PreparedStatement ps = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
            // بنحضر الاستعلام وبنقوله رجّعلي المفاتيح اللي الداتابيز ولّدتها، ودي طريقة نعرف بيها رقم الفاتورة الجديد.
                ps.setString(1, sale.getSaleDate());
                // التاريخ: بنحط قيمة مكان أول علامة استفهام.
                ps.setLong(2, sale.getTotalAmountPiasters());
                // الإجمالي بالقروش: بنحط قيمة مكان تاني علامة استفهام.
                ps.setString(3, sale.getPaymentMethod());
                // طريقة الدفع: كاش أو كارت، بنحطها مكان تالت علامة استفهام.
                ps.executeUpdate();
                // بننفذ الإدخال. لسه ما اتحفظش في الداتابيز فعليًا لأن الـ commit لسه ما جاش.

                try (ResultSet rs = ps.getGeneratedKeys()) {
                // بنجيب المفاتيح اللي اتولدت من الإدخال اللي فوق.
                    if (rs.next()) {
                    // لو فيه مفتاح، يعني الفاتورة اتسجلت وليها رقم.
                        saleId = rs.getInt(1);
                        // بنقرا الرقم من العمود الأول ونحطه في المتغير.
                        sale.setSaleId(saleId);
                        // وبنحطه كمان في كائن الفاتورة نفسه، عشان اللي بينده يقدر يعرض رقم الفاتورة للكاشير.
                    } else {
                    // لو مفيش مفتاح رجع، يبقى حاجة غلط، وبنوقف بدل ما نكمل بفاتورة من غير رقم.
                        throw new SQLException("Failed to generate sales ID.");
                        // بنرمي Exception، والـ catch اللي تحت هي اللي هتعمل rollback.
                    }
                }
            }

            // الخطوة التانية: بنلف على كل دواء في السلة وبننفذ عليه الـ FEFO، كله جوه نفس المعاملة.
            // 2. Process each cart item through FEFO
            for (CartItem cartItem : cart) {
            // اللوب على بنود السلة، وكل بند بيتعامل معاه لوحده بس جوه نفس المعاملة.
                int requiredQty = cartItem.getQuantity();
                // الكمية اللي العميل طالبها من الدواء ده.
                int medicineId = cartItem.getMedicine().getMedicineId();
                // رقم الدواء، وبناخده من كائن الدواء اللي جوه البند.
                long unitPrice = cartItem.getUnitPricePiasters();
                // سعر الوحدة بالقروش، و long عشان الأرقام الكبيرة ما تفيضش.

                // هنا بنجيب التشغيلات الصالحة مرتبة بالأقرب انتهاءً، وده تنفيذ الـ FEFO.
                // Fetch unexpired batches ordered by earliest expiry date (FEFO)
                List<BatchCandidate> batches = new ArrayList<>();
                // لستة فاضية هنجمع فيها التشغيلات اللي رجعت من الاستعلام.
                try (PreparedStatement psBatch = conn.prepareStatement(findBatchesSql)) {
                // بنحضر استعلام الـ FEFO على نفس الاتصال، عشان يبقى جوه نفس المعاملة.
                    psBatch.setInt(1, medicineId);
                    // بنحط رقم الدواء مكان أول علامة استفهام.
                    psBatch.setString(2, today);
                    // وبنحط تاريخ النهاردة مكان تاني علامة استفهام، وهو اللي بيمنع التشغيلات المنتهية.
                    try (ResultSet rs = psBatch.executeQuery()) {
                    // بننفذ الاستعلام وبنلف على النتيجة.
                        while (rs.next()) {
                        // كل ما فيه صف جديد في النتيجة، يعني فيه تشغيلة صالحة فيها رصيد.
                            // بنبني كائن التشغيلة: رقمها والرصيد المتبقي وتاريخ الصلاحية، وبنضيفه للستة.
                            batches.add(new BatchCandidate(
                                rs.getInt("purchase_item_id"),
                                rs.getInt("quantity_remaining"),
                                rs.getString("expiry_date")
                            ));
                        }
                    }
                }

                // Verify sufficient unexpired stock
                int totalAvailable = batches.stream().mapToInt(b -> b.qtyRemaining).sum();
                // بنجمع الرصيد المتاح من كل التشغيلات الصالحة، و stream بيلف على اللستة ويجمع الكميات.
                if (totalAvailable < requiredQty) {
                // لو مجموع المتاح أقل من المطلوب، يبقى ما نكملش خالص.
                    throw new SQLException("Insufficient unexpired stock for medicine: " + cartItem.getMedicineName() 
                    // بنرمي Exception فيها اسم الدواء والمطلوب والمتاح، والرسالة دي بتوصل للكاشير.
                        + ". Requested: " + requiredQty + ", Available: " + totalAvailable);
                }

                // هنا الخصم الفعلي: بنلف على التشغيلات بترتيب الـ FEFO ونخصم من كل واحدة لحد ما الكمية تكمل.
                // Deduct from batches using FEFO order
                int remainingToDeduct = requiredQty;
                // ده الرصيد اللي لسه محتاجين نخصمه، وبيقل كل ما نخصم من تشغيلة.
                for (BatchCandidate batch : batches) {
                // اللوب على التشغيلات بالترتيب اللي جاي من الاستعلام، يعني الأقرب انتهاءً الأول.
                    if (remainingToDeduct <= 0) break;
                    // لو خلصنا الكمية المطلوبة، بنخرج من اللوب بدل ما نلف على الباقي.

                    int takeQty = Math.min(remainingToDeduct, batch.qtyRemaining);
                    // بناخد الأقل من الاتنين: إما اللي لسه محتاجينه، أو اللي فاضل في التشغيلة.
                    // لو الدكتور سأل: إزاي بند واحد بيتقسم على أكتر من تشغيلة؟ هنا بالظبط: بناخد اللي في التشغيلة الأول، والباقي بنكمل بيه على اللي بعدها، وبنكتب بند بيع لكل جزء.

                    // الخصم المحمي: التحديث بينجح بس لو الرصيد لسه كافي والتشغيلة لسه صالحة.
                    // Execute Guarded Stock Deduction
                    try (PreparedStatement psDeduct = conn.prepareStatement(guardedDeductionSql)) {
                    // بنحضر استعلام الخصم على نفس الاتصال، يعني جوه نفس المعاملة.
                        psDeduct.setInt(1, takeQty);
                        // الكمية اللي هنخصمها، مكان أول علامة استفهام.
                        psDeduct.setInt(2, batch.purchaseItemId);
                        // رقم التشغيلة، مكان تاني علامة استفهام.
                        psDeduct.setInt(3, takeQty);
                        // نفس الكمية تاني، لأن الشرط quantity_remaining >= ? محتاج نفس القيمة.
                        // لو الدكتور سأل: ليه الكمية متكررة مرتين؟ مرة للخصم ومرة للشرط اللي بيتأكد إن الرصيد كافي.
                        psDeduct.setString(4, today);
                        // تاريخ النهاردة كمان مرة، للشرط اللي بيتأكد إن التشغيلة لسه صالحة.

                        int affectedRows = psDeduct.executeUpdate();
                        // بننفذ الخصم وبنجيب عدد الصفوف اللي اتأثرت.
                        if (affectedRows != 1) {
                        // لو عدد الصفوف مش واحد بالظبط، يبقى الخصم ما حصلش صح، وبنوقف على طول.
                        // لو الدكتور سأل: إيه اللي يخلي عدد الصفوف يبقى صفر؟ لو حد تاني خصم من نفس التشغيلة في نفس اللحظة والرصيد بقى أقل، أو التشغيلة انتهت. ساعتها بنرمي Exception والبيع كله بيترجع.
                            throw new SQLException("Concurrency stock check failed for batch ID: " + batch.purchaseItemId 
                            // بنرمي Exception فيها رقم التشغيلة، والرسالة بتقول إن البيع هيتلغى.
                                + " (affected rows != 1). Sale rolled back.");
                        }
                    }

                    // بنكتب بند البيع، ومربوط بالتشغيلة اللي خصمنا منها بالظبط.
                    // Insert Sale Item record linking to this specific batch
                    long lineTotal = Math.multiplyExact(unitPrice, (long) takeQty);
                    // إجمالي البند = سعر الوحدة × الكمية، و Math.multiplyExact بترمي Exception لو الرقم كبر أوي بدل ما ترجع رقم غلط.
                    // لو الدكتور سأل: ليه multiplyExact؟ عشان لو الناتج تعدى حدود long الضرب العادي بيلف ويرجع رقم سالب غلط، دي بترمي Exception بدل الغلط الصامت.
                    try (PreparedStatement psSaleItem = conn.prepareStatement(insertSaleItemSql)) {
                    // بنحضر استعلام بند البيع على نفس الاتصال.
                        psSaleItem.setInt(1, saleId);
                        // رقم الفاتورة اللي أخدناه في الأول.
                        psSaleItem.setInt(2, batch.purchaseItemId);
                        // رقم التشغيلة اللي خصمنا منها.
                        psSaleItem.setInt(3, takeQty);
                        // الكمية اللي اتخصمت من التشغيلة دي بالتحديد.
                        psSaleItem.setLong(4, unitPrice);
                        // سعر الوحدة وقت البيع.
                        psSaleItem.setLong(5, lineTotal);
                        // إجمالي البند.
                        psSaleItem.executeUpdate();
                        // بننفذ الإدخال.
                    }

                    remainingToDeduct -= takeQty;
                    // بننقص من اللي لسه محتاجينه بنفس الكمية اللي اتخصمت، عشان اللوب يعرف يكمل ولا وقف.
                }

                if (remainingToDeduct > 0) {
                // بعد اللوب: لو لسه فيه كمية ما اتنفذتش، يبقى التوزيع فشل وبنوقف.
                    throw new SQLException("FEFO deduction allocation failed for medicine: " + cartItem.getMedicineName());
                    // بنرمي Exception باسم الدواء، والبيع كله هيتلغى.
                }
            }

            conn.commit();
            // لو وصلنا هنا يبقى كل حاجة نجحت، فبنحفظ كل التغييرات مرة واحدة.
            // لو الدكتور سأل: إيه اللي بيحصل عند الـ commit؟ الداتابيز بتكتب الفاتورة والبنود وخصم المخزون مع بعض كوحدة واحدة، ودي لحظة الحقيقة.
            return true;
            // بنرجع true، يعني البيع تم.

        } catch (SQLException e) {
        // أي غلط في أي خطوة فوق بيوصل هنا.
            if (conn != null) {
            // لو الاتصال اتفتح فعلاً، يبقى لازم نلغي كل اللي عملناه.
                try {
                // بنحاول نلغي، ولو الإلغاء نفسه فشل ما نوقعش البرنامج.
                    conn.rollback();
                    // rollback بيرجع الداتابيز لحالتها قبل المعاملة: مفيش فاتورة ومفيش خصم.
                    // لو الدكتور سأل: إيه اللي يحصل لو الكهربا قطعت في نص البيع؟ المعاملة ما بتتحفظش غير بالـ commit، فلو الاتصال اتقطع الداتابيز بترجع لآخر حالة محفوظة، يعني مفيش فاتورة من غير خصم ولا خصم من غير فاتورة.
                } catch (SQLException ex) {
                // لو الـ rollback نفسه فشل، بنمسك الغلط بتاعه لوحده.
                    ex.printStackTrace();
                    // بنطبع تفاصيل غلط الـ rollback للمتابعة.
                }
            }
            throw e;
            // وبعد ما نلغي، بنرمي الغلط الأصلي للي بينده، عشان يعرف إن البيع فشل.
            // لو الدكتور سأل: ليه بنرمي الغلط بعد الـ rollback؟ عشان الشاشة تقدر تقول للكاشير إن البيع ما تمش، وما تبقاش العملية فشلت في صمت.
        } finally {
        // الـ finally بيتنفذ في كل الحالات، نجح البيع أو فشل.
            if (conn != null) {
            // لو فيه اتصال مفتوح، لازم نقفله عشان ما نسرّبش اتصالات.
                try {
                // بنحاول نقفل بأمان، ولو القفل فشل ما نوقعش البرنامج.
                    conn.setAutoCommit(true);
                    // بنرجّع الحفظ التلقائي زي ما كان، قبل ما نقفل الاتصال.
                    conn.close();
                    // وبنقفل الاتصال نفسه.
                } catch (SQLException ex) {
                // لو القفل فشل بنمسك الغلط بتاعه لوحده.
                    ex.printStackTrace();
                    // بنطبع تفاصيل غلط القفل للمتابعة.
                }
            }
        }
    }

    // الميثود دي بترجع فواتير البيع في فترة، وهي اللي تقرير المبيعات بيستخدمها.
    public List<Sale> getSalesHistory(String startDate, String endDate) throws SQLException {
        List<Sale> list = new ArrayList<>();
        // لستة فاضية هنجمع فيها الفواتير.
        // بنبني الاستعلام على أجزاء، عشان نقدر نضيف شرط التاريخ بس لو المستخدم كتبه.
        // أول جزء من الاستعلام: بنجيب أعمدة الفاتورة كلها من جدول sales.
        //   WHERE 1=1 ← حيلة معروفة: شرط دايمًا صح، عشان نقدر نضيف بعده AND من غير ما نسأل هل ده أول شرط ولا لأ.
        StringBuilder sql = new StringBuilder("""
            SELECT sale_id, sale_date, total_amount_piasters, payment_method
            FROM sales
            WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();
        // لستة الباراميترات بنفس ترتيب ما هنضيفهم في الاستعلام.
        if (startDate != null && !startDate.isBlank()) {
        // لو المستخدم كتب تاريخ بداية، بنضيف شرط أكبر من أو يساوي.
            sql.append(" AND sale_date >= ?");
            // بنضيف شرط البداية على الاستعلام.
            params.add(startDate);
            // وبنحفظ التاريخ في اللستة عشان نربطه بعدين.
        }
        if (endDate != null && !endDate.isBlank()) {
        // ولو كتب تاريخ نهاية، بنضيف شرط أصغر من أو يساوي.
            sql.append(" AND sale_date <= ?");
            // بنضيف شرط النهاية.
            params.add(endDate);
            // وبنحفظ تاريخ النهاية.
        }
        sql.append(" ORDER BY sale_id DESC;");
        // بنقفل الاستعلام بترتيب تنازلي برقم الفاتورة، يعني الأحدث الأول.

        try (Connection conn = Database.getConnection();
        // بنفتح اتصال وبنحضر الاستعلام النهائي بعد ما اتجمع.
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
             // بنحول الـ StringBuilder لنص ونحضره.
            for (int i = 0; i < params.size(); i++) {
            // بنلف على الباراميترات بالترتيب.
                ps.setObject(i + 1, params.get(i));
                // بنحط كل باراميتر في مكانه، وترقيم الباراميترات في JDBC يبدأ من 1 مش من صفر.
            }
            try (ResultSet rs = ps.executeQuery()) {
            // بننفذ الاستعلام وبنلف على النتيجة.
                while (rs.next()) {
                // كل صف في النتيجة هو فاتورة.
                    // بنبني كائن الفاتورة من الأعمدة: الرقم والتاريخ والإجمالي وطريقة الدفع.
                    list.add(new Sale(
                        rs.getInt("sale_id"),
                        rs.getString("sale_date"),
                        rs.getLong("total_amount_piasters"),
                        rs.getString("payment_method")
                    ));
                }
            }
        }
        return list;
        // بنرجع اللستة، ولو مفيش نتائج بترجع فاضية مش null.
    }

    // الميثود دي بترجع بنود فاتورة معينة، وبتستخدمها شاشة عرض الفاتورة.
    public List<SaleItem> getSaleDetails(int saleId) throws SQLException {
        List<SaleItem> list = new ArrayList<>();
        // لستة فاضية للبنود.
        // استعلام بنود الفاتورة. سطر سطر:
        //   SELECT ← بنجيب بيانات البند ومعاه اسم الدواء ورقم التشغيلة من الجداول التانية.
        //   FROM sale_items si ← الجدول الأساسي هو بنود البيع، و si اختصار ليه.
        //   JOIN purchase_items pi ON si.purchase_item_id = pi.purchase_item_id ← بنوصل البند بالتشغيلة اللي اتصرف منها.
        //   JOIN medicines m ON pi.medicine_id = m.medicine_id ← وبنوصل التشغيلة بالدواء عشان نجيب اسمه.
        //   WHERE si.sale_id = ? ← لفاتورة واحدة بس.
        //   ORDER BY si.sale_item_id ASC ← بترتيب الإدخال.
        // لو الدكتور سأل: إيه فايدة الـ JOIN هنا؟ إننا بنجيب اسم الدواء ورقم التشغيلة من غير ما نخزنهم مكررين في جدول البيع، وده تجنب للتكرار.
        String sql = """
            SELECT si.sale_item_id, si.sale_id, si.purchase_item_id, m.medicine_name, pi.batch_number,
                   si.quantity, si.unit_price_piasters, si.line_total_piasters
            FROM sale_items si
            JOIN purchase_items pi ON si.purchase_item_id = pi.purchase_item_id
            JOIN medicines m ON pi.medicine_id = m.medicine_id
            WHERE si.sale_id = ?
            ORDER BY si.sale_item_id ASC;
        """;

        try (Connection conn = Database.getConnection();
        // بنفتح اتصال وبنحضر الاستعلام في نفس السطر.
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            // بنحط رقم الفاتورة اللي عايزين بنودها.
            try (ResultSet rs = ps.executeQuery()) {
            // بننفذ وبنلف على النتيجة.
                while (rs.next()) {
                // كل صف هو بند.
                    // بنبني كائن البند من الأعمدة الأساسية، وبعدين بنكمل عليه اسم الدواء ورقم التشغيلة.
                    SaleItem item = new SaleItem(
                        rs.getInt("sale_item_id"),
                        rs.getInt("sale_id"),
                        rs.getInt("purchase_item_id"),
                        rs.getInt("quantity"),
                        rs.getLong("unit_price_piasters"),
                        rs.getLong("line_total_piasters")
                    );
                    item.setMedicineName(rs.getString("medicine_name"));
                    // بنحط اسم الدواء اللي جانا من الـ JOIN.
                    item.setBatchNumber(rs.getString("batch_number"));
                    // بنحط رقم التشغيلة اللي جانا من الـ JOIN.
                    list.add(item);
                    // بنضيف البند للستة.
                }
            }
        }
        return list;
        // بنرجع اللستة، ولو الفاتورة ملهاش بنود بترجع فاضية.
    }

    // كلاس صغير جوه الكلاس ده، وظيفته يشيل بيانات تشغيلة واحدة أثناء المعالجة.
    private static class BatchCandidate {
        int purchaseItemId;
        // رقم التشغيلة في جدول purchase_items.
        int qtyRemaining;
        // الرصيد المتبقي فيها.
        String expiryDate;
        // تاريخ صلاحيتها.

        BatchCandidate(int id, int qty, String exp) {
        // الكونستراكتور بياخد التلاتة ويحطهم في الكائن.
            this.purchaseItemId = id;
            // تخزين رقم التشغيلة.
            this.qtyRemaining = qty;
            // تخزين الرصيد المتبقي.
            this.expiryDate = exp;
            // تخزين تاريخ الصلاحية.
        }
    }
    // قفل الكلاس الداخلي.
}
