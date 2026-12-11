package com.pharmacy;
// الملف ده في باكيدج com.pharmacy الرئيسي، وده مكان نقطة تشغيل البرنامج.

import com.pharmacy.database.Database;
// بنحتاج Database عشان نجهز الجداول والبيانات قبل ما أي شاشة تفتح.
import javafx.application.Application;
// Application هو كلاس JavaFX الأساسي اللي أي برنامج JavaFX بيمتد منه.
import javafx.fxml.FXMLLoader;
// FXMLLoader هو اللي بيقرا ملف الـ FXML ويحوله لشاشة فيها عناصر حقيقية.
import javafx.scene.Parent;
// Parent هو أصل كل عناصر الواجهة، وبنستخدمه كنوع عام لجذر الشاشة.
import javafx.scene.Scene;
// Scene هي الحاوية اللي بتشيل العناصر، وهي اللي بتتحط جوه النافذة.
import javafx.stage.Stage;
// Stage هي النافذة نفسها اللي المستخدم بيشوفها على الشاشة.

import java.io.IOException;
// IOException بنمسكها لو ملف الـ FXML أو ملف الـ CSS مش موجود أو مش قادر يتقرا.

public class MainApp extends Application {
// الكلاس ده هو نقطة تشغيل JavaFX، وهو اللي بيبدأ دورة حياة البرنامج.

    // الـ init بتتنفذ قبل ما أي واجهة تظهر، ودي المكان الصح لتجهيز الداتابيز.
    @Override
    public void init() {
    // ميثود init موجودة في Application وبنعيد تعريفها هنا، وبتتنفذ مرة واحدة قبل start.
        // Initialize SQLite tables, indexes, and seed sample data
        Database.initializeDatabase();
        // بنجهز الداتابيز: بنعمل الجداول والفهارس، ولو أول تشغيل بنحط البيانات التجريبية.
        // لو الدكتور سأل: ليه التجهيز هنا مش في start؟ عشان لو حصل في start الشاشة تكون بدأت تقرا من جداول لسه ما اتعملتش.
    }

    @Override
    // start بتتنفذ بعد init، ودي اللي بتبني الواجهة وتفتح النافذة.
    public void start(Stage primaryStage) {
    // الـ Stage اللي بتيجي هنا هي النافذة الرئيسية اللي JavaFX بيعملها لنا.
        try {
        // بنحط كل كود الواجهة جوه try، لأن تحميل الملفات ممكن يفشل.
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/pharmacy/fxml/main-layout.fxml"));
            // بنحمل ملف main-layout.fxml من الريسورسز، وهو الإطار العام اللي فيه القائمة الجانبية ومنطقة المحتوى.
            // لو الدكتور سأل: إيه الـ FXML؟ ملف XML بيوصف شكل الشاشة بدل ما نبنيها بكود، والـ Controller هو اللي بيربطه بالكود.
            Parent root = loader.load();
            // load بتحول الملف لشجرة عناصر جاهزة للعرض.

            Scene scene = new Scene(root, 1220, 800);
            // بنعمل Scene بمقاس 1220×800، يعني عرض وارتفاع النافذة الابتدائي.
            scene.getStylesheets().add(getClass().getResource("/com/pharmacy/css/style.css").toExternalForm());
            // بنضيف ملف التصميم style.css على الشاشة كلها، وهو اللي بيدي الألوان والخطوط والأشكال.

            primaryStage.setTitle("نظام إدارة الصيدلية المتكامل — PharmaCare Desktop (FEFO Community Edition)");
            // عنوان النافذة اللي بيظهر في الشريط العلوي.
            primaryStage.setMinWidth(1080);
            // أقل عرض مسموح، عشان الجداول ما تتصغرش لدرجة تخرب الشكل.
            primaryStage.setMinHeight(700);
            // أقل ارتفاع مسموح، لنفس السبب.
            primaryStage.setScene(scene);
            // بنحط الـ Scene جوه النافذة.
            primaryStage.show();
            // بنعرض النافذة، ومن اللحظة دي المستخدم بيشوف البرنامج.

        } catch (IOException e) {
        // لو أي ملف فشل في التحميل، بنمسك الغلط هنا.
            System.err.println("Failed to load application layout: " + e.getMessage());
            // بنطبع رسالة قصيرة تقول إن الشاشة ما حملتش.
            e.printStackTrace();
            // وبنطبع تفاصيل الغلط كاملة للمتابعة.
        }
    }

    public static void main(String[] args) {
    // main هي نقطة البداية العادية لأي برنامج Java.
        launch(args);
        // launch هي اللي بتبدأ دورة حياة JavaFX: بتنادي init وبعدها start.
        // لو الدكتور سأل: إحنا بنشغل البرنامج من Launcher مش من هنا، ليه؟ عشان نتفادى خطأ JavaFX runtime components are missing.
    }
}
