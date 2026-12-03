# क्रेटपिन (CratePin)

**Android के लिए ऑफ़लाइन-प्रथम होम इन्वेंटरी, इंटरैक्टिव फ़ोटो पिनिंग, QR स्टोरेज बिन ट्रैकर और सर्किट ब्रेकर पैनल मैपर — शून्य विज्ञापन और शून्य आइटम सीमा के साथ।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> वितरण चैनल: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## विज़ुअल पहचान और नेटिव Android सुविधाएँ

**आर्किटेक्चरल ब्लूप्रिंट और स्पर्शनीय लेबल-मेकर ग्रिड** सौंदर्यशास्त्र के साथ डिज़ाइन किया गया ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **थीम**: ड्राफ़्टिंग वेलम (लाइट) और ब्लूप्रिंट नेवी (डार्क), बंडल किए गए ऑफ़लाइन फ़ॉन्ट (`Space Grotesk`, `Plus Jakarta Sans`, सारणीबद्ध `JetBrains Mono`) और वैकल्पिक Material You डायनामिक रंग टॉगल के साथ।
- **Jetpack Glance विजेट (`QuickBoxBreakerWidgetReceiver`)**: स्टोरेज बिन व ब्रेकर गिनती, महत्वपूर्ण/ट्रिप्ड सर्किट अलर्ट और 1-टैप QR स्कैन लॉन्च दिखाने वाला आकार बदलने योग्य होम स्क्रीन विजेट।
- **ऐप शॉर्टकट**: `बिन QR स्कैन`, `ब्रेकर मैप` और `नया बिन` (`res/xml/shortcuts.xml`)।
- **शेयर शीट रिसीवर**: आइटम पिन करने या नेमप्लेट OCR चलाने के लिए कैमरे या गैलरी से कोई भी छवि (`image/*`) सीधे क्रेटपिन में साझा करें।

---

## मुफ़्त बनाम प्रो सुविधा तुलना

क्रेटपिन एक साफ़ `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) का उपयोग करता है जिसमें सेटिंग्स के अंदर रनटाइम **मुफ़्त ↔ प्रो पूर्वावलोकन** स्विचर है, ताकि हर कार्यप्रवाह को बिलिंग क्रेडेंशियल के बिना ऑफ़लाइन परखा जा सके।

### मुफ़्त टियर (असीमित मूल वॉल्ट)
- **असीमित कमरे, बिन, आइटम और ब्रेकर पैनल**: न कोई 100-आइटम सीमा, न कोई सदस्यता दीवार।
- **इंटरैक्टिव फ़ोटो पिनिंग (`InteractivePhotoPinCanvas`)**: खुले टोट, पेगबोर्ड या ब्रेकर बॉक्स की फ़ोटो को पिंच-टू-ज़ूम (`1x–4x`) और पैन करें तथा सीधे आइटम या स्विच पर ड्रैग करने योग्य क्रमांकित पिन (`[0f..1f]` सामान्यीकृत निर्देशांक) लगाएँ।
- **सर्किट ब्रेकर पैनल मैपर (`LoadCenterDiagram`)**: स्लॉट नंबर, एम्प्स, वोल्टेज, पोल संख्या, ब्रेकर प्रकार (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), संबद्ध कमरे और `ON` / `OFF` / `TRIPPED` स्थिति ट्रैक करने वाला दो-कॉलम इलेक्ट्रिकल पैनल आरेख।
- **ऑफ़लाइन QR लेबल और DIY स्टिकर बाइंडिंग (`QrPayloadCodec`)**: ZXing से `cratepin://bin/...` और `cratepin://breaker/...` QR कोड बनाएँ, या मौजूदा रिटेल बारकोड / DIY स्टिकर (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`) स्कैन कर जोड़ें।
- **एन्क्रिप्टेड स्थानीय ZIP बैकअप (`EncryptedVaultCodec`)**: कमरों, बिन, आइटम, पैनल, ब्रेकर और एम्बेडेड फ़ोटो को पासवर्ड-सुरक्षित **AES-256-GCM + PBKDF2-HMAC-SHA256** (120,000 इटरेशन) ZIP संग्रह या सादे JSON/ZIP में एक्सपोर्ट व रीस्टोर करें।

### प्रो टियर (100% ऑन-डिवाइस AI और प्रिंट/बीमा PDF)
- **ऑन-डिवाइस AI बिन विज़न टैगर (`BinVisionTagger`)**: OCR कीवर्ड मिलान और रंग/कंट्रास्ट ह्यूरिस्टिक्स से खुले बिन की फ़ोटो का डिवाइस पर विश्लेषण कर आइटम लेबल, श्रेणी, अनुमानित मूल्य और पिन निर्देशांक सुझाता है।
- **उपकरण और टूल नेमप्लेट OCR (`ApplianceNameplateParser`)**: उपकरणों की नेमप्लेट से ब्रांड, मॉडल नंबर, सीरियल नंबर और इलेक्ट्रिकल रेटिंग (`V` / `A` / `W`) पूरी तरह ऑफ़लाइन निकालता है।
- **प्रिंट करने योग्य मल्टी-अप QR लेबल शीट PDF (`LabelSheetSpec` / `PdfExportEngine`)**: उपयोग किए गए स्लॉट छोड़ने के विकल्प और बिन सामग्री सारांश के साथ **Avery 5160 (30-अप)**, **Avery 5163 (10-अप)**, **Avery 5164 (6-अप)** और **थर्मल 4×6** लेबल के लिए प्रिंट-तैयार PDF बनाएँ।
- **शिफ्टिंग सूची और गृह बीमा प्रतिस्थापन-मूल्य PDF (`InsuranceReportCalculator` / `PdfExportEngine`)**: श्रेणी सारांश, आइटम सूची, ब्रेकर निर्देशिका और फ़ोटो इंडेक्स वाला बहु-पृष्ठ मूल्यांकन दस्तावेज़ एक्सपोर्ट करें।

---

## गोपनीयता और ड्यूल-फ़्लेवर आर्किटेक्चर

क्रेटपिन ओपन-सोर्स ऑफ़लाइन टूलिंग (`src/foss/`) को वैकल्पिक Google Play एकीकरण (`src/play/`) से साफ़ `src/main/` इंटरफ़ेस के पीछे अलग रखता है।

| क्षमता | `foss` फ़्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ़्लेवर (Google Play) |
|---|---|---|
| नेटवर्क अनुमतियाँ | **हटाई गईं (`INTERNET` और `ACCESS_NETWORK_STATE` पर `tools:node="remove"`)** | `INTERNET` और `ACCESS_NETWORK_STATE` (केवल ऑप्ट-इन सिंक) |
| OCR और विज़न इंजन | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing फ़ॉलबैक** |
| खाता प्रमाणीकरण | केवल स्थानीय ऑफ़लाइन प्रोफ़ाइल (शून्य GMS) | Credential Manager + Firebase Auth से वैकल्पिक Google OAuth |
| क्लाउड सिंक | अक्षम (`isCloudSyncSupported = false`) | वैकल्पिक ऑप्ट-इन Firestore मेटाडेटा सिंक (अनप्रोविजन्ड होने पर स्थानीय फ़ॉलबैक) |
| विज्ञापन / ट्रैकर | **कोई नहीं** | **कोई नहीं** |
| रिप्रोड्यूसिबल मेटाडेटा | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### टेनेंट और डेटाबेस अलगाव (Play क्लाउड सिंक)
`play` बिल्ड में वैकल्पिक क्लाउड बैकअप कॉन्फ़िगर होने पर क्रेटपिन कड़ा अलगाव लागू करता है:
- **Firebase Auth टेनेंट**: `crate-pin-y00ly`
- **नामित Firestore डेटाबेस**: `crate-pin`
- **Firestore दस्तावेज़ पथ**: अपरिवर्तनीय `ownerUid` सुरक्षा नियमों के साथ कड़ाई से `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` के अंतर्गत।
- **गोपनीयता गारंटी**: क्लाउड दस्तावेज़ों में शून्य PII या बिलिंग फ़ील्ड। साइन आउट रहने पर स्थानीय वॉल्ट 100% ऑफ़लाइन-प्रथम रहता है।

### समर्पित सेटिंग्स हब और प्रो प्रबंधन
क्रेटपिन में एक समर्पित **सेटिंग्स और खाता हब** शामिल है:
- **वैकल्पिक साइन-इन / साइन-अप**: Credential Manager + Firebase Auth (ईमेल/पासवर्ड और Google) द्वारा सहज Google OAuth।
- **खाता हटाना**: रिमोट क्लाउड डेटा को सुरक्षित रूप से मिटाने के लिए पूर्ण सेल्फ़-सर्विस खाता समाप्ति।
- **क्रेटपिन प्रो प्लान प्रबंधन**: AI बिन विज़न टैगिंग, नेमप्लेट OCR, मल्टी-अप Avery/थर्मल QR PDF और बीमा मूल्यांकन रिपोर्ट आज़माने व अनलॉक करने के लिए रनटाइम मुफ़्त ↔ प्रो स्विच।

---

## सोर्स से बिल्ड और टेस्ट करें

**JDK 17** और **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`) आवश्यक है।

```bash
# 100% ओपन-सोर्स FOSS डीबग APK बिल्ड करें (शून्य Google/Firebase निर्भरता)
./gradlew assembleFossDebug

# FOSS फ़्लेवर के लिए JVM + Robolectric यूनिट टेस्ट चलाएँ
./gradlew testFossDebugUnitTest
```

अन्य उपयोगी कार्य:
- `./gradlew assembleFossRelease` — रिप्रोड्यूसिबल रिलीज़ FOSS APK
- `./gradlew detekt spotlessCheck lintFossDebug` — स्टैटिक विश्लेषण, फ़ॉर्मेटिंग और Android Lint

---

## टेक स्टैक

- **भाषा और UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **डेटा संग्रहण**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **कैमरा और विज़न**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **सिस्टम एकीकरण**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **गुणवत्ता और टूलिंग**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## लाइसेंस

**Apache License, Version 2.0** के अंतर्गत लाइसेंस प्राप्त। पूर्ण पाठ के लिए [`LICENSE`](../../LICENSE) देखें।
