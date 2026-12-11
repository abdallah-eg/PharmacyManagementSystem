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
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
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

            if (cache) {
                viewCache.put(fxmlName, view);
            }

            contentArea.getChildren().setAll(view);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
