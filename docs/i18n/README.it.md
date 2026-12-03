# CassaPin (CratePin)

**Inventario domestico offline-first, pin interattivi su foto, tracciatore di scatole QR e mappa del quadro elettrico per Android — senza pubblicità e senza limiti di oggetti.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Canali di distribuzione: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (APK FOSS)** · **Google Play (Play AAB)**

---

## Identità Visiva e Funzionalità Native Android

Progettata con un'estetica da **Planimetria Tecnica e Griglia Tattile da Etichettatrice** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Temi**: Carta da Disegno (Chiaro) e Blu Progetto (Scuro) con tipografia offline integrata (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` tabulare) e opzione colore dinamico Material You.
- **Widget Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)**: Widget ridimensionabile per schermata Home con conteggio scatole e interruttori, circuiti critici/scattati e scansione QR in 1 tocco.
- **Scorciatoie App**: `Scansiona QR Scatola`, `Mappa Quadro` e `Nuova Scatola` (`res/xml/shortcuts.xml`).
- **Ricezione Condivisione**: Condividi qualsiasi immagine (`image/*`) da fotocamera o galleria direttamente in CassaPin per aggiungere pin o eseguire OCR delle targhette.

---

## Confronto Free vs Pro

CassaPin usa un `EntitlementRepository` pulito (`BuildConfig.BILLING_ENABLED = false`) con selettore runtime **Anteprima Free ↔ Pro** nelle Impostazioni per testare ogni flusso offline senza credenziali di pagamento.

### Livello Free (Archivio Principale Illimitato)
- **Stanze, Scatole, Oggetti e Quadri Illimitati**: Nessun limite di 100 articoli e nessun abbonamento imposto.
- **Pin Interattivi su Foto (`InteractivePhotoPinCanvas`)**: Pizzica per zoomare (`1x–4x`) e sposta le foto di scatole aperte, pannelli portautensili o quadri elettrici, posizionando pin numerati trascinabili (`[0f..1f]`).
- **Mappa del Quadro Elettrico (`LoadCenterDiagram`)**: Schema elettrico a due colonne con numeri di slot, amperaggio, tensione, poli, tipi (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), stanze collegate e stato `ON` / `OFF` / `TRIPPED`.
- **Etichette QR Offline & Associazione Fai-da-te (`QrPayloadCodec`)**: Genera codici QR `cratepin://bin/...` e `cratepin://breaker/...` con ZXing, oppure scansiona e collega codici a barre commerciali o etichette fai-da-te (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Backup Locale ZIP Cifrato (`EncryptedVaultCodec`)**: Esporta e ripristina stanze, scatole, oggetti, quadri, interruttori e foto integrate in un archivio ZIP protetto con **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 iterazioni) o JSON/ZIP semplice.

### Livello Pro (IA 100% su Dispositivo & PDF di Stampa/Assicurazione)
- **Tagger Visivo IA (`BinVisionTagger`)**: Analizza foto di scatole aperte sul dispositivo tramite corrispondenza parole chiave OCR ed euristiche di colore/contrasto per suggerire etichette, categorie, valori e coordinate dei pin.
- **OCR Targhette Elettrodomestici e Utensili (`ApplianceNameplateParser`)**: Estrae marca, numero di modello, seriale e valori elettrici (`V` / `A` / `W`) completamente offline.
- **PDF Fogli Etichette QR Multi-Up (`LabelSheetSpec` / `PdfExportEngine`)**: Genera PDF pronti per la stampa **Avery 5160 (30/foglio)**, **Avery 5163 (10/foglio)**, **Avery 5164 (6/foglio)** e **Termica 4×6** con salto posizioni usate e riepilogo contenuto.
- **Lista Trasloco e PDF Valore di Rimpiazzo Assicurativo (`InsuranceReportCalculator` / `PdfExportEngine`)**: Esporta report multipagina con totali per categoria, elenchi dettagliati, registro interruttori e indice foto.

---

## Privacy e Architettura Dual-Flavor

CassaPin separa gli strumenti open source offline (`src/foss/`) dalle integrazioni opzionali di Google Play (`src/play/`) dietro interfacce `src/main/` pulite.

| Funzionalità | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Permessi di Rete | **Rimossi (`tools:node="remove"` su `INTERNET` e `ACCESS_NETWORK_STATE`)** | `INTERNET` e `ACCESS_NETWORK_STATE` (solo sync opt-in) |
| Motore OCR & Vision | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + fallback ZXing** |
| Autenticazione | Solo profilo locale offline (zero GMS) | Google OAuth opzionale via Credential Manager + Firebase Auth |
| Sync Cloud | Disabilitato (`isCloudSyncSupported = false`) | Sync metadati Firestore opzionale (con fallback locale se non configurato) |
| Pubblicità / Tracker | **Nessuno** | **Nessuno** |
| Metadati Riproducibili | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Isolamento Tenant e Database (Play Cloud Sync)
Quando il backup cloud opzionale è configurato nella build `play`, CassaPin applica isolamento rigoroso:
- **Tenant Firebase Auth**: `crate-pin-y00ly`
- **Database Firestore Dedicato**: `crate-pin`
- **Percorsi Documenti Firestore**: Rigorosamente sotto `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` con regole di sicurezza su `ownerUid` immutabile.
- **Garanzia Privacy**: Zero PII e zero campi di fatturazione nei documenti cloud. I dati locali restano 100% offline-first dopo il logout.

### Hub Dedicato Impostazioni e Pro
CassaPin include un **Hub Impostazioni e Account**:
- **Accesso / Registrazione Opzionale**: Google OAuth fluido via Credential Manager + Firebase Auth (Email/Password e Google).
- **Eliminazione Account**: Chiusura self-service completa che rimuove in sicurezza i dati remoti nel cloud.
- **Gestione Piano Pro**: Selettore live Free ↔ Pro e stato abbonamento per testare e sbloccare IA scatole, OCR targhette, PDF Avery/Termici e report assicurativi.

---

## Compilazione e Test dai Sorgenti

Richiede **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Compila APK debug FOSS 100% open source (zero dipendenze Google/Firebase)
./gradlew assembleFossDebug

# Esegui i test unitari JVM + Robolectric per la variante FOSS
./gradlew testFossDebugUnitTest
```

Altri task utili:
- `./gradlew assembleFossRelease` — APK FOSS riproducibile di release
- `./gradlew detekt spotlessCheck lintFossDebug` — Analisi statica, formattazione e Android Lint

---

## Stack Tecnologico

- **Linguaggio e UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistenza**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Fotocamera e Visione**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Integrazione Sistema**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Qualità e Strumenti**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Licenza

Distribuito sotto licenza **Apache License, Version 2.0**. Vedi [`LICENSE`](../../LICENSE) per il testo completo.
