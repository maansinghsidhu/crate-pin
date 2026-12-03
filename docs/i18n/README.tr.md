# KutuPin (CratePin)

**Android için önce çevrimdışı ev envanteri, etkileşimli fotoğraf pinleme, QR saklama kutusu takipçisi ve sigorta panosu haritacısı — sıfır reklam ve sıfır eşya sınırı ile.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Dağıtım hedefleri: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## Görsel Kimlik ve Yerel Android Özellikleri

**Mimari Plan ve Dokunsal Etiket Makinesi Izgarası** estetiğiyle tasarlandı ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Temalar**: Çizim Parşömeni (Açık) ve Plan Laciverti (Koyu) temaları, yerleşik çevrimdışı yazı tipleri (`Space Grotesk`, `Plus Jakarta Sans`, tablo uyumlu `JetBrains Mono`) ve isteğe bağlı Material You dinamik renk anahtarı.
- **Jetpack Glance Widget'ı (`QuickBoxBreakerWidgetReceiver`)**: Saklama kutusu ve sigorta sayılarını, kritik/atmış devreleri ve tek dokunuşla QR taramayı gösteren yeniden boyutlandırılabilir ana ekran widget'ı.
- **Uygulama Kısayolları**: `Kutu QR Tara`, `Sigorta Haritası` ve `Yeni Kutu` (`res/xml/shortcuts.xml`).
- **Paylaşım Sayfası Alıcısı**: Eşya pinlemek veya bilgi etiketi OCR çalıştırmak için kameradan veya galeriden herhangi bir görseli (`image/*`) doğrudan KutuPin'e paylaşın.

---

## Ücretsiz vs Pro Özellik Karşılaştırması

KutuPin, Ayarlar içinde çalışma zamanı **Ücretsiz ↔ Pro Önizleme** anahtarı sunan temiz bir `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) kullanır; böylece her iş akışı fatura kimlik bilgileri olmadan çevrimdışı test edilebilir.

### Ücretsiz Seviye (Sınırsız Temel Kasa)
- **Sınırsız Oda, Kutu, Eşya ve Sigorta Panosu**: 100 eşya sınırı ve abonelik duvarı yok.
- **Etkileşimli Fotoğraf Pinleme (`InteractivePhotoPinCanvas`)**: Açık kutuların, alet panolarının veya sigorta kutularının fotoğraflarını kıstırarak yakınlaştırın (`1x–4x`), kaydırın ve doğrudan eşyalara ya da şalterlere sürüklenebilir numaralı pinler (`[0f..1f]` normalleştirilmiş koordinatlar) bırakın.
- **Sigorta Panosu Haritacısı (`LoadCenterDiagram`)**: Yuva numaralarını, amperi, voltajı, kutup sayısını, sigorta türlerini (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), bağlı odaları ve `ON` / `OFF` / `TRIPPED` durumunu izleyen çift sütunlu elektrik yük merkezi şeması.
- **Çevrimdışı QR Etiketler ve Kendin-Yap Bağlama (`QrPayloadCodec`)**: ZXing ile `cratepin://bin/...` ve `cratepin://breaker/...` QR kodları oluşturun veya mevcut perakende barkodları ile kendin-yap etiketleri (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`) tarayıp bağlayın.
- **Şifreli Yerel ZIP Yedeği (`EncryptedVaultCodec`)**: Odaları, kutuları, eşyaları, panoları, sigortaları ve gömülü fotoğrafları parola korumalı **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 yineleme) ZIP arşivi veya düz JSON/ZIP olarak dışa aktarın ve geri yükleyin.

### Pro Seviye (%100 Cihaz İçi Yapay Zeka ve Baskı/Sigorta PDF'leri)
- **Cihaz İçi Yapay Zeka Kutu Etiketleyici (`BinVisionTagger`)**: Açık kutu fotoğraflarını OCR anahtar kelime eşleştirme ve renk/kontrast sezgileriyle cihaz içinde analiz ederek eşya etiketleri, kategoriler, tahmini değerler ve pin koordinatları önerir.
- **Cihaz ve El Aleti Bilgi Etiketi OCR (`ApplianceNameplateParser`)**: Ekipman bilgi etiketlerinden marka, model numarası, seri numarası ve elektrik değerlerini (`V` / `A` / `W`) tamamen çevrimdışı çıkarır.
- **Yazdırılabilir Çoklu QR Etiket Sayfası PDF'leri (`LabelSheetSpec` / `PdfExportEngine`)**: Yapılandırılabilir başlangıç yuvası atlama ve gömülü eşya özetleriyle **Avery 5160 (30'lu)**, **Avery 5163 (10'lu)**, **Avery 5164 (6'lı)** ve **Termal 4×6** etiketler için baskıya hazır PDF'ler üretir.
- **Taşınma Listesi ve Ev Sigortası Yenileme Değeri PDF'i (`InsuranceReportCalculator` / `PdfExportEngine`)**: Çok sayfalı değerleme özetleri, kategori dağılımları, kalem kalem listeler, sigorta rehberleri ve fotoğraf dizinleri dışa aktarır.

---

## Gizlilik ve Çift Sürüm (Dual-Flavor) Mimarisi

KutuPin, açık kaynak çevrimdışı araçları (`src/foss/`) isteğe bağlı Google Play entegrasyonlarından (`src/play/`) temiz `src/main/` arayüzleri arkasında ayırır.

| Özellik | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
|---|---|---|
| Ağ İzinleri | **Kaldırıldı (`INTERNET` ve `ACCESS_NETWORK_STATE` üzerinde `tools:node="remove"`)** | `INTERNET` ve `ACCESS_NETWORK_STATE` (yalnızca isteğe bağlı eşitleme) |
| OCR ve Görü Motoru | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing yedeği** |
| Hesap Doğrulama | Yalnızca yerel çevrimdışı profil (sıfır GMS) | Credential Manager + Firebase Auth ile isteğe bağlı Google OAuth |
| Bulut Eşitleme | Devre dışı (`isCloudSyncSupported = false`) | İsteğe bağlı Firestore meta veri eşitleme (yapılandırılmadığında yerel önizleme yedeği ile) |
| Reklamlar / İzleyiciler | **Yok** | **Yok** |
| Tekrarlanabilir Meta Veriler | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Kiracı ve Veritabanı Yalıtımı (Play Bulut Eşitlemesi)
`play` derlemesinde isteğe bağlı bulut yedekleme ve oturum açma yapılandırıldığında, KutuPin sıkı kiracı ve veritabanı yalıtımı uygular:
- **Firebase Auth Kiracısı**: `crate-pin-y00ly`
- **Adlandırılmış Firestore Veritabanı**: `crate-pin`
- **Firestore Belge Yolları**: Değiştirilemez `ownerUid` güvenlik kurallarıyla `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` altında kesinlikle kapsamlandırılmıştır.
- **Gizlilik Garantisi**: Bulut belgelerinde sıfır kişisel veri (PII) veya abonelik fatura alanı saklanır. Oturum kapatıldığında yerel kasa verileri %100 önce çevrimdışı kalır.

### Özel Ayarlar Merkezi ve Pro Yönetimi
KutuPin özel bir **Ayarlar ve Hesap Merkezi** içerir:
- **İsteğe Bağlı Oturum Açma / Kaydolma**: Credential Manager + Firebase Auth (E-posta/Şifre ve Google) aracılığıyla sorunsuz Google OAuth.
- **Hesap Silme**: Uzak bulut verilerini güvenli bir şekilde temizleyen tam self-servis hesap sonlandırma.
- **KutuPin Pro Plan Yönetimi**: Yapay zeka kutu etiketleme, bilgi etiketi OCR, çoklu Avery ve Termal QR etiket PDF'leri ve sigorta değerleme raporlarını test etmek ve açmak için çalışma zamanı Ücretsiz ↔ Pro önizleme anahtarı.

---

## Kaynaktan Derleme ve Test

**JDK 17** ve **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`) gerektirir.

```bash
# %100 açık kaynak FOSS hata ayıklama APK'sı derle (sıfır Google/Firebase bağımlılığı)
./gradlew assembleFossDebug

# FOSS sürümü için JVM + Robolectric birim testlerini çalıştır
./gradlew testFossDebugUnitTest
```

Diğer yararlı görevler:
- `./gradlew assembleFossRelease` — Tekrarlanabilir sürüm FOSS APK
- `./gradlew detekt spotlessCheck lintFossDebug` — Statik analiz, biçimlendirme ve Android Lint

---

## Teknoloji Yığını

- **Dil ve Arayüz**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Kalıcılık**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Kamera ve Görü**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Sistem Entegrasyonu**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Kalite ve Araçlar**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Lisans

**Apache License, Version 2.0** altında lisanslanmıştır. Tam metin için [`LICENSE`](../../LICENSE) dosyasına bakın.
