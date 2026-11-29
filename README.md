# مصروفي 📒 — تطبيق أندرويد لتتبع المصاريف الشخصية

تطبيق سريع وبسيط: بتحط رصيدك أو ميزانيتك (أسبوعية / شهرية)، وبتسجّل أي مصروف في ثواني،
والتطبيق يقولك **المتبقي الآن** بالظبط وهل وضعك آمن ولا قرّب يخلص.
كل البيانات محفوظة على جهازك (Offline First) — مفيش حساب ولا إنترنت.

---

## ⭐ أهم حاجة: إزاي تبني الـ APK من GitHub (من غير Android Studio)

### 1) ارفع المشروع على GitHub
اعمل ريبو جديد (**Private** أفضل) ثم اختار واحدة:

**أ) من المتصفح (من غير أي أدوات)**
1. فك ضغط الـ zip. هتلاقي جواه `settings.gradle.kts` وفولدر `app` وفولدر `.github`.
2. في الريبو: **Add file ▸ Upload files** ثم اسحب **محتويات** الفولدر (مش الـ zip نفسه).
   - على الماك: `Cmd + Shift + .` بيظهّر الفولدرات المخفية (`.github`).
3. اضغط **Commit changes**.
4. تأكد إن الملف `.github/workflows/build.yml` ظاهر في الريبو. لو مش ظاهر: **Add file ▸ Create new file**،
   اكتب في الاسم `.github/workflows/build.yml` والصق محتوى الملف من المشروع.

**ب) من الـ Terminal (ويندوز/ماك)**
```bash
cd مسار-الفولدر-بعد-فك-الضغط
git init
git add .
git commit -m "Masroof first version"
git branch -M main
git remote add origin https://github.com/USERNAME/REPO.git
git push -u origin main
```

### 2) استنى الـ Build (حوالي 4–8 دقايق أول مرة)
- ادخل تبويب **Actions** ▸ هتلاقي **Build Android APK** شغال تلقائياً.
- لو مش شغال: **Actions ▸ Build Android APK ▸ Run workflow**.

### 3) نزّل الـ APK
- افتح آخر Run ناجح (علامة ✅) ▸ تحت **Artifacts** نزّل **Masroof-APK** ▸ فك الضغط ▸ `Masroof.apk`.
- أو لو عايز لينك تحميل مباشر: اعمل Tag بالشكل `v1.0`
  ```bash
  git tag v1.0
  git push origin v1.0
  ```
  وهتلاقي الـ APK جاهز في **Releases** (من الموبايل مباشرة).

### 4) ثبّته
افتح الـ APK على الموبايل/التابلت ▸ اسمح بالتثبيت من المصدر ده ▸ **Install**.

### 5) التحديثات
أي تعديل تعمله وترفعه = Build جديد. الـ APK الجديد بيتثبّت **فوق القديم وبياناتك محفوظة**،
لأن المشروع موقّع بمفتاح ثابت (`app/masroof.keystore`) ورقم الإصدار بيزيد تلقائياً.
> المفتاح موجود في الريبو عشان البناء يشتغل لوحده، فخلّي الريبو **Private**.
> قبل ما تمسح التطبيق أو تثبّت نسخة موقّعة بمفتاح تاني: اعمل **نسخ احتياطي** من الإعدادات.

---

## المميزات
- **3 أنظمة**: رصيد كلي / ميزانية أسبوعية / ميزانية شهرية.
- **الشاشة الرئيسية**: "المتبقي الآن" بخط كبير + مؤشر الحالة (آمن / انتبه / قرّب يخلص / خلص)
  + إجمالي الميزانية + إجمالي المصروف + **صرفت النهاردة** + المتاح يومياً (في الأسبوعي/الشهري).
- **تسجيل في أقل من 3 خطوات**: لوحة أرقام كبيرة ← (اختياري) تصنيف أو ملاحظة ← حفظ. وتقدر تختار "أمس".
- **إضافة دخل / رصيد** بنفس السهولة.
- **تراجع (Undo)** بعد أي إضافة أو حذف أو تعديل.
  ضغطة = تعديل، **ضغطة مطولة** = قايمة (تعديل/حذف)، **سحب** = حذف.
- **تصنيفات جاهزة** (أكل ومشروبات، مواصلات، خروج وترفيه، مستلزمات، أخرى) + تصنيفات مخصصة بإيموجي.
- **فترة جديدة (تصفير)** مع اختيار ترحيل المتبقي، والسجل القديم بيفضل محفوظ (تبويب "كل الفترات").
- **نسخ احتياطي JSON** + استرجاع + **تصدير CSV** لفتحه في Excel.
- **تذكير لطيف** نهاية اليوم (اختياري، إشعار بدون صوت).
- واجهة **عربية RTL** بالكامل، **وضع ليلي افتراضي** وزر سريع للتبديل، وتتظبط على التابلت.

## التقنيات
| الجزء | المستخدم |
|---|---|
| اللغة والواجهة | Kotlin 2.0.21 + Jetpack Compose + Material 3 |
| قاعدة البيانات | Room 2.6.1 (SQLite محلي) + KSP |
| الإعدادات | DataStore Preferences |
| التذكير | WorkManager + إشعار محلي |
| البناء | Gradle 8.11.1 · Android Gradle Plugin 8.7.3 · JDK 17 |
| الإصدارات | minSdk 26 (أندرويد 8.0+) · targetSdk / compileSdk 35 |

## هيكل المشروع
```
.github/workflows/build.yml      ← بناء الـ APK على GitHub Actions
gradle/libs.versions.toml        ← إصدارات المكتبات كلها
app/build.gradle.kts             ← إعدادات التطبيق والتوقيع
app/masroof.keystore             ← مفتاح التوقيع الثابت
app/src/main/java/com/masroof/app/
  MainActivity.kt, MainViewModel.kt
  data/      Entities, Daos, AppDatabase (Room) · SettingsStore (DataStore)
             Calc.kt (حسابات الميزانية) · Format.kt (الأرقام والتواريخ) · Backup.kt (JSON/CSV)
  reminder/  Reminder.kt (تذكير نهاية اليوم)
  ui/        Theme · Components · Root (التنقل + Snackbar/Undo)
             HomeScreen · AddEditScreen (لوحة الأرقام) · HistoryScreen · SettingsScreen · SetupScreen · Dialogs
```

## البناء على جهازك (اختياري)
**Android Studio (Ladybug أو أحدث):** `File ▸ Open` ▸ اختار الفولدر ▸ استنى الـ Sync ▸ `Run`.
**من الـ Terminal:** محتاج JDK 17 و Android SDK و Gradle 8.11.1:
```bash
gradle wrapper --gradle-version 8.11.1   # مرة واحدة بتعمل gradlew
./gradlew assembleRelease                # الناتج: app/build/outputs/apk/release/app-release.apk
```

## تخصيص سريع
- **اسم التطبيق**: `app/src/main/res/values/strings.xml`.
- **العملة**: من الإعدادات جوه التطبيق (الافتراضي `ج.م`).
- **الألوان**: `ui/Theme.kt`.
- **خط عربي مخصص** (Cairo / Tajawal): حط ملف `.ttf` في `res/font` وعرّف `FontFamily` في `ui/Theme.kt`.
- **APK أصغر**: في `app/build.gradle.kts` غيّر `isMinifyEnabled` للـ release إلى `true`.
- **تغيير اسم الحزمة** (`com.masroof.app`): غيّره في `namespace` و `applicationId` وفي أسماء فولدرات `java/`.

## لو الـ Build فشل
1. افتح الـ Run الفاشل ▸ الخطوة الحمرا ▸ انسخ آخر 30–40 سطر من اللوج.
2. ابعتهم لـ Claude وهيتصلّح بسرعة.

| المشكلة | الحل |
|---|---|
| `Build` مش بيشتغل أصلاً | تأكد إن `.github/workflows/build.yml` موجود، أو شغّله يدوي من **Run workflow** |
| فشل في تحميل مكتبات | غالباً مشكلة شبكة مؤقتة: **Re-run all jobs** |
| "App not installed" على الموبايل | فيه نسخة قديمة بتوقيع مختلف: اعمل نسخة احتياطية ▸ امسحها ▸ ثبّت الجديدة ▸ استرجع النسخة |
| التذكير مش بيوصل على هواوي/شاومي | فعّل **التشغيل التلقائي** واستثنِ التطبيق من **توفير الطاقة** |
