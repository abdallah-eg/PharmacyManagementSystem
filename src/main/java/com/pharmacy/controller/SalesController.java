// SalesController.java — المسؤول: عبدالله حسني (الجزء 4: شاشة الكاشير)
//
// أكبر شاشة في البرنامج: تابين (نقطة البيع + سجل الفواتير).
// دورة البيع: بحث بالباركود/الاسم ← إضافة للسلة ← خصم ← المدفوع ← إتمام البيع ← فاتورة.
// السلة في الذاكرة (ObservableList) والجدول مربوط بيها، فأي إضافة أو حذف بتظهر فورًا.
// الكاشير مش بيعرف تشغيلات ولا FEFO — هو بيطلب دوا وكمية، والـ DAO هو اللي بيختار التشغيلة.
// أسئلة متوقعة: إزاي الباركود بيرجّع الدواء؟ إزاي الخصم بيتحسب؟ إزاي بتمنع بيع أكتر من الرصيد؟
// إيه ObservableList؟ إيه الـ Listener؟ إزاي بتعرض فاتورة بعد البيع؟

package com.pharmacy.controller;

import java.util.Locale;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.model.CartItem;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;
import com.pharmacy.service.SalesService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class SalesController {

    // الحقول: عناصر الشاشة اللي بنقرأ منها أو نكتب فيها.
    // التقسيمة: حقول البحث والسلة، حقول الإجمالي والدفع، وحقول سجل الفواتير.
    @FXML private Label lblClock;

    // الجزء الأول من الشاشة: البحث بالباركود أو الاسم، والكمية، والسلة.
    @FXML private TextField txtBarcodeSearch;
    @FXML private Spinner<Integer> spnQuantity;
    @FXML private Label lblAvailableStockPrompt;
    @FXML private ComboBox<Medicine> cmbQuickMedicine;

    // جدول السلة: 5 أعمدة، آخرها عمود أزرار الحذف (Void لأنه مش بيقرأ قيمة من الكائن).
    @FXML private TableView<CartItem> tblCart;
    @FXML private TableColumn<CartItem, String> colCartName;
    @FXML private TableColumn<CartItem, BigDecimal> colCartPrice;
    @FXML private TableColumn<CartItem, Number> colCartQty;
    @FXML private TableColumn<CartItem, BigDecimal> colCartTotal;
    @FXML private TableColumn<CartItem, Void> colCartAction;

    // الجزء التاني: الإجمالي والخصم والصافي والمدفوع والباقي، وطريقة الدفع.
    // طريقة الدفع: CASH أو CARD، والافتراضي CASH.
    @FXML private ComboBox<String> cmbPaymentMethod;
    @FXML private Label lblSubtotal;
    @FXML private TextField txtDiscountPercent;
    @FXML private Label lblDiscountAmount;
    @FXML private Label lblNetTotal;
    @FXML private TextField txtPaidAmount;
    @FXML private Label lblChangeDue;

    @FXML private TextField txtSearchSalesHistory;
    // جدول سجل الفواتير: رقم الفاتورة، التاريخ، طريقة الدفع، الإجمالي، وزرار عرض البنود.
    @FXML private TableView<Sale> tblSalesHistory;
    @FXML private TableColumn<Sale, Number> colHistSaleId;
    @FXML private TableColumn<Sale, String> colHistSaleDate;
    @FXML private TableColumn<Sale, String> colHistSaleMethod;
    @FXML private TableColumn<Sale, BigDecimal> colHistSaleTotal;
    @FXML private TableColumn<Sale, Void> colHistSaleActions;

    // السلة نفسها: ليستة قابلة للمراقبة، الجدول مربوط بيها فبيتحدث لوحده.
    // دي كمان اللي بتتبعت للـ Service عند إتمام البيع.
    private final ObservableList<CartItem> cartItems = FXCollections.observableArrayList();
    private final SalesService salesService = new SalesService();
    private final MedicineDAO medicineDAO = new MedicineDAO();

    // نسخة من الأدوية المتاحة للبيع محفوظة في الذاكرة:
    // البحث بالباركود بيلف عليها بدل ما يسأل الداتا بيز مع كل حرف — أسرع بكتير.
    // وبتتحدّث بعد كل بيع أو بزرار "تحديث الأرصدة".
    private List<Medicine> cachedSellableMedicines;
    private BigDecimal currentSubtotal = BigDecimal.ZERO;
    private BigDecimal currentNetTotal = BigDecimal.ZERO;

    @FXML
    // أول تحميل للشاشة: التاريخ، الكمية الافتراضية 1، طرق الدفع، الجداول،
    // وبعدها تحميل الأدوية المتاحة وسجل الفواتير.
    public void initialize() {
        lblClock.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, yyyy-MM-dd", Locale.US)));

        spnQuantity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 500, 1));
        spnQuantity.setEditable(true);

        cmbPaymentMethod.setItems(FXCollections.observableArrayList("CASH", "CARD"));
        cmbPaymentMethod.setValue("CASH");

        setupCartTable();
        setupHistoryTable();
        setupCalculations();
        loadSellableMedicines();
        loadSalesHistory();
    }

    // تجهيز جدول السلة: ربط الأعمدة، تنسيق الأسعار، وزرار حذف في كل صف
    // بيشيل البند من السلة ويعيد حساب الإجمالي.
    private void setupCartTable() {
        tblCart.setItems(cartItems);

        colCartName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colCartPrice.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getUnitPriceEgp()));
        colCartQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colCartTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSubtotalEgp()));

        colCartPrice.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colCartTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colCartAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnRemove = new Button("Remove");
            {
                btnRemove.setStyle("-fx-font-size: 11px; -fx-text-fill: #dc2626;");
                btnRemove.setOnAction(e -> {
                    CartItem item = getTableRow().getItem();
                    if (item != null) {
                        cartItems.remove(item);
                        calculateTotals();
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

    // تجهيز جدول السجل: ربط الأعمدة + زرار "عرض بنود الفاتورة" + بحث فوري بالكتابة.
    private void setupHistoryTable() {
        colHistSaleId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getSaleId()));
        colHistSaleDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSaleDate()));
        colHistSaleMethod.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPaymentMethod()));
        colHistSaleTotal.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotalAmountEgp()));

        colHistSaleTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                setText((empty || val == null) ? null : String.format(Locale.US, "%.2f EGP", val));
            }
        });

        colHistSaleActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnDetails = new Button("View Invoice Items");
            {
                btnDetails.getStyleClass().add("tbl-btn-edit");
                btnDetails.setOnAction(e -> {
                    Sale sale = getTableRow().getItem();
                    if (sale != null) showSaleDetailsModal(sale);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnDetails);
            }
        });

        txtSearchSalesHistory.textProperty().addListener((obs, oldVal, newVal) -> loadSalesHistory());
    }

    // الربط الحسابي: أي تغيير في الخصم أو المبلغ المدفوع بيعيد الحساب فورًا (Listener).
    private void setupCalculations() {
        txtDiscountPercent.textProperty().addListener((obs, oldVal, newVal) -> calculateTotals());
        txtPaidAmount.textProperty().addListener((obs, oldVal, newVal) -> calculateChange());

        cmbQuickMedicine.valueProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                lblAvailableStockPrompt.setText("Available stock: " + selected.getSellableStock() + " boxes");
            } else {
                lblAvailableStockPrompt.setText("");
            }
        });
    }

    @FXML
    // بتحمّل الأدوية اللي رصيدها أكبر من صفر وبتحدّث القائمة المنسدلة.
    public void loadSellableMedicines() {
        try {
            cachedSellableMedicines = medicineDAO.getActiveSellableMedicines();
            cmbQuickMedicine.setItems(FXCollections.observableArrayList(cachedSellableMedicines));
        } catch (SQLException e) {
            showError("Failed to load the medicine list: " + e.getMessage());
        }
    }

    @FXML
    // البحث بالباركود أو جزء من الاسم: بيلف على النسخة المحفوظة،
    // ولو لقى الدواء بيضيفه للسلة ويفضّي حقل البحث ويرجّع الكمية لـ 1.
    public void handleSearchEnter() {
        String query = txtBarcodeSearch.getText().trim();
        if (query.isEmpty()) return;

        // بندور على الدواء: لو النص باركود بنطابقه بالظبط، ولو جزء من الاسم بنطابقه جوه الاسم.
        Medicine found = null;
        for (Medicine m : cachedSellableMedicines) {
            if (query.equalsIgnoreCase(m.getBarcode()) || m.getMedicineName().toLowerCase().contains(query.toLowerCase())) {
                found = m;
                break;
            }
        }

        if (found == null) {
            showError("No matching medicine was found, or it has no unexpired stock.");
            return;
        }

        addMedicineToCart(found, spnQuantity.getValue());
        txtBarcodeSearch.clear();
        spnQuantity.getValueFactory().setValue(1);
    }

    @FXML
    // الاختيار السريع من القائمة المنسدلة — مفيد لو الباركود مش موجود على العلبة.
    public void handleQuickSelect() {
        Medicine selected = cmbQuickMedicine.getValue();
        if (selected == null) {
            showError("Pick a medicine from the list first.");
            return;
        }
        addMedicineToCart(selected, spnQuantity.getValue());
        spnQuantity.getValueFactory().setValue(1);
    }

    @FXML
    // زرار الإضافة: لو فيه باركود مكتوب يبحث، وإلا ياخد المختار من القائمة، وإلا ينبّه المستخدم.
    public void handleAddToCart() {
        if (!txtBarcodeSearch.getText().trim().isEmpty()) {
            handleSearchEnter();
        } else if (cmbQuickMedicine.getValue() != null) {
            handleQuickSelect();
        } else {
            showError("Enter the barcode or pick a medicine to add it to the cart.");
        }
    }

    // إضافة فعلية للسلة مع منع تكرار نفس الدواء: لو موجود بيزوّد الكمية بس.
    // وأهم تحقق: مجموع الكمية في السلة ما يزيدش عن الرصيد الصالح للبيع.
    private void addMedicineToCart(Medicine med, int qty) {
        if (qty <= 0) {
            showError("Quantity must be greater than zero.");
            return;
        }

        // بنشوف الدواء ده موجود في السلة أصلاً ولا لأ، عشان نزوّد الكمية بدل ما نضيف سطر جديد.
        int existingInCart = 0;
        CartItem existingCartItem = null;
        for (CartItem item : cartItems) {
            if (item.getMedicine().getMedicineId() == med.getMedicineId()) {
                existingInCart = item.getQuantity();
                existingCartItem = item;
                break;
            }
        }

        int requestedTotal = existingInCart + qty;
        if (requestedTotal > med.getSellableStock()) {
            showError("Requested quantity (" + requestedTotal + ") exceeds the sellable stock (" + med.getSellableStock() + ") for this medicine!");
            return;
        }

        if (existingCartItem != null) {
            existingCartItem.setQuantity(requestedTotal);
            tblCart.refresh();
        } else {
            cartItems.add(new CartItem(med, qty));
        }

        calculateTotals();
    }

    // حساب الفاتورة: مجموع البنود ← نسبة الخصم (0 لـ 100) ← الصافي.
    // الحساب بـ BigDecimal مش double عشان الفلوس مايبقاش فيها كسور غلط.
    private void calculateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            subtotal = subtotal.add(item.getSubtotalEgp());
        }
        currentSubtotal = subtotal;
        lblSubtotal.setText(String.format(Locale.US, "%.2f EGP", currentSubtotal));

        BigDecimal discountPct = BigDecimal.ZERO;
        try {
            String pctText = txtDiscountPercent.getText().trim();
            if (!pctText.isEmpty()) {
                discountPct = new BigDecimal(pctText);
                if (discountPct.compareTo(BigDecimal.ZERO) < 0 || discountPct.compareTo(BigDecimal.valueOf(100)) > 0) {
                    discountPct = BigDecimal.ZERO;
                }
            }
        } catch (NumberFormatException ignored) {}

        BigDecimal discountAmt = currentSubtotal.multiply(discountPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        lblDiscountAmount.setText(String.format(Locale.US, "%.2f EGP", discountAmt));

        currentNetTotal = currentSubtotal.subtract(discountAmt).setScale(2, RoundingMode.HALF_UP);
        lblNetTotal.setText(String.format(Locale.US, "%.2f EGP", currentNetTotal));

        calculateChange();
    }

    // الباقي للعميل = المدفوع − الصافي (ولو المدفوع أقل بيظهر صفر).
    private void calculateChange() {
        BigDecimal paid = BigDecimal.ZERO;
        try {
            String paidText = txtPaidAmount.getText().trim();
            if (!paidText.isEmpty()) {
                paid = new BigDecimal(paidText);
            }
        } catch (NumberFormatException ignored) {}

        if (paid.compareTo(currentNetTotal) >= 0 && currentNetTotal.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = paid.subtract(currentNetTotal);
            lblChangeDue.setText(String.format(Locale.US, "%.2f EGP", change));
        } else {
            lblChangeDue.setText("0.00 EGP");
        }
    }

    @FXML
    // تفريغ السلة وإرجاع الخصم والمدفوع للصفر.
    public void handleClearCart() {
        cartItems.clear();
        calculateTotals();
        txtPaidAmount.clear();
        txtDiscountPercent.setText("0");
    }

    @FXML
    // زرار إتمام البيع: أهم دالة في الشاشة.
    //  1) يتأكد إن السلة مش فاضية. 2) لو دفع نقدي، المدفوع لازم يغطي الصافي.
    //  3) يبني كائن Sale ويبعته للـ SalesService (اللي بيتحقق وبعدها الـ DAO بينفذ FEFO).
    //  4) يعرض فاتورة فيها كل التفاصيل. 5) يفضّي السلة ويحدّث الأرصدة والسجل.
    public void handleCompleteSale() {
        if (cartItems.isEmpty()) {
            showError("The cart is empty. Add medicines first.");
            return;
        }

        String paymentMethod = cmbPaymentMethod.getValue();
        if (paymentMethod == null || paymentMethod.isEmpty()) {
            paymentMethod = "CASH";
        }

        // لو الدفع كاش: لازم المبلغ المدفوع يغطي الإجمالي، والباقي بيرجع للعميل.
        BigDecimal paid = currentNetTotal;
        if ("CASH".equalsIgnoreCase(paymentMethod)) {
            String paidText = txtPaidAmount.getText().trim();
            if (!paidText.isEmpty()) {
                try {
                    paid = new BigDecimal(paidText);
                } catch (NumberFormatException e) {
                    showError("The paid amount is not valid!");
                    return;
                }
            }
            if (paid.compareTo(currentNetTotal) < 0) {
                showError("Paid amount (" + String.format(Locale.US, "%.2f", paid) + " EGP) is less than the invoice total (" + String.format(Locale.US, "%.2f", currentNetTotal) + " EGP)!");
                return;
            }
        }

        try {
            Sale sale = new Sale();
            sale.setSaleDate(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)));
            sale.setPaymentMethod(paymentMethod);
            sale.setTotalAmountEgp(currentNetTotal);

            salesService.completeSale(sale, cartItems);

            BigDecimal change = paid.subtract(currentNetTotal);

            // بنعرض إيصال فيه رقم الفاتورة والإجمالي والباقي، عشان الكاشير يوريه أو يطبعه للعميل.
            Alert receipt = new Alert(Alert.AlertType.INFORMATION);
            receipt.setTitle("Sale Completed");
            receipt.setHeaderText("Sale invoice #" + sale.getSaleId() + " (FEFO auto-allocation)");
            receipt.setContentText(String.format(Locale.US, """
                Date: %s
                Payment method: %s
                Subtotal: %.2f EGP
                Discount: %s
                Net collected: %.2f EGP
                Paid: %.2f EGP
                Change due: %.2f EGP
                
                Stock balances were updated successfully.
                """,
                sale.getSaleDate(),
                paymentMethod,
                currentSubtotal,
                lblDiscountAmount.getText(),
                currentNetTotal,
                paid,
                change
            ));
            receipt.showAndWait();

            handleClearCart();
            loadSellableMedicines();
            loadSalesHistory();

        } catch (Exception e) {
            showError("Failed to complete the sale: " + e.getMessage());
        }
    }

    @FXML
    // سجل الفواتير مع بحث فوري برقم الفاتورة أو التاريخ (فلترة في الجافا مش SQL).
    public void loadSalesHistory() {
        try {
            String query = txtSearchSalesHistory.getText() != null ? txtSearchSalesHistory.getText().trim().toLowerCase() : "";
            List<Sale> all = salesService.getHistory(null, null);

            List<Sale> filtered = all.stream().filter(s -> {
                if (query.isEmpty()) return true;
                boolean matchId = String.valueOf(s.getSaleId()).contains(query);
                boolean matchDate = s.getSaleDate() != null && s.getSaleDate().toLowerCase().contains(query);
                return matchId || matchDate;
            }).toList();

            tblSalesHistory.setItems(FXCollections.observableArrayList(filtered));
        } catch (SQLException e) {
            showError("Failed to load the sales history: " + e.getMessage());
        }
    }

    // نافذة بنود الفاتورة: جدول بيتعمل بالكود (مش FXML) وبيتحمّل من SalesDAO،
    // وفيه عمود التشغيلة اللي اتصرفت — ده اللي يثبت للدكتور إن FEFO اشتغل فعلًا.
    private void showSaleDetailsModal(Sale sale) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Sale Invoice Items - Sale #" + sale.getSaleId());
        dialog.setHeaderText("Sale date: " + sale.getSaleDate() + " | Payment: " + sale.getPaymentMethod() 
            + " | Total: " + String.format(Locale.US, "%.2f EGP", sale.getTotalAmountEgp()));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<SaleItem> table = new TableView<>();
        TableColumn<SaleItem, String> colMed = new TableColumn<>("Medicine Name");
        colMed.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colMed.setPrefWidth(220);

        TableColumn<SaleItem, String> colBatch = new TableColumn<>("Batch Used (FEFO)");
        colBatch.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBatchNumber()));
        colBatch.setPrefWidth(180);

        TableColumn<SaleItem, Number> colQty = new TableColumn<>("Quantity Dispensed");
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colQty.setPrefWidth(110);

        TableColumn<SaleItem, String> colPrice = new TableColumn<>("Unit Price");
        colPrice.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f EGP", d.getValue().getUnitPriceEgp())));
        colPrice.setPrefWidth(110);

        TableColumn<SaleItem, String> colLine = new TableColumn<>("Line Total");
        colLine.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f EGP", d.getValue().getLineTotalEgp())));
        colLine.setPrefWidth(120);

        table.getColumns().addAll(colMed, colBatch, colQty, colPrice, colLine);
        table.setPrefWidth(780);
        table.setPrefHeight(300);

        try {
            List<SaleItem> items = salesService.getDetails(sale.getSaleId());
            table.setItems(FXCollections.observableArrayList(items));
        } catch (SQLException e) {
            showError("Failed to load the invoice items: " + e.getMessage());
        }

        VBox content = new VBox(10, table);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    // رسالة خطأ موحّدة للشاشة.
    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Alert");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
