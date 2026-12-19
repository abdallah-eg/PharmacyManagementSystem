// ReportsController.java — المسؤول: عبدالرحمن علام (الجزء 6: التقارير وتصدير CSV)
//
// الشاشة دي مفيهاش SQL خاص بيها: بتستعير دوال جاهزة من الـ DAOs الموجودة
// (SalesDAO للفواتير، PurchaseDAO للمشتريات، MedicineDAO للأدوية، ReportDAO للصلاحيات).
// شغلها: فلترة بالتاريخ ← عرض في جدول ← تجميع الأرقام ← تصدير CSV يفتح في إكسل بالعربي.
// 4 تابات: المبيعات، المشتريات، النواقص، رادار الصلاحيات — وكل تاب فيه زرار تصدير.
// أسئلة متوقعة: إزاي بتجمع الإجمالي؟ إيه اللي بيخلي العربي يبان صح في إكسل؟ إيه FileChooser؟
// إزاي بتستعير دالة من DAO مش بتاعك؟ (الإجابة: الكنترولر بينده كلاس موجود، مفيش SQL جديد.)

package com.pharmacy.controller;

import java.util.Locale;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.dao.PurchaseDAO;
import com.pharmacy.dao.ReportDAO;
import com.pharmacy.dao.SalesDAO;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.Sale;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class ReportsController {

    // تاب 1 (المبيعات): تاريخين للفلترة + رقمين (عدد الفواتير والإجمالي) + جدول.
    @FXML private DatePicker dpSalesFrom;
    @FXML private DatePicker dpSalesTo;
    @FXML private Label lblSalesReportCount;
    @FXML private Label lblSalesReportTotal;
    @FXML private TableView<Sale> tblSalesReport;
    @FXML private TableColumn<Sale, Number> colRepSaleId;
    @FXML private TableColumn<Sale, String> colRepSaleDate;
    @FXML private TableColumn<Sale, String> colRepSaleMethod;
    @FXML private TableColumn<Sale, BigDecimal> colRepSaleTotal;

    // تاب 2 (المشتريات): من تاريخ لتاريخ، وعدد فواتير التوريد وإجماليها وجدولها.
    @FXML private DatePicker dpPurchasesFrom;
    @FXML private DatePicker dpPurchasesTo;
    @FXML private Label lblPurchasesReportCount;
    @FXML private Label lblPurchasesReportTotal;
    // تاب 2 (المشتريات): نفس الفكرة لكن لسجل التوريد.
    @FXML private TableView<Purchase> tblPurchasesReport;
    @FXML private TableColumn<Purchase, Number> colRepPurId;
    @FXML private TableColumn<Purchase, String> colRepPurInvoice;
    @FXML private TableColumn<Purchase, String> colRepPurSupplier;
    @FXML private TableColumn<Purchase, String> colRepPurDate;
    @FXML private TableColumn<Purchase, BigDecimal> colRepPurTotal;

    // تاب 3 (النواقص): جدول أدوية رصيدها أقل من أو يساوي حد إعادة الطلب.
    @FXML private TableView<Medicine> tblLowStockReport;
    @FXML private TableColumn<Medicine, Number> colRepLowId;
    @FXML private TableColumn<Medicine, String> colRepLowName;
    @FXML private TableColumn<Medicine, String> colRepLowCategory;
    @FXML private TableColumn<Medicine, Number> colRepLowStock;
    @FXML private TableColumn<Medicine, Number> colRepLowLimit;
    @FXML private TableColumn<Medicine, BigDecimal> colRepLowPrice;

    // تاب 4 (رادار الصلاحيات): قائمة اختيار المدى (90/60/30 يوم أو المنتهية فقط) + جدول.
    @FXML private ComboBox<String> cmbExpiryFilter;
    @FXML private TableView<ReportDAO.BatchAlert> tblExpiryReport;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colRepExpName;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colRepExpBatch;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colRepExpDate;
    @FXML private TableColumn<ReportDAO.BatchAlert, Number> colRepExpRemaining;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colRepExpStatus;

    // الأربع DAOs اللي الشاشة بتستعير منهم. الكنترولر بيكلّمهم مباشرة (مفيش Service هنا)
    // لأن كل العمليات قراءة وعرض بس، مفيش حفظ أو تعديل.
    private final SalesDAO salesDAO = new SalesDAO();
    private final PurchaseDAO purchaseDAO = new PurchaseDAO();
    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final ReportDAO reportDAO = new ReportDAO();

    @FXML
    // أول تحميل: الفترة الافتراضية من أول الشهر للنهاردة، تجهيز التابات الأربعة،
    // وتحميل كل تقرير مرة عشان الشاشة تفتح وفيه بيانات.
    public void initialize() {
        useEnglishDatePicker(dpSalesFrom);
        useEnglishDatePicker(dpSalesTo);
        useEnglishDatePicker(dpPurchasesFrom);
        useEnglishDatePicker(dpPurchasesTo);

        LocalDate firstOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate today = LocalDate.now();

        dpSalesFrom.setValue(firstOfMonth);
        dpSalesTo.setValue(today);
        dpPurchasesFrom.setValue(firstOfMonth);
        dpPurchasesTo.setValue(today);

        setupSalesTab();
        setupPurchasesTab();
        setupLowStockTab();
        setupExpiryTab();

        handleFilterSalesReport();
        handleFilterPurchasesReport();
        loadLowStockReport();
        loadExpiryReport();
    }

    // ربط أعمدة تاب المبيعات وتنسيق عمود الإجمالي (رقمين عشريين + ج.م).
    private void setupSalesTab() {
        colRepSaleId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getSaleId()));
        colRepSaleDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSaleDate()));
        colRepSaleMethod.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPaymentMethod()));
        colRepSaleTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotalAmountEgp()));

        colRepSaleTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });
    }

    // ربط أعمدة تاب المشتريات بنفس الطريقة.
    private void setupPurchasesTab() {
        colRepPurId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getPurchaseId()));
        colRepPurInvoice.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getInvoiceNumber() != null ? d.getValue().getInvoiceNumber() : "—"
        ));
        colRepPurSupplier.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSupplierName()));
        colRepPurDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurchaseDate()));
        colRepPurTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotalAmountEgp()));

        colRepPurTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });
    }

    // تاب النواقص: ربط الأعمدة + تلوين عمود الرصيد بالأحمر لأنه كله نواقص أصلًا.
    private void setupLowStockTab() {
        colRepLowId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getMedicineId()));
        colRepLowName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colRepLowCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));
        colRepLowStock.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getSellableStock()));
        colRepLowLimit.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReorderLevel()));
        colRepLowPrice.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSalePriceEgp()));

        colRepLowPrice.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colRepLowStock.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(val.toString());
                    setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                }
            }
        });
    }

    // تاب الصلاحيات: قائمة المدى + ربط الأعمدة + بادج الحالة (منتهي/قريب الانتهاء).
    private void setupExpiryTab() {
        cmbExpiryFilter.setItems(FXCollections.observableArrayList(
            "Next 90 Days",
            "Next 60 Days",
            "Next 30 Days",
            "Expired Only"
        ));
        cmbExpiryFilter.setValue("Next 90 Days");
        cmbExpiryFilter.valueProperty().addListener((obs, o, n) -> loadExpiryReport());

        colRepExpName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().medicineName()));
        colRepExpBatch.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().batchNumber()));
        colRepExpDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().expiryDate()));
        colRepExpRemaining.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().remainingQuantity()));
        colRepExpStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status()));

        colRepExpStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label("EXPIRED".equalsIgnoreCase(status) ? "Expired" : "Near Expiry");
                    badge.getStyleClass().add("EXPIRED".equalsIgnoreCase(status) ? "badge-expired" : "badge-warning");
                    setGraphic(badge);
                }
            }
        });
    }

    @FXML
    // تقرير المبيعات: بناخد التاريخين، ننده SalesDAO، نعرض الصفوف،
    // ونجمع الإجمالي في حلقة بجمع BigDecimal (مش double) ونعرضه منسّق.
    public void handleFilterSalesReport() {
        String from = dpSalesFrom.getValue() != null ? dpSalesFrom.getValue().toString() : "";
        String to = dpSalesTo.getValue() != null ? dpSalesTo.getValue().toString() : "";
        try {
            List<Sale> sales = salesDAO.getSalesHistory(from, to);
            tblSalesReport.setItems(FXCollections.observableArrayList(sales));
            lblSalesReportCount.setText(String.format(Locale.US, "%,d", sales.size()));

            BigDecimal total = BigDecimal.ZERO;
            for (Sale s : sales) {
                total = total.add(s.getTotalAmountEgp());
            }
            lblSalesReportTotal.setText(String.format(Locale.US, "%,.2f", total));
        } catch (SQLException e) {
            showError("Failed to load the sales report: " + e.getMessage());
        }
    }

    @FXML
    // تقرير المشتريات: نفس الفكرة بالظبط لكن على PurchaseDAO.
    public void handleFilterPurchasesReport() {
        String from = dpPurchasesFrom.getValue() != null ? dpPurchasesFrom.getValue().toString() : "";
        String to = dpPurchasesTo.getValue() != null ? dpPurchasesTo.getValue().toString() : "";
        try {
            List<Purchase> purchases = purchaseDAO.getPurchasesHistory(from, to);
            tblPurchasesReport.setItems(FXCollections.observableArrayList(purchases));
            lblPurchasesReportCount.setText(String.format(Locale.US, "%,d", purchases.size()));

            BigDecimal total = BigDecimal.ZERO;
            for (Purchase p : purchases) {
                total = total.add(p.getTotalAmountEgp());
            }
            lblPurchasesReportTotal.setText(String.format(Locale.US, "%,.2f", total));
        } catch (SQLException e) {
            showError("Failed to load the purchases report: " + e.getMessage());
        }
    }

    @FXML
    // تقرير النواقص: بنجيب الأدوية النشطة كلها وبعدين نفلتر في الجافا
    // (الرصيد <= حد إعادة الطلب). فلترة في الذاكرة لأن العدد صغير.
    public void loadLowStockReport() {
        try {
            List<Medicine> all = medicineDAO.getMedicines("", "All", "Active");
            List<Medicine> low = all.stream().filter(m -> m.getSellableStock() <= m.getReorderLevel()).toList();
            tblLowStockReport.setItems(FXCollections.observableArrayList(low));
        } catch (SQLException e) {
            showError("Failed to load the low stock report: " + e.getMessage());
        }
    }

    @FXML
    // تقرير الصلاحيات: بنحوّل اختيار المستخدم لعدد أيام (90/60/30/0)،
    // وننده ReportDAO. لو الاختيار "المنتهية فقط" بنفلتر على EXPIRED بعد ما نستلم النتيجة.
    public void loadExpiryReport() {
        try {
            int days = 90;
            String filter = cmbExpiryFilter.getValue();
            if (filter != null) {
                if (filter.contains("30")) days = 30;
                else if (filter.contains("60")) days = 60;
                else if (filter.contains("90")) days = 90;
                else if (filter.contains("Expired")) days = 0;
            }

            List<ReportDAO.BatchAlert> list = reportDAO.getExpirationAlerts(days);
            if (filter != null && filter.contains("Expired")) {
                list = list.stream().filter(b -> "EXPIRED".equalsIgnoreCase(b.status())).toList();
            }
            tblExpiryReport.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            showError("Failed to load the expiry report: " + e.getMessage());
        }
    }

    // تصدير CSV: بنكتب الملف بترميز UTF-8 ومعاه BOM، عشان العربي يفتح سليم في إكسل.
    @FXML
    // تصدير المبيعات CSV: بنفتح نافذة اختيار مكان الحفظ، وبعدين نكتب الملف.
    // أول حاجة بتتكتب هي علامة BOM (\uFEFF) — من غيرها إكسل بيقرأ العربي رموز غريبة.
    // وبعدها سطر العناوين، وبعدين صف لكل فاتورة.
    public void handleExportSalesCSV() {
        List<Sale> items = tblSalesReport.getItems();
        if (items.isEmpty()) {
            showError("There is no data to export.");
            return;
        }

        File file = chooseSaveFile("Sales_Report.csv");
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF'); // علامة BOM: بايتات في أول الملف بتقول لإكسل إن الترميز UTF-8، فالعربي ما يطلعش رموز غريبة
            writer.println("Invoice ID,Date Time,Payment Method,Total Amount (EGP)");
            for (Sale s : items) {
                writer.printf(Locale.US, "%d,\"%s\",\"%s\",%.2f%n",
                    s.getSaleId(), s.getSaleDate(), s.getPaymentMethod(), s.getTotalAmountEgp());
            }
            showSuccess("Sales report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showError("CSV export failed: " + e.getMessage());
        }
    }

    @FXML
    // تصدير المشتريات CSV بنفس الطريقة (BOM + عناوين + صفوف).
    public void handleExportPurchasesCSV() {
        List<Purchase> items = tblPurchasesReport.getItems();
        if (items.isEmpty()) {
            showError("There is no data to export.");
            return;
        }

        File file = chooseSaveFile("Purchases_Report.csv");
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF');
            writer.println("Purchase ID,Invoice Number,Supplier Name,Purchase Date,Total Amount (EGP)");
            for (Purchase p : items) {
                writer.printf(Locale.US, "%d,\"%s\",\"%s\",\"%s\",%.2f%n",
                    p.getPurchaseId(),
                    p.getInvoiceNumber() != null ? p.getInvoiceNumber() : "",
                    p.getSupplierName(),
                    p.getPurchaseDate(),
                    p.getTotalAmountEgp());
            }
            showSuccess("Purchases report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showError("CSV export failed: " + e.getMessage());
        }
    }

    @FXML
    // تصدير تقرير النواقص CSV.
    public void handleExportLowStockCSV() {
        List<Medicine> items = tblLowStockReport.getItems();
        if (items.isEmpty()) {
            showError("There is no data to export.");
            return;
        }

        File file = chooseSaveFile("Low_Stock_Report.csv");
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF');
            writer.println("Medicine ID,Medicine Name,Category,Current Sellable Stock,Reorder Level,Sale Price (EGP)");
            for (Medicine m : items) {
                writer.printf(Locale.US, "%d,\"%s\",\"%s\",%d,%d,%.2f%n",
                    m.getMedicineId(), m.getMedicineName(), m.getCategory(),
                    m.getSellableStock(), m.getReorderLevel(), m.getSalePriceEgp());
            }
            showSuccess("Low stock report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showError("CSV export failed: " + e.getMessage());
        }
    }

    @FXML
    // تصدير رادار الصلاحيات CSV.
    public void handleExportExpiryCSV() {
        List<ReportDAO.BatchAlert> items = tblExpiryReport.getItems();
        if (items.isEmpty()) {
            showError("There is no data to export.");
            return;
        }

        File file = chooseSaveFile("Expiry_Radar_Report.csv");
        if (file == null) return;

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write('\uFEFF');
            writer.println("Medicine Name,Batch Number,Expiry Date,Remaining Quantity,Status");
            for (ReportDAO.BatchAlert b : items) {
                writer.printf(Locale.US, "\"%s\",\"%s\",\"%s\",%d,\"%s\"%n",
                    b.medicineName(), b.batchNumber(), b.expiryDate(), b.remainingQuantity(), b.status());
            }
            showSuccess("Expiry report exported successfully to:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showError("CSV export failed: " + e.getMessage());
        }
    }

    // نافذة حفظ الملف: اسم افتراضي وفلتر على *.csv، وبترجع null لو المستخدم قفل النافذة.
    private File chooseSaveFile(String defaultName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report as CSV");
        chooser.setInitialFileName(defaultName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));
        return chooser.showSaveDialog(tblSalesReport.getScene().getWindow());
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showSuccess(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Export Complete");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    // الـ DatePicker الافتراضي بيعرض التاريخ بلغة الويندوز (وأرقام عربية على ويندوز عربي).
    // الدالة دي بتثبت العرض والقراءة على صيغة واحدة وأرقام إنجليزية.
    private static void useEnglishDatePicker(DatePicker picker) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
        picker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : fmt.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), fmt);
                } catch (DateTimeParseException e) {
                    return picker.getValue();
                }
            }
        });
    }
}
