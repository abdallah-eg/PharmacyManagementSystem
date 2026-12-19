// DashboardController.java — المسؤول: عبدالله أحمد عبدالمنعم الشامي (الجزء 3)
//
// كنترولر أول شاشة بتظهر لما البرنامج يفتح — "وش" المشروع قدام الدكتور.
// الشاشة مش بتخزّن أي حاجة: بتسأل ReportDAO 5 أسئلة وتعرض الإجابة:
// 4 كروت أرقام + رسم بياني لآخر 7 أيام + جدول نواقص + جدول صلاحيات.
// أسئلة متوقعة: إزاي الكروت بتتحدث؟ إزاي الرسم البياني بيربط بالبيانات؟ إيه TableCell المخصص؟

package com.pharmacy.controller;

import java.util.Locale;

import com.pharmacy.dao.ReportDAO;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class DashboardController {

    // الكروت الأربعة: 4 Labels بيروح لهم الأرقام من refreshDashboard.
    @FXML private Label lblTotalMedicines;
    @FXML private Label lblTotalStock;
    @FXML private Label lblTodaySales;
    @FXML private Label lblLowStockCount;

    // الرسم البياني: BarChart بمحور أفقي نصي (التاريخ) ومحور رأسي رقمي (المبيعات).
    @FXML private BarChart<String, Number> salesBarChart;

    @FXML private TableView<ReportDAO.LowStockItem> tblLowStock;
    @FXML private TableColumn<ReportDAO.LowStockItem, String> colLowName;
    @FXML private TableColumn<ReportDAO.LowStockItem, Number> colLowStock;
    @FXML private TableColumn<ReportDAO.LowStockItem, Number> colLowLimit;

    @FXML private TableView<ReportDAO.BatchAlert> tblExpiry;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colExpName;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colExpBatch;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colExpDate;
    @FXML private TableColumn<ReportDAO.BatchAlert, Number> colExpRemaining;
    @FXML private TableColumn<ReportDAO.BatchAlert, String> colExpStatus;

    // كل الأرقام جاية من ReportDAO — الكنترولر مش بيكتب SQL.
    private final ReportDAO reportDAO = new ReportDAO();

    @FXML
    // أول ما الشاشة تتحمّل: تجهيز الجدولين وبعدين تحميل الأرقام.
    public void initialize() {
        // محور الأرقام في الرسم البياني: أرقام إنجليزية دايمًا، مهما كانت لغة النظام.
        NumberAxis yAxis = (NumberAxis) salesBarChart.getYAxis();
        yAxis.setTickLabelFormatter(new StringConverter<Number>() {
            @Override
            public String toString(Number value) {
                return value == null ? "" : String.format(Locale.US, "%.1f", value.doubleValue());
            }

            @Override
            public Number fromString(String text) {
                return null;
            }
        });

        setupLowStockTable();
        setupExpiryTable();
        refreshDashboard();
    }

    // جدول النواقص: ربط الأعمدة + تلوين الرصيد: أحمر لو صفر، برتقالي لو ناقص.
    private void setupLowStockTable() {
        colLowName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().medicineName()));
        colLowStock.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().sellableStock()));
        colLowLimit.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().reorderLevel()));
        
        // تلوين الرصيد في جدول النواقص: أحمر لو صفر، وبرتقالي لو لسه فيه رصيد بس أقل من حد إعادة الطلب.
        colLowStock.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.toString());
                    if (item.intValue() == 0) {
                        setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #d97706; -fx-font-weight: bold;");
                    }
                }
            }
        });
    }

    // جدول الصلاحيات: عمود الحالة بيتحوّل لباجد (منتهي/قريب الانتهاء) بدل نص إنجليزي.
    private void setupExpiryTable() {
        colExpName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().medicineName()));
        colExpBatch.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().batchNumber()));
        colExpDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().expiryDate()));
        colExpRemaining.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().remainingQuantity()));
        colExpStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status()));

        colExpStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label();
                    if ("EXPIRED".equalsIgnoreCase(status)) {
                        badge.setText("Expired");
                        badge.getStyleClass().add("badge-expired");
                    } else {
                        badge.setText("Expiring");
                        badge.getStyleClass().add("badge-warning");
                    }
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
    }

    @FXML
    // الدالة اللي بتشتغل عند فتح الشاشة وعند الضغط على "تحديث البيانات":
    //  1) تجيب الأرقام الأربعة وتكتبها في الكروت.
    //  2) تفضّي الرسم البياني وتضيف سلسلة جديدة لآخر 7 أيام.
    //  3) تحمّل جدول النواقص وجدول الصلاحيات (90 يوم).
    public void refreshDashboard() {
        try {
            // 1) الأرقام الأربعة: عدد الأدوية، إجمالي الرصيد الصالح للبيع، مبيعات النهاردة، وعدد النواقص.
            ReportDAO.DashboardKPIs kpis = reportDAO.getDashboardKPIs();
            lblTotalMedicines.setText(String.format(Locale.US, "%,d", kpis.totalMedicines()));
            lblTotalStock.setText(String.format(Locale.US, "%,d", kpis.totalSellableStock()));
            lblTodaySales.setText(String.format(Locale.US, "%,.2f EGP", kpis.todaySalesEgp()));
            lblLowStockCount.setText(String.format(Locale.US, "%,d", kpis.lowStockCount()));

            // 2) الرسم البياني: مبيعات آخر 7 أيام.
            salesBarChart.getData().clear();
            // الرسم: بنلف على الأيام السبعة ونضيف نقطة لكل يوم، والتاريخ بيتقصّر لـ MM-dd
            // عشان يبان تحت العمود من غير زحمة.
            Map<String, BigDecimal> chartMap = reportDAO.getLast7DaysSalesChartData();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Daily Sales");
            for (Map.Entry<String, BigDecimal> entry : chartMap.entrySet()) {
                // بنقصّر التاريخ لشكل MM-dd بس، عشان يبان تحت العمود من غير زحمة.
                String dateLabel = entry.getKey().length() >= 10 ? entry.getKey().substring(5) : entry.getKey();
                series.getData().add(new XYChart.Data<>(dateLabel, entry.getValue().doubleValue()));
            }
            salesBarChart.getData().add(series);

            // 3) الجدولين: النواقص والصلاحيات القريبة من الانتهاء.
            // تحميل الجدولين: النواقص والصلاحيات، وكل واحد فيهم ObservableList عشان يظهر فورًا.
            List<ReportDAO.LowStockItem> lowStockList = reportDAO.getLowStockMedicines();
            tblLowStock.setItems(FXCollections.observableArrayList(lowStockList));

            List<ReportDAO.BatchAlert> expiryList = reportDAO.getExpirationAlerts(90);
            tblExpiry.setItems(FXCollections.observableArrayList(expiryList));

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
