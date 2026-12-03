![CratePin Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="crate-pin screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="crate-pin screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="crate-pin screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="crate-pin screenshot 4" /> |
<!-- SCREENSHOTS:END -->

# CratePin

**Offline-first home inventory, interactive photo-pinning, QR storage bin tracker, and circuit breaker panel mapper for Android — with zero ads and zero item caps.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](app/src/foss/AndroidManifest.xml)

> **App Page**: [Northfield Software — CratePin](https://maansinghsidhu.github.io/northfield-software-ltd/apps/crate-pin.html) · **Downloads**: [GitHub Releases (FOSS APK)](https://github.com/maansinghsidhu/crate-pin/releases) · **F-Droid** · **IzzyOnDroid** · **Google Play (Play AAB)**

---

## Visual Identity & Native Android Features

Designed with an **Architectural Blueprint & Tactile Label-Maker Grid** aesthetic ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md)):
- **Themes**: Drafting Vellum (Light) and Blueprint Navy (Dark) with bundled offline typography (`Space Grotesk`, `Plus Jakarta Sans`, tabular `JetBrains Mono`) and an optional Material You dynamic color toggle.
- **Jetpack Glance Widget (`QuickBoxBreakerWidgetReceiver`)**: Resizable home screen widget showing storage bin & breaker counts, critical/tripped circuits, and 1-tap QR scan launch.
- **App Shortcuts**: `Scan Bin QR`, `Breaker Map`, and `New Bin` (`res/xml/shortcuts.xml`).
- **Share Sheet Receiver**: Share any `image/*` from camera or gallery directly into CratePin to pin items or run nameplate OCR.

---

## Free vs Pro Feature Breakdown

CratePin uses a clean `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) with a runtime **Free ↔ Pro Preview** switcher in Settings so every workflow is testable offline without billing credentials.

### Free Tier (Unlimited Core Vault)
- **Unlimited Rooms, Bins, Items & Breaker Panels**: Zero 100-item Sortly caps and zero subscription walls.
- **Interactive Photo Pinning (`InteractivePhotoPinCanvas`)**: Pinch-to-zoom (`1x–4x`) and pan photos of open totes, pegboards, or breaker boxes, dropping draggable labeled pins (`[0f..1f]` normalized coordinates) directly onto items or switches.
- **Circuit Breaker Panel Mapper (`LoadCenterDiagram`)**: Dual-column electrical load-center schematic tracking slot numbers, amperage, voltage, pole count, breaker types (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), linked rooms, and `ON` / `OFF` / `TRIPPED` status.
- **Offline QR Labels & DIY Sticker Binding (`QrPayloadCodec`)**: Generate `cratepin://bin/...` and `cratepin://breaker/...` QR codes with ZXing, or scan and bind existing retail barcodes / DIY stickers (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Encrypted Local ZIP Backup (`EncryptedVaultCodec`)**: Export and restore rooms, bins, items, panels, breakers, and embedded photos as a password-protected **AES-256-GCM + PBKDF2-HMAC-SHA256** (120,000 iterations) ZIP archive, or plain JSON/ZIP.

### Pro Tier (100% On-Device AI & Print/Insurance PDFs)
- **On-Device AI Bin Vision Tagger (`BinVisionTagger`)**: Analyze open bin photos on-device using OCR keyword matching and color/contrast heuristics to auto-suggest item labels, categories, estimated values, and pin coordinates.
- **Appliance & Tool Nameplate OCR (`ApplianceNameplateParser`)**: Extract brand, model number, serial number, and electrical rating (`V` / `A` / `W`) from equipment nameplates completely offline.
- **Printable Multi-Up QR Sticker Sheet PDFs (`LabelSheetSpec` / `PdfExportEngine`)**: Generate print-ready PDFs for **Avery 5160 (30-up)**, **Avery 5163 (10-up)**, **Avery 5164 (6-up)**, and **Thermal 4×6** labels with configurable start-slot offsets and embedded item summaries.
- **Moving Manifest & Home Insurance Replacement-Value PDF (`InsuranceReportCalculator` / `PdfExportEngine`)**: Export multi-page valuation summaries, category breakdowns, itemized schedules, breaker directories, and photo indexes.

---

## Privacy & Dual-Flavor Architecture

CratePin separates open-source offline tooling (`src/foss/`) from optional Google Play integrations (`src/play/`) behind clean `src/main/` platform interfaces.

| Capability | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
|---|---|---|
| Network Permissions | **Stripped (`tools:node="remove"` on `INTERNET` & `ACCESS_NETWORK_STATE`)** | `INTERNET` & `ACCESS_NETWORK_STATE` (opt-in sync only) |
| OCR & Vision Engine | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing fallback** |
| Account Auth | Local offline profile only (zero GMS) | Optional Google OAuth via Credential Manager + Firebase Auth |
| Cloud Sync | Disabled (`isCloudSyncSupported = false`) | Optional opt-in Firestore metadata sync (with Local Preview fallback when unprovisioned) |
| Ads / Trackers | **None** | **None** |
| Reproducible Metadata | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Tenant & Database Isolation (Play Cloud Sync)
When optional cloud backup and sign-in are configured in the `play` build, CratePin enforces strict tenant and database isolation:
- **Firebase Auth Tenant**: `crate-pin-y00ly`
- **Named Firestore Database**: `crate-pin`
- **Firestore Document Paths**: Strictly scoped under `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` with immutable `ownerUid` security rules.
- **Privacy Guarantee**: Zero PII or entitlement billing fields are stored in cloud documents. Local vault data remains 100% offline-first when signed out.

### Dedicated Settings Hub & Pro Management
CratePin includes a dedicated **Settings & Account Hub**:
- **Optional Sign-In / Sign-Up**: Seamless Google OAuth via Credential Manager + Firebase Auth (Email/Password & Google).
- **Account Deletion**: Full self-service account termination that securely purges remote cloud data.
- **CratePin Pro Plan Management**: Runtime Free ↔ Pro preview switcher and subscription entitlement status for testing and unlocking advanced AI bin vision tagging, nameplate OCR, multi-up Avery & Thermal QR label PDFs, and insurance valuation reports.

---

## Build & Test from Source

Requires **JDK 17** and **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Build 100% open-source FOSS debug APK (zero Google/Firebase dependencies)
./gradlew assembleFossDebug

# Run JVM + Robolectric unit tests for the FOSS flavor
./gradlew testFossDebugUnitTest
```

Additional useful tasks:
- `./gradlew assembleFossRelease` — Reproducible release FOSS APK
- `./gradlew detekt spotlessCheck lintFossDebug` — Static analysis, formatting, and Android Lint

---

## Tech Stack

- **Language & UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistence**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Camera & Vision**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **System Integration**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Quality & Tooling**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## License

Licensed under the **Apache License, Version 2.0**. See [`LICENSE`](LICENSE) for the full text.
