package com.pharmacy;

import java.util.Locale;
// الملف ده في نفس الباكيدج الرئيسي، وهو الملف اللي بيتشغل فعليًا على ويندوز.

// الكلاس ده صغير جدًا بس ليه سبب مهم، وده سؤال مناقشة جاهز:
// لو شغّلت كلاس بيمتد من Application وهو مش على الـ module-path،
// JavaFX بيطلع خطأ اسمه JavaFX runtime components are missing.
// الحل: كلاس عادي ما بيمتدش من Application بينده MainApp.main، فالتحميل بيبقى عادي والخطأ ما يظهرش.
// وهو ده اللي مكتوب في pom.xml كـ mainClass.
public class Launcher {
// كلاس عادي، وما بيمتدش من Application بقصد، وده اللي بيمنع الخطأ اللي فوق.
    public static void main(String[] args) {
    // main بتاعة التشغيل، وهي أول حاجة بتتنفذ لما المستخدم يدوس على run.bat.
        // بنثبّت لغة البرنامج على الإنجليزية (أمريكا) قبل أي حاجة، عشان الأرقام والتواريخ
        // تطلع 123 و2026-12-19 حتى لو الويندوز نفسه عربي.
        Locale.setDefault(Locale.US);
        Locale.setDefault(Locale.Category.FORMAT, Locale.US);
        MainApp.main(args);
        // بننده على MainApp.main، وهي اللي هتبدأ JavaFX من جوه.
        // لو الدكتور سأل: إيه فايدة Launcher؟ فصل التشغيل عن كلاس JavaFX عشان نتخطى مشكلة الـ runtime components.
    }
}
