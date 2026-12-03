# KistePin (CratePin)

**Offline-first Hausinventar, interaktives Foto-Pinning, QR-Boxen-Tracker und Sicherungskasten-Planer für Android — ohne Werbung und ohne Artikellimit.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Vertriebswege: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## Visuelle Identität & Native Android-Funktionen

Gestaltet in einer **Architektur-Blueprint- & Etikettiergerät-Raster**-Ästhetik ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Designs**: Pergament (Hell) und Blueprint Marine (Dunkel) mit gebündelten Offline-Schriften (`Space Grotesk`, `Plus Jakarta Sans`, tabellarisches `JetBrains Mono`) sowie optionaler dynamischer Material-You-Farbgebung.
- **Jetpack Glance Widget (`QuickBoxBreakerWidgetReceiver`)**: Größenveränderliches Startbildschirm-Widget für Box-/Sicherungszähler, kritische/ausgelöste Stromkreise und 1-Tap-QR-Scan.
- **App-Verknüpfungen**: `Box-QR scannen`, `Sicherungsplan` und `Neue Box` (`res/xml/shortcuts.xml`).
- **Teilen-Empfänger**: Teile jedes Bild (`image/*`) aus Kamera oder Galerie direkt in KistePin zum Pinnen oder für Typenschild-OCR.

---

## Free vs. Pro im Überblick

KistePin nutzt ein sauberes `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) mit einem Laufzeit-Umschalter **Free ↔ Pro-Vorschau** in den Einstellungen, sodass alle Abläufe offline ohne Abrechnungsdaten testbar sind.

### Free-Tarif (Unbegrenzter Kerntresor)
- **Unbegrenzte Räume, Boxen, Artikel & Verteiler**: Keine 100-Artikel-Obergrenze und keine Abo-Sperren.
- **Interaktives Foto-Pinning (`InteractivePhotoPinCanvas`)**: Zoome (`1x–4x`) und schwenke Fotos offener Kisten, Werkzeugwände oder Sicherungskästen und setze verschiebbare, nummerierte Pins (`[0f..1f]`).
- **Sicherungskasten-Planer (`LoadCenterDiagram`)**: Zweispaltiges Verteilerschema mit Platznummern, Stromstärke, Spannung, Polzahl, Typen (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), verknüpften Räumen und Status `ON` / `OFF` / `TRIPPED`.
- **Offline-QR-Etiketten & DIY-Verknüpfung (`QrPayloadCodec`)**: Generiere `cratepin://bin/...`- und `cratepin://breaker/...`-QR-Codes mit ZXing oder scanne vorhandene Barcodes und eigene Aufkleber (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Verschlüsseltes lokales ZIP-Backup (`EncryptedVaultCodec`)**: Exportiere und wiederherstelle Räume, Boxen, Artikel, Verteiler, Sicherungen und eingebettete Fotos als passwortgeschütztes **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 Iterationen) ZIP oder einfaches JSON/ZIP.

### Pro-Tarif (100 % On-Device-KI & Druck-/Versicherungs-PDFs)
- **On-Device-KI-Boxen-Tagger (`BinVisionTagger`)**: Analysiert Fotos offener Kisten lokal per OCR-Schlüsselwortabgleich und Farb-/Kontrastheuristiken für automatische Artikel-, Kategorie-, Wert- und Pin-Vorschläge.
- **Geräte- & Werkzeug-Typenschild-OCR (`ApplianceNameplateParser`)**: Extrahiert Marke, Modellnummer, Seriennummer und elektrische Werte (`V` / `A` / `W`) komplett offline.
- **Druckfertige Multi-Up-QR-Etikettenbogen als PDF (`LabelSheetSpec` / `PdfExportEngine`)**: Erzeugt druckfertige PDFs für **Avery 5160 (30er)**, **Avery 5163 (10er)**, **Avery 5164 (6er)** und **Thermo 4×6** mit Startplatz-Versatz und Inhaltsübersicht.
- **Umzugsliste & Versicherungs-PDF (`InsuranceReportCalculator` / `PdfExportEngine`)**: Exportiert mehrseitige Bewertungsberichte mit Kategoriesummen, Einzelpositionen, Sicherungsverzeichnis und Fotoindex.

---

## Datenschutz & Dual-Flavor-Architektur

KistePin trennt quelloffene Offline-Werkzeuge (`src/foss/`) sauber von optionalen Google-Play-Integrationen (`src/play/`) hinter `src/main/`-Schnittstellen.

| Funktion | `foss`-Variante (F-Droid / IzzyOnDroid / GitHub) | `play`-Variante (Google Play) |
|---|---|---|
| Netzwerkberechtigungen | **Entfernt (`tools:node="remove"` für `INTERNET` & `ACCESS_NETWORK_STATE`)** | `INTERNET` & `ACCESS_NETWORK_STATE` (nur bei Opt-in-Sync) |
| OCR- & Vision-Engine | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing-Fallback** |
| Konten-Auth | Nur lokales Offline-Profil (null GMS) | Optionales Google OAuth über Credential Manager + Firebase Auth |
| Cloud-Sync | Deaktiviert (`isCloudSyncSupported = false`) | Optionaler Firestore-Metadaten-Sync (mit lokalem Vorschau-Fallback) |
| Werbung / Tracker | **Keine** | **Keine** |
| Reproduzierbare Metadaten | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Mandanten- & Datenbankisolierung (Play Cloud Sync)
Wenn optionaler Cloud-Sync im `play`-Build konfiguriert ist, gilt strikte Trennung:
- **Firebase-Auth-Mandant**: `crate-pin-y00ly`
- **Benannte Firestore-Datenbank**: `crate-pin`
- **Firestore-Dokumentpfade**: Strikt unter `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` mit unveränderlichen `ownerUid`-Sicherheitsregeln.
- **Datenschutzgarantie**: Keine personenbezogenen Daten (PII) oder Abrechnungsfelder in Cloud-Dokumenten. Lokale Daten bleiben nach Abmeldung 100 % offline-first.

### Dediziertes Einstellungs- & Pro-Zentrum
KistePin bietet einen eigenen **Einstellungs- & Kontobereich**:
- **Optionale Anmeldung / Registrierung**: Google OAuth per Credential Manager + Firebase Auth (E-Mail/Passwort & Google).
- **Kontolöschung**: Vollständige Selbstbedienungs-Löschung zur sicheren Entfernung entfernter Cloud-Daten.
- **Pro-Tarifverwaltung**: Free ↔ Pro-Vorschau-Umschalter und Tarifstatus zum Testen und Freischalten von KI-Tagging, Typenschild-OCR, Avery-/Thermo-QR-PDFs und Versicherungsberichten.

---

## Aus dem Quellcode bauen & testen

Erfordert **JDK 17** und **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# 100% quelloffenes FOSS-Debug-APK bauen (keine Google/Firebase-Abhängigkeiten)
./gradlew assembleFossDebug

# JVM- + Robolectric-Unit-Tests für die FOSS-Variante ausführen
./gradlew testFossDebugUnitTest
```

Weitere nützliche Tasks:
- `./gradlew assembleFossRelease` — Reproduzierbares FOSS-Release-APK
- `./gradlew detekt spotlessCheck lintFossDebug` — Statische Analyse, Formatierung und Android Lint

---

## Tech-Stack

- **Sprache & UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistenz**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Kamera & Vision**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Systemintegration**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Qualität & Tooling**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Lizenz

Lizenziert unter der **Apache License, Version 2.0**. Den vollständigen Text findest du in [`LICENSE`](../../LICENSE).
