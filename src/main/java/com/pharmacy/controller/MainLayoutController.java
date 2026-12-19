// MainLayoutController.java — المسؤول: عبدالرحمن علي (الجزء 2: التنقل)
//
// كنترولر الإطار العام: القائمة الجانبية اللي بتنقّل بين الست شاشات.
// فكرته: منطقة محتوى واحدة (StackPane) بنستبدل اللي جواها بالشاشة المطلوبة.
// كل زرار في القائمة بينده دالة show... وبتستدعي loadView بالملف المطلوب.
// فيه كمان كاش (HashMap) للشاشات اللي اتحمّلت قبل كده عشان التنقل يبقى أسرع.
// أسئلة متوقعة: إزاي بتنقّل بين الشاشات من غير ما تفتح نوافذ جديدة؟ إيه StackPane؟ ليه كاش؟

package com.pharmacy.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.util.Callback;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainLayoutController {

    // أزرار القائمة الجانبية: بنحتاجهم عشان نعرف الزرار النشط ونلوّنه.
    @FXML private Button btnDashboard;
    @FXML private Button btnSales;
    @FXML private Button btnMedicines;
    @FXML private Button btnPurchases;
    @FXML private Button btnSuppliers;
    @FXML private Button btnReports;

    @FXML private StackPane contentArea;

    // كاش: بعد ما شاشة تتحمّل مرة، بنحتفظ بها هنا. الـ loadView حاليًا بينده بـ cache=false
    // يعني بيعيد التحميل كل مرة — الكاش موجود وجاهز لو حبينا نشغّله.
    private final Map<String, Node> viewCache = new HashMap<>();
    private Button currentActiveButton;

    @FXML
    // أول ما البرنامج يفتح: نعتبر زرار الداشبورد هو النشط، ونعرض الشاشة.
    public void initialize() {
        currentActiveButton = btnDashboard;
        showDashboard();
    }

    @FXML
    // كل دالة show بتحط الزرار النشط وتحمّل ملف الـ FXML بتاع الشاشة.
    // ست دوال بنفس الشكل: داشبورد، بيع، أدوية، مشتريات، موردين، تقارير.
    public void showDashboard() {
        setActiveButton(btnDashboard);
        loadView("dashboard.fxml", false);
    }

    @FXML
    public void showSales() {
        setActiveButton(btnSales);
        loadView("sales.fxml", false);
    }

    @FXML
    public void showMedicines() {
        setActiveButton(btnMedicines);
        loadView("medicines.fxml", false);
    }

    @FXML
    public void showPurchases() {
        setActiveButton(btnPurchases);
        loadView("purchases.fxml", false);
    }

    @FXML
    public void showSuppliers() {
        setActiveButton(btnSuppliers);
        loadView("suppliers.fxml", false);
    }

    @FXML
    public void showReports() {
        setActiveButton(btnReports);
        loadView("reports.fxml", false);
    }

    // تلوين الزرار النشط: بنشيل كلاس nav-button-active من القديم ونحطه على الجديد.
    // الكلاس ده هو اللي بيعمل اللون في style.css — الكود مش بيلوّن بنفسه.
    private void setActiveButton(Button button) {
        if (currentActiveButton != null) {
            currentActiveButton.getStyleClass().remove("nav-button-active");
        }
        currentActiveButton = button;
        if (!currentActiveButton.getStyleClass().contains("nav-button-active")) {
            currentActiveButton.getStyleClass().add("nav-button-active");
        }
    }

    // قلب التنقل: بيدوّر على الملف جوه resources، وبعدين FXMLLoader بيحمّله.
    // الـ FXMLLoader هو اللي بيعمل الكنترولر وينادي initialize بتاعه.
    // وأخيرًا setAll بتحط الشاشة الجديدة مكان القديمة في منطقة المحتوى.
    private void loadView(String fxmlName, boolean cache) {
        try {
            if (cache && viewCache.containsKey(fxmlName)) {
                contentArea.getChildren().setAll(viewCache.get(fxmlName));
                return;
            }

            URL resource = getClass().getResource("/com/pharmacy/fxml/" + fxmlName);
            if (resource == null) {
                System.err.println("Could not find FXML: " + fxmlName);
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();
            // كل جدول في الشاشة بيتظبط على سياسة العرض المقيّد عشان يتمدد/يتقلص جوه عرض الكارت
            // من غير شريط تمرير أفقي ولا عمود مقصوص.
            applyTableFit(view);

            if (cache) {
                viewCache.put(fxmlName, view);
            }

            contentArea.getChildren().setAll(view);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // بيلف على شجرة عناصر الشاشة وبيحط سياسة العرض المقيّد على كل TableView،
    // فتتلغى الحاجة للتمرير الأفقي وتتقسم الأعمدة على المساحة المتاحة كلها.
    // سياسة عرض مقيّدة بنكتبها بنفسنا: بتوزّع عرض الجدول على الأعمدة بالنسبة والتناسب
    // مع عرض كل عمود المطلوب (prefWidth)، فمفيش شريط تمرير أفقي ولا عمود بيتقص.
    // (سياسة JavaFX الجاهزة CONSTRAINED_RESIZE_POLICY بتساوي بين كل الأعمدة، وده بيقص العناوين.)
    private static boolean fittingTables = false;

    private static final Callback<TableView.ResizeFeatures, Boolean> FIT_TO_WIDTH = features -> {
        TableView<?> table = features.getTable();
        List<? extends TableColumn<?, ?>> columns = table.getVisibleLeafColumns();
        if (fittingTables || columns.isEmpty()) {
            return false;
        }
        // بنسيب هامش صغير (4px) عشان ما يظهرش شريط تمرير أفقي بسبب فرق تقريب واحد بكسل.
        double available = table.getWidth() - 4;
        if (available <= 0) {
            return false;
        }
        double totalPref = 0;
        for (TableColumn<?, ?> column : columns) {
            totalPref += baseWidth(column);
        }
        if (totalPref <= 0) {
            return false;
        }
        double factor = available / totalPref;
        fittingTables = true;
        try {
            double used = 0;
            for (int i = 0; i < columns.size(); i++) {
                TableColumn<?, ?> column = columns.get(i);
                double target;
                if (i == columns.size() - 1) {
                    // العمود الأخير بياخد الباقي بالظبط، فمجموع العرض بيساوي المساحة المتاحة.
                    target = available - used;
                } else {
                    target = Math.floor(baseWidth(column) * factor);
                }
                target = Math.max(target, column.getMinWidth());
                used += target;
                column.setPrefWidth(target);
            }
        } finally {
            fittingTables = false;
        }
        return true;
    };

    // العرض الأصلي للعمود زي ما هو مكتوب في ملف الـ FXML.
    private static double baseWidth(TableColumn<?, ?> column) {
        Object base = column.getUserData();
        return base instanceof Double ? (Double) base : column.getPrefWidth();
    }

    private static void applyTableFit(Node root) {
        if (root == null) {
            return;
        }
        if (root instanceof TableView<?> table) {
            // بنحفظ عرض كل عمود الأصلي في userData، والسياسة بتشتغل منه كل مرة،
            // فالنتائج ثابتة ومش بتتراكم مع كل إعادة رسم.
            for (TableColumn<?, ?> column : table.getColumns()) {
                column.setUserData(column.getPrefWidth());
            }
            table.setColumnResizePolicy(FIT_TO_WIDTH);
            return;
        }
        // الحاويات اللي بتحتفظ بمحتواها برة قائمة الأولاد العادية (ScrollPane و TabPane)
        // لازم نتخطاها بندخل على المحتوى نفسه.
        if (root instanceof ScrollPane scrollPane) {
            applyTableFit(scrollPane.getContent());
            return;
        }
        if (root instanceof TabPane tabPane) {
            for (Tab tab : tabPane.getTabs()) {
                applyTableFit(tab.getContent());
            }
            return;
        }
        if (root instanceof TitledPane titledPane) {
            applyTableFit(titledPane.getContent());
            return;
        }
        if (root instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyTableFit(child);
            }
        }
    }
}
