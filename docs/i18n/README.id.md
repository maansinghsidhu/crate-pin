# CratePin

**Inventaris rumah offline-first, penyematan foto interaktif, pelacak kotak penyimpanan QR, dan pemeta panel pemutus sirkuit untuk Android — tanpa iklan dan tanpa batas jumlah barang.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Target distribusi: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (APK FOSS)** · **Google Play (Play AAB)**

---

## Identitas Visual & Fitur Android Natif

Dirancang dengan estetika **Cetak Biru Arsitektural & Kisi Pembuat Label Taktil** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Tema**: Drafting Vellum (Terang) dan Blueprint Navy (Gelap) dengan tipografi offline bawaan (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` tabular) serta opsi warna dinamis Material You.
- **Widget Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)**: Widget layar utama yang dapat diubah ukurannya, menampilkan jumlah kotak penyimpanan & sekring, sirkuit penting/trip, dan pemindaian QR 1 ketuk.
- **Pintasan Aplikasi**: `Pindai QR Kotak`, `Peta Sekring`, dan `Kotak Baru` (`res/xml/shortcuts.xml`).
- **Penerima Lembar Berbagi**: Bagikan gambar apa saja (`image/*`) dari kamera atau galeri langsung ke CratePin untuk menyematkan barang atau menjalankan OCR pelat nama.

---

## Rincian Fitur Gratis vs Pro

CratePin menggunakan `EntitlementRepository` yang bersih (`BuildConfig.BILLING_ENABLED = false`) dengan pengalih runtime **Pratinjau Gratis ↔ Pro** di Pengaturan sehingga setiap alur kerja dapat diuji secara offline tanpa kredensial tagihan.

### Tingkat Gratis (Brankas Inti Tanpa Batas)
- **Ruangan, Kotak, Barang & Panel Sekring Tanpa Batas**: Tanpa batasan 100 barang dan tanpa dinding langganan.
- **Penyematan Foto Interaktif (`InteractivePhotoPinCanvas`)**: Cubit untuk zoom (`1x–4x`) dan geser foto kotak terbuka, papan perkakas, atau kotak sekring, lalu letakkan pin bernomor yang dapat diseret (`[0f..1f]` koordinat ternormalisasi) langsung pada barang atau sakelar.
- **Pemeta Panel Pemutus Sirkuit (`LoadCenterDiagram`)**: Skema panel listrik dua kolom yang mencatat nomor slot, ampere, tegangan, jumlah kutub, jenis sekring (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), ruangan terkait, dan status `ON` / `OFF` / `TRIPPED`.
- **Label QR Offline & Penautan Stiker DIY (`QrPayloadCodec`)**: Buat kode QR `cratepin://bin/...` dan `cratepin://breaker/...` dengan ZXing, atau pindai dan tautkan kode batang ritel serta stiker DIY yang ada (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Cadangan ZIP Lokal Terenkripsi (`EncryptedVaultCodec`)**: Ekspor dan pulihkan ruangan, kotak, barang, panel, sekring, dan foto tertanam sebagai arsip ZIP berpelindung kata sandi **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 iterasi), atau JSON/ZIP biasa.

### Tingkat Pro (AI 100% di Perangkat & PDF Cetak/Asuransi)
- **Penanda Visi Kotak AI di Perangkat (`BinVisionTagger`)**: Menganalisis foto kotak terbuka di perangkat menggunakan pencocokan kata kunci OCR dan heuristik warna/kontras untuk menyarankan label barang, kategori, taksiran nilai, dan koordinat pin.
- **OCR Pelat Nama Peralatan & Perkakas (`ApplianceNameplateParser`)**: Mengekstrak merek, nomor model, nomor seri, dan rating kelistrikan (`V` / `A` / `W`) dari pelat nama peralatan secara sepenuhnya offline.
- **PDF Lembar Stiker QR Multi-Up Cetak (`LabelSheetSpec` / `PdfExportEngine`)**: Membuat PDF siap cetak untuk **Avery 5160 (30-up)**, **Avery 5163 (10-up)**, **Avery 5164 (6-up)**, dan label **Termal 4×6** dengan offset slot awal yang dapat dikonfigurasi dan ringkasan isi barang.
- **Daftar Pindahan & PDF Nilai Penggantian Asuransi Rumah (`InsuranceReportCalculator` / `PdfExportEngine`)**: Mengekspor ringkasan penilaian multi-halaman, rincian per kategori, jadwal barang terperinci, direktori sekring, dan indeks foto.

---

## Privasi & Arsitektur Dual-Flavor

CratePin memisahkan perkakas sumber terbuka offline (`src/foss/`) dari integrasi Google Play opsional (`src/play/`) di balik antarmuka `src/main/` yang bersih.

| Kemampuan | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
|---|---|---|
| Izin Jaringan | **Dihapus (`tools:node="remove"` pada `INTERNET` & `ACCESS_NETWORK_STATE`)** | `INTERNET` & `ACCESS_NETWORK_STATE` (khusus sinkronisasi opt-in) |
| Mesin OCR & Visi | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + cadangan ZXing** |
| Autentikasi Akun | Hanya profil lokal offline (nol GMS) | Google OAuth opsional melalui Credential Manager + Firebase Auth |
| Sinkronisasi Cloud | Dinonaktifkan (`isCloudSyncSupported = false`) | Sinkronisasi metadata Firestore opt-in opsional (dengan fallback Pratinjau Lokal bila belum dikonfigurasi) |
| Iklan / Pelacak | **Tidak ada** | **Tidak ada** |
| Metadata Reproducible | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Isolasi Penyewa & Database (Play Cloud Sync)
Saat pencadangan cloud dan login opsional dikonfigurasi pada build `play`, CratePin menerapkan isolasi penyewa dan database yang ketat:
- **Penyewa Firebase Auth**: `crate-pin-y00ly`
- **Database Firestore Bernama**: `crate-pin`
- **Jalur Dokumen Firestore**: Terbatas ketat di bawah `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` dengan aturan keamanan `ownerUid` yang tidak dapat diubah.
- **Jaminan Privasi**: Nol PII atau kolom penagihan hak disimpan dalam dokumen cloud. Data brankas lokal tetap 100% offline-first saat keluar.

### Hub Pengaturan & Manajemen Pro Khusus
CratePin menyertakan **Hub Pengaturan & Akun** khusus:
- **Masuk / Daftar Opsional**: Google OAuth mulus melalui Credential Manager + Firebase Auth (Email/Kata Sandi & Google).
- **Penghapusan Akun**: Penghentian akun mandiri lengkap yang membersihkan data cloud jarak jauh dengan aman.
- **Manajemen Paket CratePin Pro**: Pengalih pratinjau Gratis ↔ Pro dan status hak langganan untuk menguji dan membuka penandaan visi kotak AI, OCR pelat nama, PDF label QR Avery & Termal multi-up, dan laporan penilaian asuransi.

---

## Bangun & Uji dari Kode Sumber

Memerlukan **JDK 17** dan **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Bangun APK debug FOSS 100% sumber terbuka (nol dependensi Google/Firebase)
./gradlew assembleFossDebug

# Jalankan uji unit JVM + Robolectric untuk varian FOSS
./gradlew testFossDebugUnitTest
```

Tugas berguna lainnya:
- `./gradlew assembleFossRelease` — APK rilis FOSS yang reproducible
- `./gradlew detekt spotlessCheck lintFossDebug` — Analisis statis, pemformatan, dan Android Lint

---

## Tumpukan Teknologi

- **Bahasa & UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistensi**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Kamera & Visi**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Integrasi Sistem**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Kualitas & Perkakas**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Lisensi

Dilisensikan di bawah **Apache License, Version 2.0**. Lihat [`LICENSE`](../../LICENSE) untuk teks lengkap.
