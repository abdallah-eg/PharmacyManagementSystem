// الملف ده نسخة قديمة مكررة من MainApp.java، وما بيتشغلش في البرنامج.
// التشغيل بيمشي: run.bat ← Launcher ← MainApp.
// لو الدكتور سأل: إيه ده؟ ده ملف قديم من أول نسخة، والملف الفعلي هو MainApp.java، وسيبته في المشروع عشان ما نغيرش حاجة في آخر يوم.
package com.pharmacy;
// الملف في نفس الباكيدج الرئيسي، واسمه App، ومش هو نقطة التشغيل.

import com.pharmacy.database.Database;
// نفس الاستيراد بتاع MainApp: الداتابيز وكلاسات JavaFX.
import javafx.application.Application;
// Application برضه، بس الكلاس ده مش مستخدم في التشغيل.
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {
// كلاس App، ومفيش حاجة في البرنامج بتناديه.

    @Override
    public void init() {
    // init بنفس فكرة MainApp: تجهيز الداتابيز قبل الواجهة.
        // Initialize SQLite embedded database, tables, and seed data
        Database.initializeDatabase();
        // نفس نداء تجهيز الداتابيز.
    }

    @Override
    public void start(Stage primaryStage) {
    // start بنفس فكرة MainApp: تحميل الشاشة وعرضها.
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/pharmacy/fxml/main-layout.fxml"));
            // نفس تحميل ملف main-layout.fxml، والفرق إنه بيستخدم App.class بدل getClass.
            Parent root = loader.load();
            // نفس تحويل الملف لشجرة عناصر.

            Scene scene = new Scene(root, 1220, 800);
            // نفس مقاس النافذة.
            scene.getStylesheets().add(App.class.getResource("/com/pharmacy/css/style.css").toExternalForm());
            // نفس ملف التصميم.

            primaryStage.setTitle("نظام إدارة الصيدلية المتكامل — PharmaCare Desktop (FEFO Community Edition)");
            // نفس عنوان النافذة.
            primaryStage.setMinWidth(1080);
            // نفس أقل عرض.
            primaryStage.setMinHeight(700);
            // نفس أقل ارتفاع.
            primaryStage.setScene(scene);
            // نفس تركيب الـ Scene.
            primaryStage.show();
            // نفس عرض النافذة.

        } catch (IOException e) {
        // نفس مسك غلط التحميل.
            System.err.println("Failed to load application layout: " + e.getMessage());
            // نفس رسالة الغلط.
            e.printStackTrace();
            // نفس طباعة التفاصيل.
        }
    }

    public static void main(String[] args) {
    // main موجودة هنا كمان، بس البرنامج ما بيوصلهاش، لأن pom.xml بيشغّل Launcher.
        launch(args);
        // نفس نداء launch، وده اللي كان بيشتغل في النسخة القديمة.
    }
}
