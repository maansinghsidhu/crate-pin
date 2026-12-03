# كريت بن (CratePin)

**جرد منزلي يعمل دون إنترنت أولاً، وتثبيت تفاعلي على الصور، وتتبع صناديق التخزين برموز QR، ومخطط لوحة القواطع الكهربائية لأندرويد — مع صفر إعلانات وصفر حدود للعناصر.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> قنوات التوزيع: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## الهوية البصرية ومزايا أندرويد الأصلية

مصمم بجمالية **المخطط المعماري وشبكة صانع الملصقات اللمسية** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **السمات**: وضع ورق الرسم الفاتح (Drafting Vellum) والمخطط الكحلي الداكن (Blueprint Navy) مع خطوط مدمجة دون إنترنت (`Space Grotesk` و`Plus Jakarta Sans` و`JetBrains Mono` الجدولي) وتبديل اختياري للألوان الديناميكية Material You.
- **ودجت Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)**: ودجت للشاشة الرئيسية قابل لتغيير الحجم يعرض عدد الصناديق والقواطع والدوائر الحرجة/المفصولة ومسح QR بنقرة واحدة.
- **اختصارات التطبيق**: `مسح QR` و`خريطة القواطع` و`صندوق جديد` (`res/xml/shortcuts.xml`).
- **مستقبل ورقة المشاركة**: شارك أي صورة (`image/*`) من الكاميرا أو المعرض مباشرة إلى كريت بن لتثبيت العناصر أو تشغيل OCR للوحات البيانات.

---

## مقارنة مزايا المجاني مقابل برو

يستخدم كريت بن مستودع `EntitlementRepository` نظيف (`BuildConfig.BILLING_ENABLED = false`) مع محوّل **معاينة المجاني ↔ برو** في الإعدادات لاختبار كل مسار عمل دون إنترنت ودون بيانات فوترة.

### الباقة المجانية (خزنة أساسية بلا حدود)
- **غرف وصناديق وعناصر ولوحات قواطع غير محدودة**: دون سقف الـ 100 عنصر ودون جدار اشتراك.
- **تثبيت تفاعلي على الصور (`InteractivePhotoPinCanvas`)**: كبّر بالإصبعين (`1x–4x`) وحرّك صور الصناديق المفتوحة أو لوحات الأدوات أو علب القواطع، وأسقط دبابيس مرقّمة قابلة للسحب (بإحداثيات معيارية `[0f..1f]`) مباشرة فوق العناصر أو المفاتيح.
- **مخطط لوحة القواطع الكهربائية (`LoadCenterDiagram`)**: مخطط ثنائي الأعمدة لمركز الأحمال يتتبع أرقام الفتحات والأمبير والجهد وعدد الأقطاب وأنواع القواطع (`STANDARD` و`GFCI` و`AFCI` و`DUAL_FUNCTION` و`TWO_POLE_240V` و`MAIN`) والغرف المرتبطة وحالة `ON` / `OFF` / `TRIPPED`.
- **ملصقات QR دون إنترنت وربط ملصقات DIY (`QrPayloadCodec`)**: أنشئ رموز QR بصيغة `cratepin://bin/...` و`cratepin://breaker/...` عبر ZXing، أو امسح واربط الباركود التجاري والملصقات اليدوية (`QR` و`Data Matrix` و`Code 128` و`Code 39` و`EAN-13` و`UPC-A`).
- **نسخ احتياطي محلي ZIP مشفر (`EncryptedVaultCodec`)**: صدّر واستعد الغرف والصناديق والعناصر واللوحات والقواطع والصور المضمنة كأرشيف ZIP محمي بكلمة مرور بتشفير **AES-256-GCM + PBKDF2-HMAC-SHA256** (120,000 تكرار)، أو JSON/ZIP عادي.

### باقة برو (ذكاء اصطناعي 100% على الجهاز وملفات PDF للطباعة والتأمين)
- **مُوسِم الرؤية للصناديق بالذكاء الاصطناعي على الجهاز (`BinVisionTagger`)**: يحلّل صور الصناديق المفتوحة محلياً عبر مطابقة الكلمات المفتاحية لـ OCR واستدلالات اللون/التباين لاقتراح أسماء العناصر والفئات والقيم التقديرية وإحداثيات الدبابيس.
- **OCR للوحات بيانات الأجهزة والأدوات (`ApplianceNameplateParser`)**: يستخرج العلامة التجارية ورقم الطراز والرقم التسلسلي والتصنيف الكهربائي (`V` / `A` / `W`) من لوحات البيانات دون إنترنت تماماً.
- **صفحات ملصقات QR متعددة قابلة للطباعة PDF (`LabelSheetSpec` / `PdfExportEngine`)**: ينشئ ملفات PDF جاهزة للطباعة لقوالب **Avery 5160 (30 ملصقاً)** و**Avery 5163 (10 ملصقات)** و**Avery 5164 (6 ملصقات)** والملصقات **الحرارية 4×6** مع تخطي الخانات المستعملة وملخص المحتويات المضمن.
- **بيان الانتقال وملف PDF لقيمة الاستبدال لتأمين المنزل (`InsuranceReportCalculator` / `PdfExportEngine`)**: يصدّر ملخصات تقييم متعددة الصفحات وتفاصيل الفئات وجداول البنود وأدلة القواطع وفهارس الصور.

---

## الخصوصية ومعمارية النكهتين (Dual-Flavor)

يفصل كريت بن أدوات المصدر المفتوح دون إنترنت (`src/foss/`) عن تكاملات Google Play الاختيارية (`src/play/`) خلف واجهات نظيفة في `src/main/`.

| القدرة | نكهة `foss` (F-Droid / IzzyOnDroid / GitHub) | نكهة `play` (Google Play) |
|---|---|---|
| أذونات الشبكة | **مُزالة (`tools:node="remove"` على `INTERNET` و`ACCESS_NETWORK_STATE`)** | `INTERNET` و`ACCESS_NETWORK_STATE` (للمزامنة الاختيارية فقط) |
| محرك OCR والرؤية | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + احتياطي ZXing** |
| مصادقة الحساب | ملف محلي دون إنترنت فقط (صفر GMS) | Google OAuth اختياري عبر Credential Manager + Firebase Auth |
| المزامنة السحابية | معطلة (`isCloudSyncSupported = false`) | مزامنة اختيارية لبيانات Firestore الوصفية (مع احتياطي المعاينة المحلية عند عدم التهيئة) |
| الإعلانات / المتعقبات | **لا يوجد** | **لا يوجد** |
| بيانات قابلة لإعادة الإنتاج | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### عزل المستأجر وقاعدة البيانات (Play Cloud Sync)
عند تهيئة النسخ الاحتياطي السحابي الاختياري وتسجيل الدخول في نسخة `play`، يفرض كريت بن عزلاً صارماً للمستأجر وقاعدة البيانات:
- **مستأجر Firebase Auth**: `crate-pin-y00ly`
- **قاعدة بيانات Firestore المسماة**: `crate-pin`
- **مسارات مستندات Firestore**: محصورة بصرامة ضمن `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` مع قواعد أمان `ownerUid` غير القابل للتغيير.
- **ضمان الخصوصية**: صفر بيانات تعريف شخصية (PII) أو حقول فوترة في المستندات السحابية. تبقى بيانات الخزنة المحلية 100% دون إنترنت أولاً عند تسجيل الخروج.

### مركز الإعدادات المخصص وإدارة برو
يتضمن كريت بن **مركز إعدادات وحساب** مخصص:
- **تسجيل الدخول / إنشاء حساب اختياري**: Google OAuth سلس عبر Credential Manager + Firebase Auth (البريد وكلمة المرور وGoogle).
- **حذف الحساب**: إنهاء ذاتي كامل للحساب يمسح البيانات السحابية البعيدة بأمان.
- **إدارة خطة كريت بن برو**: محوّل معاينة المجاني ↔ برو وحالة الصلاحية لاختبار وفتح وسم الرؤية بالذكاء الاصطناعي وOCR للوحات البيانات وملفات Avery وThermal QR PDF وتقارير التقييم التأمينية.

---

## البناء والاختبار من المصدر

يتطلب **JDK 17** و**Android SDK Platform 35** (`minSdk = 26` و`compileSdk = 35` و`targetSdk = 35`).

```bash
# بناء ملف FOSS debug APK مفتوح المصدر 100% (صفر تبعيات Google/Firebase)
./gradlew assembleFossDebug

# تشغيل اختبارات الوحدة JVM + Robolectric لنكهة FOSS
./gradlew testFossDebugUnitTest
```

مهام مفيدة إضافية:
- `./gradlew assembleFossRelease` — ملف FOSS APK للإصدار القابل لإعادة الإنتاج
- `./gradlew detekt spotlessCheck lintFossDebug` — التحليل الساكن والتنسيق وفحص Android Lint

---

## الحزمة التقنية

- **اللغة والواجهة**: Kotlin `2.0.21`، Jetpack Compose (BOM `2024.12.01`)، Material 3 + `WindowSizeClass`، Navigation Compose
- **التخزين الدائم**: Room `2.6.1` (KSP)، DataStore Preferences `1.1.1`، Kotlinx Serialization JSON `1.7.3`
- **الكاميرا والرؤية**: CameraX `1.4.2`، ExifInterface، ZXing Core `3.5.3`، Tesseract4Android `4.9.0` (`foss`)، ML Kit Text & Barcode (`play`)
- **التكامل مع النظام**: Jetpack Glance `1.1.1`، Android `PdfDocument`، `FileProvider`، `javax.crypto` (`AES/GCM/NoPadding`)
- **الجودة والأدوات**: Detekt `1.23.7`، Spotless (`ktlint 1.4.1`)، JUnit 4، Robolectric `4.14.1`، Turbine `1.2.0`

---

## الترخيص

مرخص بموجب **Apache License, Version 2.0**. راجع [`LICENSE`](../../LICENSE) للاطلاع على النص الكامل.
