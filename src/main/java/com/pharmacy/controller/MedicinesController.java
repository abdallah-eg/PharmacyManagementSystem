// MedicinesController.java — المسؤول: عبدالرحمن محمد (شاشة الأدوية والمخزون)
//
// شاشة "تعريف" الأدوية: الاسم، التصنيف، الباركود، سعر البيع، حد إعادة الطلب.
// الرصيد بيظهر هنا بس — مبيتعدلش من الشاشة، لأنه محسوب من التشغيلات.
// فيه بحث فوري + فلتر تصنيف + فلتر حالة + إضافة/تعديل في نافذة + تعطيل/تفعيل.
// أسئلة متوقعة: ليه مفيش حقل رصيد في شاشة الإضافة؟ إزاي بتتحقق من المدخلات؟ إيه GridPane؟

package com.pharmacy.controller;

import java.util.Locale;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.model.Medicine;
import com.pharmacy.service.InventoryService;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class MedicinesController {

    // حقول الشاشة: البحث، فلتر التصنيف، فلتر الحالة، والجدول بـ 10 أعمدة.
    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbCategoryFilter;
    @FXML private ComboBox<String> cmbStatusFilter;

    // جدول الأدوية: آخر عمود فيه زرارين (تعديل + تعطيل/تفعيل).
    @FXML private TableView<Medicine> tblMedicines;
    @FXML private TableColumn<Medicine, Number> colId;
    @FXML private TableColumn<Medicine, String> colName;
    @FXML private TableColumn<Medicine, String> colCategory;
    @FXML private TableColumn<Medicine, String> colBarcode;
    @FXML private TableColumn<Medicine, BigDecimal> colPrice;
    @FXML private TableColumn<Medicine, Number> colStock;
    @FXML private TableColumn<Medicine, Number> colReorder;
    @FXML private TableColumn<Medicine, Boolean> colStatus;
    @FXML private TableColumn<Medicine, Void> colActions;

    // الشاشة بتستخدم الـ DAO للقراءة والتعديل، والـ InventoryService للتصنيفات.
    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final InventoryService inventoryService = new InventoryService();

    @FXML
    // أول تحميل: الفلاتر ← الأعمدة ← تحميل الأدوية.
    public void initialize() {
        setupFilters();
        setupTable();
        loadMedicines();
    }

    // الفلاتر: قائمة التصنيف من InventoryService، وقائمة الحالة ثابتة،
    // وثلاث Listeners: أي تغيير في البحث أو أي فلتر بيعيد تحميل الجدول فورًا.
    private void setupFilters() {
        cmbCategoryFilter.getItems().add("All");
        cmbCategoryFilter.getItems().addAll(inventoryService.getAllowedCategories());
        cmbCategoryFilter.setValue("All");

        cmbStatusFilter.setItems(FXCollections.observableArrayList("All", "Active", "Inactive"));
        cmbStatusFilter.setValue("All");

        txtSearch.textProperty().addListener((obs, oldVal, newVal) -> loadMedicines());
        cmbCategoryFilter.valueProperty().addListener((obs, oldVal, newVal) -> loadMedicines());
        cmbStatusFilter.valueProperty().addListener((obs, oldVal, newVal) -> loadMedicines());
    }

    // تجهيز الأعمدة: تنسيق السعر، تلوين الرصيد (أحمر لو أقل من حد الطلب، أخضر لو كافي)،
    // بادج الحالة، وزرارين في كل صف.
    private void setupTable() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getMedicineId()));
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMedicineName()));
        colCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));
        colBarcode.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getBarcode() != null ? d.getValue().getBarcode() : "—"
        ));
        colPrice.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSalePriceEgp()));
        colStock.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getSellableStock()));
        colReorder.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReorderLevel()));
        colStatus.setCellValueFactory(d -> new SimpleBooleanProperty(d.getValue().isActive()));

        // عمود السعر: بنعرضه بالجنيه وبمنزلتين عشريتين (مثلاً 45.00 ج.م).
        colPrice.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal price, boolean empty) {
                super.updateItem(price, empty);
                if (empty || price == null) {
                    setText(null);
                } else {
                    setText(String.format(Locale.US, "%.2f EGP", price));
                }
            }
        });

        // عمود المخزون: أحمر لو الرصيد أقل من أو يساوي حد إعادة الطلب، وأخضر لو الرصيد كويس.
        colStock.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number stock, boolean empty) {
                super.updateItem(stock, empty);
                if (empty || stock == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(stock.toString());
                    Medicine rowMed = getTableRow() != null ? getTableRow().getItem() : null;
                    if (rowMed != null && stock.intValue() <= rowMed.getReorderLevel()) {
                        setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // عمود الحالة: شارة (Badge) خضراء مكتوب فيها نشط، وحمراء مكتوب فيها معطل.
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean active, boolean empty) {
                super.updateItem(active, empty);
                if (empty || active == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(active ? "Active" : "Inactive");
                    badge.getStyleClass().add(active ? "badge-active" : "badge-inactive");
                    setGraphic(badge);
                }
            }
        });

        // عمود الأزرار: زرار تعديل وزرار تعطيل/تفعيل جنب بعض في HBox.
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnToggle = new Button("Toggle");
            private final HBox pane = new HBox(6, btnEdit, btnToggle);

            {
                btnEdit.getStyleClass().add("tbl-btn-edit");
                btnToggle.getStyleClass().add("tbl-btn-toggle");

                btnEdit.setOnAction(e -> {
                    Medicine med = getTableRow().getItem();
                    if (med != null) showMedicineDialog(med);
                });

                btnToggle.setOnAction(e -> {
                    Medicine med = getTableRow().getItem();
                    if (med != null) {
                        try {
                            medicineDAO.setStatus(med.getMedicineId(), !med.isActive());
                            loadMedicines();
                        } catch (SQLException ex) {
                            showError("Failed to update status: " + ex.getMessage());
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    // تحويل اختيارات الفلاتر من العربي للإنجليزي اللي الـ DAO بيفهمه،
    // وبعدين تحميل النتيجة في الجدول.
    private void loadMedicines() {
        try {
            String query = txtSearch.getText();
            String cat = cmbCategoryFilter.getValue();
            if ("All".equals(cat)) cat = "All";

            String status = cmbStatusFilter.getValue();
            String statusParam = null;
            if ("Active".equals(status)) statusParam = "Active";
            else if ("Inactive".equals(status)) statusParam = "Inactive";

            List<Medicine> list = medicineDAO.getMedicines(query, cat, statusParam);
            tblMedicines.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            showError("Failed to load the medicine list: " + e.getMessage());
        }
    }

    @FXML
    // مسح كل الفلاتر والرجوع لعرض الكل.
    public void handleClearFilters() {
        txtSearch.clear();
        cmbCategoryFilter.setValue("All");
        cmbStatusFilter.setValue("All");
        loadMedicines();
    }

    @FXML
    // زرار إضافة دواء جديد: بيفتح نفس النافذة بـ null.
    public void handleNewMedicine() {
        showMedicineDialog(null);
    }

    // نافذة إضافة/تعديل الدواء: GridPane فيه 5 حقول،
    // والتحقق جوه setResultConverter (اسم مطلوب، سعر مش سالب، حد طلب مش سالب).
    // لاحظ: مفيش حقل رصيد — الرصيد بيتحسب من التشغيلات.
    private void showMedicineDialog(Medicine existing) {
        Dialog<Medicine> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add New Medicine" : "Edit Medicine");
        dialog.setHeaderText(existing == null ? "Enter the new medicine details" : "Edit medicine: " + existing.getMedicineName());

        ButtonType btnSaveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 10));

        TextField nameField = new TextField(existing != null ? existing.getMedicineName() : "");
        nameField.setPromptText("Medicine name in Arabic or English");

        ComboBox<String> catBox = new ComboBox<>(FXCollections.observableArrayList(inventoryService.getAllowedCategories()));
        catBox.setValue(existing != null ? existing.getCategory() : inventoryService.getAllowedCategories().get(0));

        TextField barcodeField = new TextField(existing != null && existing.getBarcode() != null ? existing.getBarcode() : "");
        barcodeField.setPromptText("International barcode (optional)");

        TextField priceField = new TextField(existing != null ? existing.getSalePriceEgp().toString() : "0.00");
        priceField.setPromptText("Sale price in EGP");

        TextField reorderField = new TextField(existing != null ? String.valueOf(existing.getReorderLevel()) : "10");
        reorderField.setPromptText("Reorder level");

        grid.add(new Label("Medicine Name: *"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Category: *"), 0, 1);
        grid.add(catBox, 1, 1);
        grid.add(new Label("Barcode:"), 0, 2);
        grid.add(barcodeField, 1, 2);
        grid.add(new Label("Sale Price (EGP): *"), 0, 3);
        grid.add(priceField, 1, 3);
        grid.add(new Label("Reorder Level: *"), 0, 4);
        grid.add(reorderField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnSaveType) {
                try {
                    String name = nameField.getText().trim();
                    if (name.isEmpty()) throw new IllegalArgumentException("Medicine name is required");

                    String barcode = barcodeField.getText().trim();
                    if (barcode.isEmpty()) barcode = null;

                    BigDecimal price = new BigDecimal(priceField.getText().trim());
                    if (price.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Price cannot be negative");

                    int reorder = Integer.parseInt(reorderField.getText().trim());
                    if (reorder < 0) throw new IllegalArgumentException("Reorder level cannot be negative");

                    Medicine med = existing != null ? existing : new Medicine();
                    med.setMedicineName(name);
                    med.setCategory(catBox.getValue());
                    med.setBarcode(barcode);
                    med.setSalePriceEgp(price);
                    med.setReorderLevel(reorder);
                    if (existing == null) med.setActive(true);

                    return med;
                } catch (Exception e) {
                    showError("Invalid input: " + e.getMessage());
                    return null;
                }
            }
            return null;
        });

        // بعد الحفظ: فحص تكرار الباركود، وبعدها إضافة أو تعديل، وبعدها إعادة تحميل الجدول.
        Optional<Medicine> result = dialog.showAndWait();
        result.ifPresent(med -> {
            try {
                if (existing == null) {
                    // فحص إن الباركود مش مستخدم لدواء تاني قبل ما نحفظ.
                    if (med.getBarcode() != null && !medicineDAO.isBarcodeUnique(med.getBarcode(), null)) {
                        showError("This barcode is already registered to another medicine!");
                        return;
                    }
                    medicineDAO.insertMedicine(med);
                } else {
                    if (med.getBarcode() != null && !medicineDAO.isBarcodeUnique(med.getBarcode(), med.getMedicineId())) {
                        showError("This barcode is already registered to another medicine!");
                        return;
                    }
                    medicineDAO.updateMedicine(med);
                }
                loadMedicines();
            } catch (SQLException e) {
                showError("Database error: " + e.getMessage());
            }
        });
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Alert");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
