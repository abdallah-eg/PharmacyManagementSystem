package com.pharmacy.database;
// الملف ده جوه باكيدج database، وده معناه إنه الطبقة اللي كل الشاشات بتاخد منها الاتصال بالداتابيز.

import java.io.File;
// File بنستخدمه عشان نبني مسار الفولدر ومسار ملف الداتابيز.
import java.sql.Connection;
// Connection هو الخط المفتوح مع الداتابيز، وأي استعلام في البرنامج بيمشي عليه.
import java.sql.DriverManager;
// DriverManager هو اللي بيفتح الاتصال، وبنقوله نوع الداتابيز (هنا SQLite).
import java.sql.SQLException;
// SQLException أي غلط في الداتابيز بيطلع منه، وعشان كده الميثودز بتوقّعه في وش اللي بينده.
import java.sql.Statement;
// Statement بننفذ بيه جملة SQL جاهزة ملهاش باراميترات زي CREATE و PRAGMA.

public class Database {
// كلاس Database كله ميثودز static، يعني مش بنعمل منه new؛ بننده Database.getConnection() على طول.

    private static String dbUrl = null;
    // هنا بنحفظ مسار الداتابيز بعد ما يتحسب أول مرة، وبعد كده بنستخدمه زي ما هو.
    // لو الدكتور سأل: ليه static؟ لأن المسار واحد للبرنامج كله، مش معقول كل شاشة تحسبه من الأول.

    public static synchronized String getDbUrl() {
    // الدالة دي بترجع مسار الداتابيز، وبتعمله مرة واحدة بس أول نداء وبعدها بترجعه من الكاش.
    // لو الدكتور سأل: إيه فايدة synchronized؟ لو أكتر من ثريد نده في نفس اللحظة، واحد بس يحسب المسار والتاني يلاقيه جاهز، فمافيش مسارين متخلفين.
        if (dbUrl == null) {
        // أول نداء بس بيدخل جوه الشرط ده، بعد كده dbUrl بتبقى مليانة وما بنعيدش الحساب.
            String localAppData = System.getenv("LOCALAPPDATA");
            // بنقرا متغير النظام LOCALAPPDATA، وهو المجلد اللي ويندوز بيحط فيه بيانات البرامج الخاصة بكل مستخدم.
            if (localAppData == null || localAppData.isBlank()) {
            // لو المتغير مش موجود (زي لما نشغل على لينكس أو ماك) بنمشي على الخطة البديلة اللي تحت.
                localAppData = System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Local";
                // هنا بنبني نفس الشكل بإيدينا: مجلد المستخدم + AppData + Local، و File.separator بيحط شرطة مايلة على ويندوز أو العكس على لينكس.
            }
            File appDir = new File(localAppData, "PharmacyManagementSystem");
            // جوه المجلد ده بنعمل فولدر باسم البرنامج، عشان ملفاتنا ما تتلخبطش مع ملفات برامج تانية.
            if (!appDir.exists()) {
            // لو الفولدر مش موجود، وده بيحصل أول تشغيل بس، بنعمله.
                appDir.mkdirs();
                // mkdirs بتعمل الفولدر وكل الآباء الناقصة، مش زي mkdir اللي بتعمل مستوى واحد بس.
            }
            File dbFile = new File(appDir, "pharmacy.db");
            // ده ملف الداتابيز نفسه: ملف واحد اسمه pharmacy.db جوه فولدر البرنامج.
            dbUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
            // ده المسار اللي الـ JDBC بيفهمه: كلمة jdbc:sqlite: وبعدها مسار الملف على الجهاز.
            // لو الدكتور سأل: ليه SQLite مش SQL Server؟ البرنامج أوفلاين بالكامل، قاعدة ملف واحد، مفيش سيرفر ولا يوزر ولا باسورد ولا إعدادات.
        }
        return dbUrl;
        // بنرجع المسار، سواء حسبناه دلوقتي أو كان محسوب من نداء قديم.
    }

    // الميثود دي بتفتح اتصال جديد وبتشغّل الـ foreign keys على الاتصال ده قبل ما ترجعه.
    /**
     * Obtains a new database connection with foreign keys strictly enabled.
     */
    public static Connection getConnection() throws SQLException {
    // كل عملية في البرنامج بتفتح اتصال وتقفله بعدها، والقفل بيحصل عند اللي بينده بـ try-with-resources.
        Connection conn = DriverManager.getConnection(getDbUrl());
        // هنا الاتصال الفعلي: بندي المسار ويرجعلي Connection، ولو ملف الداتابيز مش موجود SQLite بيعمله بنفسه.
        try (Statement stmt = conn.createStatement()) {
        // بنفتح Statement مؤقت عشان ننفذ أمر إعداد واحد، و try-with-resources بتقفله لوحدها بعد الأمر.
            stmt.execute("PRAGMA foreign_keys = ON;");
            // PRAGMA أمر خاص بـ SQLite، وبنشغّل بيه الـ foreign keys على الاتصال ده.
            // لو الدكتور سأل: ليه بنعمل ده كل مرة؟ SQLite بيطفي الـ foreign keys افتراضيًا في كل اتصال جديد، فلو ما شغّلناهاش مفيش حاجة تمنع نسجل بيع على تشغيلة مش موجودة أصلًا.
        }
        return conn;
        // بنرجع الاتصال جاهز للاستخدام، والـ foreign keys شغالة عليه.
    }

    // الميثود دي بتتنادى مرة واحدة من MainApp.init() قبل ما أي شاشة تفتح.
    /**
     * Initializes all six core database tables and indexes on application startup.
     */
    public static void initializeDatabase() {
    // بتبني شكل الداتابيز (الجداول والفهارس) ولو الداتا فاضية بتحط البيانات التجريبية.
        String[] ddlStatements = {
        // كل جمل الإنشاء متجمعة في array واحد وبننفذها بالترتيب، وكلها IF NOT EXISTS يعني تشغيل البرنامج مية مرة مش بيمسح ولا يعيد إنشاء حاجة.
            // الجدول الأول medicines: كتالوج الأدوية، بيانات ثابتة ومفيش رصيد مخزّن هنا. سطر سطر:
            //   medicine_id ← رقم الدواء، بيتولد لوحده وبيزيد واحد.
            //   medicine_name ← اسم الدواء، إجباري NOT NULL.
            //   category ← التصنيف (مسكن، مضاد حيوي، فيتامينات).
            //   barcode ← الباركود، UNIQUE يعني ماينفعش يتكرر لدواءين.
            //   sale_price_piasters ← سعر البيع بالقروش، والـ CHECK بيمنع أي سعر سالب.
            //   reorder_level ← الحد اللي لو الرصيد نزل تحته يبقى الدواء محتاج طلب، افتراضي 10.
            //   is_active ← 1 معناها الدواء شغال، 0 يعني اتوقف، والـ CHECK بيمنع أي رقم تاني.
            // لو الدكتور سأل: فين الرصيد؟ مفيش عمود رصيد هنا بقصد، الرصيد بيتحسب من التشغيلات.
            """
            CREATE TABLE IF NOT EXISTS medicines (
                medicine_id INTEGER PRIMARY KEY AUTOINCREMENT,
                medicine_name TEXT NOT NULL,
                category TEXT NOT NULL,
                barcode TEXT UNIQUE,
                sale_price_piasters INTEGER NOT NULL CHECK (sale_price_piasters >= 0),
                reorder_level INTEGER NOT NULL DEFAULT 10 CHECK (reorder_level >= 0),
                is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
            );
            """,
            // الجدول الثاني suppliers: الموردين اللي بنشتري منهم. سطر سطر:
            //   supplier_id ← رقم المورد، بيتولد لوحده.
            //   supplier_name ← اسم المورد، إجباري.
            //   phone و address ← تليفون وعنوان المورد، مسموح يكونوا فاضيين.
            //   is_active ← نفس فكرة الأدوية: المورد شغال ولا اتوقف.
            """
            CREATE TABLE IF NOT EXISTS suppliers (
                supplier_id INTEGER PRIMARY KEY AUTOINCREMENT,
                supplier_name TEXT NOT NULL,
                phone TEXT,
                address TEXT,
                is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
            );
            """,
            // الجدول الثالث purchases: رأس فاتورة التوريد، يعني الفاتورة نفسها من غير البنود. سطر سطر:
            //   purchase_id ← رقم الفاتورة.
            //   supplier_id ← المورد اللي جات منه، ولازم يكون موجود في جدول suppliers، وده اللي الـ FOREIGN KEY بيمنعه لو مش موجود.
            //   purchase_date ← تاريخ الفاتورة كنص بالشكل سنة-شهر-يوم.
            //   invoice_number ← رقم فاتورة المورد، اختياري.
            //   total_amount_piasters ← إجمالي الفاتورة بالقروش، افتراضي صفر وبيتحقق إنه مش سالب.
            """
            CREATE TABLE IF NOT EXISTS purchases (
                purchase_id INTEGER PRIMARY KEY AUTOINCREMENT,
                supplier_id INTEGER NOT NULL,
                purchase_date TEXT NOT NULL,
                invoice_number TEXT,
                total_amount_piasters INTEGER NOT NULL DEFAULT 0 CHECK (total_amount_piasters >= 0),
                FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id)
            );
            """,
            // الجدول الرابع purchase_items: بنود الفاتورة، وكل بند هنا هو تشغيلة بتاريخ صلاحية. سطر سطر:
            //   purchase_item_id ← رقم البند، وده اللي بيتسجل في فاتورة البيع كمرجع للتشغيلة.
            //   purchase_id ← الفاتورة التابع لها البند.
            //   medicine_id ← الدواء اللي جوه التشغيلة.
            //   batch_number ← رقم التشغيلة زي ما هو مكتوب على العلبة.
            //   expiry_date ← تاريخ الصلاحية، وده أهم عمود في الـ FEFO.
            //   quantity_received ← الكمية اللي وصلت، والـ CHECK بيمنعها تكون صفر أو سالب.
            //   quantity_remaining ← الكمية المتبقية، والـ CHECK بيمنعها تكون سالبة أو أكبر من اللي وصل، يعني الرصيد ما ينفعش يكبر لوحده.
            //   unit_cost_piasters ← سعر الشراء للوحدة بالقروش.
            //   FOREIGN KEY على الفاتورة وعلى الدواء، يعني مفيش بند لفاتورة أو دواء مش موجود.
            // لو الدكتور سأل: إيه الفرق بين quantity_received و quantity_remaining؟ الأولى الكمية اللي وصلت في التشغيلة ومش بتتغير، والتانية اللي فاضلة والبيع بيخصم منها.
            """
            CREATE TABLE IF NOT EXISTS purchase_items (
                purchase_item_id INTEGER PRIMARY KEY AUTOINCREMENT,
                purchase_id INTEGER NOT NULL,
                medicine_id INTEGER NOT NULL,
                batch_number TEXT NOT NULL,
                expiry_date TEXT NOT NULL,
                quantity_received INTEGER NOT NULL CHECK (quantity_received > 0),
                quantity_remaining INTEGER NOT NULL
                    CHECK (quantity_remaining >= 0 AND quantity_remaining <= quantity_received),
                unit_cost_piasters INTEGER NOT NULL CHECK (unit_cost_piasters >= 0),
                FOREIGN KEY (purchase_id) REFERENCES purchases(purchase_id),
                FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id)
            );
            """,
            // الجدول الخامس sales: رأس فاتورة البيع. سطر سطر:
            //   sale_id ← رقم الفاتورة.
            //   sale_date ← تاريخ ووقت البيع كنص.
            //   total_amount_piasters ← إجمالي الفاتورة بالقروش، مش سالب.
            //   payment_method ← طريقة الدفع، والـ CHECK بيخليها CASH أو CARD وبس، فمافيش طريقة دفع غريبة تتسجل.
            """
            CREATE TABLE IF NOT EXISTS sales (
                sale_id INTEGER PRIMARY KEY AUTOINCREMENT,
                sale_date TEXT NOT NULL,
                total_amount_piasters INTEGER NOT NULL DEFAULT 0 CHECK (total_amount_piasters >= 0),
                payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'CARD'))
            );
            """,
            // الجدول السادس sale_items: بنود البيع، وكل بند مربوط بتشغيلة معينة. سطر سطر:
            //   sale_item_id ← رقم البند.
            //   sale_id ← الفاتورة التابع لها البند.
            //   purchase_item_id ← التشغيلة اللي اتصرف منها، ودي اللي تخليك تعرف كل علبة خرجت من أنهي تشغيلة.
            //   quantity ← الكمية المباعة، والـ CHECK بيمنعها تكون صفر أو سالب.
            //   unit_price_piasters ← سعر البيع وقت البيع نفسه، عشان لو السعر اتغير بعدين الفاتورة القديمة ما تتغيرش.
            //   line_total_piasters ← إجمالي البند = الكمية × سعر الوحدة.
            //   FOREIGN KEY على الفاتورة وعلى التشغيلة.
            """
            CREATE TABLE IF NOT EXISTS sale_items (
                sale_item_id INTEGER PRIMARY KEY AUTOINCREMENT,
                sale_id INTEGER NOT NULL,
                purchase_item_id INTEGER NOT NULL,
                quantity INTEGER NOT NULL CHECK (quantity > 0),
                unit_price_piasters INTEGER NOT NULL CHECK (unit_price_piasters >= 0),
                line_total_piasters INTEGER NOT NULL CHECK (line_total_piasters >= 0),
                FOREIGN KEY (sale_id) REFERENCES sales(sale_id),
                FOREIGN KEY (purchase_item_id) REFERENCES purchase_items(purchase_item_id)
            );
            """,
            "CREATE INDEX IF NOT EXISTS idx_medicines_name ON medicines(medicine_name);",
            // الفهارس: كل واحد بيخلي البحث بالعمود ده أسرع. فهرس الاسم للبحث عن دواء بالاسم.
            "CREATE INDEX IF NOT EXISTS idx_purchase_items_medicine ON purchase_items(medicine_id);",
            // فهرس على medicine_id في التشغيلات، وده اللي الـ FEFO بيستفيد منه لما يجيب تشغيلات دواء معين.
            "CREATE INDEX IF NOT EXISTS idx_purchase_items_expiry ON purchase_items(expiry_date);",
            // فهرس على expiry_date، وهو الأهم في الـ FEFO لأن الترتيب بالأقرب انتهاءً بيمشي عليه.
            // لو الدكتور سأل: إيه فايدة الـ INDEX؟ بيخلي البحث والترتيب ما يقراش الجدول كله، فبيوفر وقت لما عدد التشغيلات يكبر.
            "CREATE INDEX IF NOT EXISTS idx_sales_date ON sales(sale_date);",
            // فهرس على تاريخ البيع، عشان تقارير الفترات تجيب الفواتير بسرعة.
            "CREATE INDEX IF NOT EXISTS idx_purchases_date ON purchases(purchase_date);"
            // فهرس على تاريخ الشراء لنفس السبب.
        };

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
        // بنفتح اتصال واحد وننفذ كل الجمل عليه، والاتصال والـ Statement بيتقفلوا لوحدهم في الآخر.
            for (String sql : ddlStatements) {
            // بنلف على كل جملة بالترتيب، والترتيب مهم لأن الجدول الأب لازم يتعمل قبل الابن.
                stmt.execute(sql);
                // تنفيذ الجملة نفسها.
            }
            seedInitialDataIfEmpty(conn);
            // بعد ما الجداول بقت موجودة، بنشوف لو الداتا فاضية ونحط البيانات التجريبية.
        } catch (SQLException e) {
        // لو أي حاجة فوق فشلت بنمسك الغلط هنا بدل ما البرنامج يقع.
            System.err.println("Database initialization error: " + e.getMessage());
            // بنطبع رسالة قصيرة تقول إيه اللي حصل، وبعدها التفاصيل لو احتجنا نتابع.
            e.printStackTrace();
            // طباعة تتبع الغلط كامل: السطر والملف اللي فيه المشكلة.
        }
    }

    // الميثود دي بتحط بيانات تجريبية أول تشغيل بس، عشان الشاشات تفتح وفيها أرقام قدام الدكتور.
    /**
     * Seeds initial practical sample data on fresh installs so the professor sees live data immediately.
     */
    private static void seedInitialDataIfEmpty(Connection conn) {
    // الميثود private، يعني بتتنادى من جوه الكلاس ده بس، ومحدش بره بيتحكم في البيانات التجريبية.
        try (Statement stmt = conn.createStatement()) {
        // بنفتح Statement واحد ونستخدمه في كل الاستعلامات اللي تحت.
            var rs = stmt.executeQuery("SELECT COUNT(*) FROM medicines;");
            // بنعد الأدوية: لو العدد صفر يبقى الداتابيز جديدة وفاضية.
            // لو الدكتور سأل: ليه بنعد الأدوية مش الجداول؟ لأن الجداول بتتعمل في كل تشغيل، فوجودها مش دليل إن فيه بيانات.
            if (rs.next() && rs.getInt(1) == 0) {
            // rs.next() بترجع true لو فيه صف نتيجة، و rs.getInt(1) بتقرا العمود الأول اللي هو العدد، ولو صفر يبقى نحط البيانات.
                // الموردين: بنحط موردين حقيقيين بأسماء شركات توزيع معروفة عشان الشكل يبقى واقعي في المناقشة.
                // Insert Suppliers
                // إدخال الموردين: الاسم والتليفون والعنوان والحالة، و is_active = 1 يعني شغال.
                stmt.execute("""
                    INSERT INTO suppliers (supplier_name, phone, address, is_active) VALUES
                    ('الشركة المتحدة للصيادلة (United Pharmacists)', '01012345678', 'برج العرب، الإسكندرية', 1),
                    ('شركة ابن سينا فارما (Ibnsina Pharma)', '01298765432', 'سموحة، الإسكندرية', 1);
                """);

                // الأدوية: خمس أدوية من تصنيفات مختلفة، وكل واحد له باركود وسعر بالقروش وحد إعادة طلب.
                // Insert Medicines
                // إدخال الأدوية بنفس ترتيب أعمدة الجدول، والأسعار بالقروش يعني 4500 = 45 جنيه.
                stmt.execute("""
                    INSERT INTO medicines (medicine_name, category, barcode, sale_price_piasters, reorder_level, is_active) VALUES
                    ('بانادول إكسترا (Panadol Extra)', 'Painkillers', '6221234567890', 4500, 15, 1),
                    ('أوجمنتين 1 جم (Augmentin 1g)', 'Antibiotics', '6229876543210', 9500, 10, 1),
                    ('فيتامين سي 1000 (C-Retard 1000)', 'Vitamins', '6224567890123', 3200, 20, 1),
                    ('كونجستال أقراص (Congestal Tablets)', 'Cold and Flu', '6227890123456', 2800, 12, 1),
                    ('بانثينول كريم (Panthenol Cream)', 'Skincare', '6223456789012', 2000, 8, 1);
                """);

                // فاتورة توريد واحدة بتاريخ النهاردة، عشان تبقى هي مصدر التشغيلات اللي تحت.
                // Insert Initial Purchase Shipment with Batches
                // رأس الفاتورة: المورد رقم 1، والتاريخ تاريخ الجهاز النهاردة، والإجمالي 85000 قرش.
                stmt.execute("""
                    INSERT INTO purchases (supplier_id, purchase_date, invoice_number, total_amount_piasters)
                    VALUES (1, date('now'), 'INV-2026-001', 85000);
                """);

                // التشغيلات: لكل دواء تشغيلة أو أكتر، وبتواريخ صلاحية مختلفة عن قصد عشان الـ FEFO يبان شغال.
                // لو الدكتور سأل: إزاي دي بتوضح الـ FEFO؟ دواء رقم 1 له تشغيلتين، واحدة تنتهي بعد 60 يوم والتانية بعد سنة، فالبيع لازم ياخد من اللي بعد 60 يوم الأول.
                // Batches with different expiry dates (demonstrates FEFO)
                // كل سطر في القايمة دي تشغيلة، والأعمدة بنفس ترتيب الإدخال: الفاتورة، الدواء، رقم التشغيلة، تاريخ الصلاحية، الكمية الواصلة، المتبقي، سعر الشراء.
                //   السطر الأول: بانادول تشغيلة BATCH-P1 تنتهي بعد 60 يوم، 20 علبة والمتبقي 20 لأن لسه مفيش بيع.
                //   السطر التاني: نفس الدواء تشغيلة BATCH-P2 تنتهي بعد سنة، 30 علبة. الفرق في الصلاحية بينهم هو اللي الـ FEFO بيرتب عليه.
                //   السطر التالت: أوجمنتين BATCH-A1 تنتهي بعد 180 يوم.
                //   السطر الرابع: فيتامين سي BATCH-V1 تنتهي بعد 400 يوم.
                //   السطر الخامس: كونجستال BATCH-C1 تنتهي بعد 90 يوم.
                //   السطر السادس: بانثينول BATCH-S1 تنتهي بعد 500 يوم.
                // لو الدكتور سأل: إزاي البيانات دي بتوضح الـ FEFO؟ دواء رقم 1 له تشغيلتين بتواريخ صلاحية مختلفة، فالبيع لازم ياخد من اللي تنتهي بعد 60 يوم قبل اللي بعد سنة.
                stmt.execute("""
                    INSERT INTO purchase_items (purchase_id, medicine_id, batch_number, expiry_date, quantity_received, quantity_remaining, unit_cost_piasters) VALUES
                    (1, 1, 'BATCH-P1', date('now', '+60 days'), 20, 20, 3500),
                    (1, 1, 'BATCH-P2', date('now', '+365 days'), 30, 30, 3500),
                    (1, 2, 'BATCH-A1', date('now', '+180 days'), 15, 15, 7500),
                    (1, 3, 'BATCH-V1', date('now', '+400 days'), 25, 25, 2400),
                    (1, 4, 'BATCH-C1', date('now', '+90 days'), 15, 15, 2100),
                    (1, 5, 'BATCH-S1', date('now', '+500 days'), 10, 10, 1500);
                """);
            }
        } catch (SQLException e) {
        // لو حصل غلط في البيانات التجريبية، بنطبع رسالة بس وما بنوقفش البرنامج، لأنها مش أساسية.
        // لو الدكتور سأل: ليه الغلط هنا غير قاتل؟ لأن البرنامج يقدر يشتغل بقاعدة فاضية، والبيانات التجريبية للعرض بس.
            System.err.println("Seeding error (non-fatal): " + e.getMessage());
            // طباعة سبب المشكلة في البيانات التجريبية.
        }
    }
}
