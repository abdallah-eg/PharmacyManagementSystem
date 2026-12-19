// PurchasesController.java — المسؤول: عبدالرحمن يسري (الجزء 5: شاشة المشتريات)
//
// شاشة التوريد: تابين — تسجيل فاتورة جديدة، وسجل الفواتير السابقة.
// في تاب الإدخال: اختيار المورد والتاريخ ← إضافة بنود (دواء + تشغيلة + صلاحية + كمية + سعر)
// ← الإجمالي بيتحسب لوحده ← "ترحيل وحفظ" بيحفظ الفاتورة ويزوّد المخزون.
// ملاحظة للمناقشة: ملفات الموردين (شاشة الموردين وSupplierDAO) بتاعة عبدالرحمن علي.
// هنا بنستخدم SupplierDAO قراءة بس عشان نعرض أسماء الموردين في القائمة وفي السجل.
// أسئلة متوقعة: إزاي بتتأكد إن التاريخ مش في الماضي؟ ليه البند هو التشغيلة؟ إزاي المخزون بيزيد؟

package com.pharmacy.controller;

import java.util.Locale;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.dao.SupplierDAO;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.PurchaseItem;
import com.pharmacy.model.Supplier;
import com.pharmacy.service.PurchaseService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class PurchasesController {

    // حقول تاب الإدخال: المورد، رقم الفاتورة، تاريخ الفاتورة،
    // وحقول إضافة بند: الدواء، التشغيلة، الصلاحية، الكمية، سعر الشراء.
    @FXML private ComboBox<Supplier> cmbSupplier;
    @FXML private TextField txtInvoiceNumber;
    @FXML private DatePicker dpPurchaseDate;

    @FXML private ComboBox<Medicine> cmbMedicine;
    @FXML private TextField txtBatchNumber;
    @FXML private DatePicker dpExpiryDate;
    @FXML private TextField txtQuantity;
    @FXML private TextField txtCostPrice;

    // جدول بنود الفاتورة الجديدة: 7 أعمدة آخرها حذف البند.
    @FXML private TableView<PurchaseItem> tblNewItems;
    @FXML private TableColumn<PurchaseItem, String> colItemName;
    @FXML private TableColumn<PurchaseItem, String> colItemBatch;
    @FXML private TableColumn<PurchaseItem, String> colItemExpiry;
    @FXML private TableColumn<PurchaseItem, Number> colItemQty;
    @FXML private TableColumn<PurchaseItem, BigDecimal> colItemCost;
    @FXML private TableColumn<PurchaseItem, BigDecimal> colItemTotal;
    @FXML private TableColumn<PurchaseItem, Void> colItemAction;

    @FXML private Label lblItemsCount;
    @FXML private Label lblGrandTotal;

    @FXML private TextField txtSearchHistory;
    // جدول السجل: رقم الفاتورة، المورد، التاريخ، الإجمالي، عدد البنود، وعرض البنود.
    @FXML private TableView<Purchase> tblHistory;
    @FXML private TableColumn<Purchase, Number> colHistId;
    @FXML private TableColumn<Purchase, String> colHistInvoice;
    @FXML private TableColumn<Purchase, String> colHistSupplier;
    @FXML private TableColumn<Purchase, String> colHistDate;
    @FXML private TableColumn<Purchase, BigDecimal> colHistTotal;
    @FXML private TableColumn<Purchase, Number> colHistItems;
    @FXML private TableColumn<Purchase, Void> colHistActions;

    // بنود الفاتورة الجديدة في الذاكرة — مش بتتحفظ غير لما تدوس حفظ.
    private final ObservableList<PurchaseItem> newInvoiceItems = FXCollections.observableArrayList();
    private final PurchaseService purchaseService = new PurchaseService();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final MedicineDAO medicineDAO = new MedicineDAO();

    @FXML
    // أول تحميل: تاريخ النهاردة افتراضي، تجهيز الجدولين، تحميل القوائم والسجل.
    public void initialize() {
        useEnglishDatePicker(dpPurchaseDate);
        useEnglishDatePicker(dpExpiryDate);
        dpPurchaseDate.setValue(LocalDate.now());
        setupNewItemsTable();
        setupHistoryTable();
        loadDropdowns();
        loadHistory();
    }

    // القوائم المنسدلة: الموردين النشطين بس، والأدوية النشطة بس.
    private void loadDropdowns() {
        try {
            List<Supplier> suppliers = supplierDAO.getSuppliers("", true);
            cmbSupplier.setItems(FXCollections.observableArrayList(suppliers));

            List<Medicine> medicines = medicineDAO.getMedicines("", "All", "Active");
            cmbMedicine.setItems(FXCollections.observableArrayList(medicines));
        } catch (SQLException e) {
            showError("Failed to load suppliers or medicines: " + e.getMessage());
        }
    }

    // تجهيز جدول البنود: ربط الأعمدة + تنسيق الأسعار + زرار حذف البند.
    private void setupNewItemsTable() {
        tblNewItems.setItems(newInvoiceItems);

        colItemName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colItemBatch.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBatchNumber()));
        colItemExpiry.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getExpiryDate()));
        colItemQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantityReceived()));
        colItemCost.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getUnitCostEgp()));
        colItemTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSubtotalEgp()));

        colItemCost.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colItemTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colItemAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnRemove = new Button("Remove");
            {
                btnRemove.setStyle("-fx-font-size: 11px; -fx-text-fill: #dc2626;");
                btnRemove.setOnAction(e -> {
                    PurchaseItem item = getTableRow().getItem();
                    if (item != null) {
                        newInvoiceItems.remove(item);
                        updateInvoiceTotals();
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnRemove);
            }
        });
    }

    // تجهيز جدول السجل: ربط الأعمدة + زرار عرض البنود + بحث فوري.
    private void setupHistoryTable() {
        colHistId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getPurchaseId()));
        colHistInvoice.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getInvoiceNumber() != null ? d.getValue().getInvoiceNumber() : "—"
        ));
        colHistSupplier.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSupplierName()));
        colHistDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurchaseDate()));
        colHistTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotalAmountEgp()));
        colHistItems.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getItems().size()));

        colHistTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colHistActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnView = new Button("View");
            {
                btnView.getStyleClass().add("tbl-btn-edit");
                btnView.setOnAction(e -> {
                    Purchase p = getTableRow().getItem();
                    if (p != null) showPurchaseDetailsModal(p);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnView);
            }
        });

        txtSearchHistory.textProperty().addListener((obs, oldVal, newVal) -> loadHistory());
    }

    @FXML
    // إضافة بند للفاتورة: تحقق من كل حقل، وأهم تحقق إن تاريخ الصلاحية في المستقبل
    // (الدوا المنتهي مايدخلش المخزن أصلًا). وبعدها بنفضّي الحقول عشان البند اللي بعده.
    public void handleAddItem() {
        Medicine selectedMed = cmbMedicine.getValue();
        if (selectedMed == null) {
            showError("Select the medicine first!");
            return;
        }

        String batch = txtBatchNumber.getText().trim();
        if (batch.isEmpty()) {
            showError("Batch number is required!");
            return;
        }

        LocalDate exp = dpExpiryDate.getValue();
        if (exp == null) {
            showError("Expiry date is required!");
            return;
        }
        if (exp.isBefore(LocalDate.now()) || exp.isEqual(LocalDate.now())) {
            showError("Expiry date must be in the future!");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(txtQuantity.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Quantity must be a whole number greater than zero!");
            return;
        }

        BigDecimal cost;
        try {
            cost = new BigDecimal(txtCostPrice.getText().trim());
            if (cost.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Cost price must be a positive number!");
            return;
        }

        PurchaseItem item = new PurchaseItem();
        item.setMedicineId(selectedMed.getMedicineId());
        item.setMedicineName(selectedMed.getMedicineName());
        item.setBatchNumber(batch);
        item.setExpiryDate(exp.toString());
        item.setQuantityReceived(qty);
        item.setQuantityRemaining(qty);
        item.setUnitCostEgp(cost);

        newInvoiceItems.add(item);
        updateInvoiceTotals();

        // بنفضّي حقول البند بعد الإضافة، عشان نضيف اللي بعده بسرعة.
        cmbMedicine.setValue(null);
        txtBatchNumber.clear();
        dpExpiryDate.setValue(null);
        txtQuantity.clear();
        txtCostPrice.clear();
    }

    // تحديث عدد الأصناف والإجمالي كل ما بند يتضاف أو يتشال.
    private void updateInvoiceTotals() {
        lblItemsCount.setText("Items: " + newInvoiceItems.size());
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItem it : newInvoiceItems) {
            total = total.add(it.getSubtotalEgp());
        }
        lblGrandTotal.setText(String.format(Locale.US, "%.2f EGP", total));
    }

    @FXML
    // تفريغ الفاتورة كلها والرجوع لتاريخ النهاردة.
    public void handleClearInvoice() {
        newInvoiceItems.clear();
        updateInvoiceTotals();
        txtInvoiceNumber.clear();
        cmbSupplier.setValue(null);
        dpPurchaseDate.setValue(LocalDate.now());
    }

    @FXML
    // زرار الحفظ: المورد والتاريخ والبنود مطلوبين، وبعدها بنبني كائن Purchase
    // ونبعته للـ PurchaseService اللي بيتحقق ويحفظ في معاملة واحدة.
    // بعد النجاح: رسالة تأكيد + تفريغ الشاشة + تحديث السجل.
    public void handleSavePurchase() {
        Supplier supplier = cmbSupplier.getValue();
        if (supplier == null) {
            showError("Select the supplier first!");
            return;
        }

        LocalDate pDate = dpPurchaseDate.getValue();
        if (pDate == null) {
            showError("Invoice date is required!");
            return;
        }

        if (newInvoiceItems.isEmpty()) {
            showError("Cannot save an empty purchase invoice. Add at least one item.");
            return;
        }

        try {
            Purchase purchase = new Purchase();
            purchase.setSupplierId(supplier.getSupplierId());
            purchase.setPurchaseDate(pDate.toString());
            purchase.setInvoiceNumber(txtInvoiceNumber.getText().trim());
            purchase.setItems(newInvoiceItems);

            purchaseService.processPurchase(purchase);

            Alert success = new Alert(Alert.AlertType.INFORMATION);
            success.setTitle("Purchase Saved");
            success.setHeaderText("The purchase invoice was saved and stock was updated.");
            success.setContentText("Saved purchase ID: " + purchase.getPurchaseId() + "\nThe batches were added to stock and are ready to sell under FEFO.");
            success.showAndWait();

            handleClearInvoice();
            loadHistory();

        } catch (Exception e) {
            showError("Failed to save the purchase invoice: " + e.getMessage());
        }
    }

    @FXML
    // سجل المشتريات مع بحث فوري برقم الفاتورة أو اسم المورد.
    public void loadHistory() {
        try {
            String query = txtSearchHistory.getText() != null ? txtSearchHistory.getText().trim().toLowerCase() : "";
            List<Purchase> all = purchaseService.getHistory(null, null);

            List<Purchase> filtered = all.stream().filter(p -> {
                if (query.isEmpty()) return true;
                boolean matchInv = p.getInvoiceNumber() != null && p.getInvoiceNumber().toLowerCase().contains(query);
                boolean matchSupp = p.getSupplierName() != null && p.getSupplierName().toLowerCase().contains(query);
                return matchInv || matchSupp;
            }).toList();

            tblHistory.setItems(FXCollections.observableArrayList(filtered));
        } catch (SQLException e) {
            showError("Failed to load the purchase history: " + e.getMessage());
        }
    }

    // نافذة بنود الفاتورة: بتعرض الكمية الموردة والمتبقي بالمخزن لكل تشغيلة —
    // ومن هنا تقدر تشرح إزاي الرصيد بينقص مع البيع.
    private void showPurchaseDetailsModal(Purchase purchase) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Invoice Items - Purchase #" + purchase.getPurchaseId());
        dialog.setHeaderText("Supplier: " + purchase.getSupplierName() + " | Date: " + purchase.getPurchaseDate() 
            + " | Total: " + String.format(Locale.US, "%.2f EGP", purchase.getTotalAmountEgp()));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<PurchaseItem> table = new TableView<>();
        TableColumn<PurchaseItem, String> colMed = new TableColumn<>("Medicine Name");
        colMed.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colMed.setPrefWidth(220);

        TableColumn<PurchaseItem, String> colB = new TableColumn<>("Batch No.");
        colB.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBatchNumber()));
        colB.setPrefWidth(120);

        TableColumn<PurchaseItem, String> colE = new TableColumn<>("Expiry Date");
        colE.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getExpiryDate()));
        colE.setPrefWidth(110);

        TableColumn<PurchaseItem, Number> colQRec = new TableColumn<>("Quantity Received");
        colQRec.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantityReceived()));
        colQRec.setPrefWidth(100);

        TableColumn<PurchaseItem, Number> colQRem = new TableColumn<>("Remaining in Stock");
        colQRem.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantityRemaining()));
        colQRem.setPrefWidth(100);

        TableColumn<PurchaseItem, String> colCost = new TableColumn<>("Cost Price");
        colCost.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f EGP", d.getValue().getUnitCostEgp())));
        colCost.setPrefWidth(110);

        table.getColumns().addAll(colMed, colB, colE, colQRec, colQRem, colCost);
        table.setPrefWidth(780);
        table.setPrefHeight(300);

        try {
            List<PurchaseItem> items = purchaseService.getDetails(purchase.getPurchaseId());
            table.setItems(FXCollections.observableArrayList(items));
        } catch (SQLException e) {
            showError("Failed to load the invoice items: " + e.getMessage());
        }

        VBox content = new VBox(10, table);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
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
