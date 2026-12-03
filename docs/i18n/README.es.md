# CajaPin (CratePin)

**Inventario del hogar offline-first, pines interactivos sobre fotos, seguimiento de cajas con QR y mapa del cuadro de disyuntores para Android — sin anuncios y sin límite de artículos.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Canales de distribución: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (APK FOSS)** · **Google Play (Play AAB)**

---

## Identidad Visual y Funciones Nativas de Android

Diseñada con una estética de **Plano Arquitectónico y Cuadrícula Táctil de Etiquetadora** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Temas**: Papel Vitela (Claro) y Azul Plano (Oscuro) con tipografías integradas sin conexión (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` tabular) y selector opcional de color dinámico Material You.
- **Widget Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)**: Widget redimensionable para la pantalla de inicio con recuento de cajas y disyuntores, circuitos críticos o disparados y escaneo QR en 1 toque.
- **Accesos Directos de App**: `Escanear QR`, `Mapa Eléctrico` y `Nueva Caja` (`res/xml/shortcuts.xml`).
- **Receptor de Hoja para Compartir**: Comparte cualquier imagen (`image/*`) desde cámara o galería directamente a CajaPin para fijar artículos o ejecutar OCR de placas.

---

## Desglose Gratis vs Pro

CajaPin utiliza un `EntitlementRepository` limpio (`BuildConfig.BILLING_ENABLED = false`) con un selector en tiempo de ejecución **Vista previa Gratis ↔ Pro** en Ajustes para probar cada flujo sin conexión ni credenciales de cobro.

### Nivel Gratis (Bóveda Principal Ilimitada)
- **Habitaciones, Cajas, Artículos y Cuadros Ilimitados**: Sin límites de 100 artículos ni muros de suscripción.
- **Pines Interactivos sobre Fotos (`InteractivePhotoPinCanvas`)**: Zoom con pinza (`1x–4x`) y desplazamiento en fotos de cajas abiertas, tableros o cuadros eléctricos, colocando pines numerados arrastrables (`[0f..1f]`).
- **Mapa del Cuadro de Disyuntores (`LoadCenterDiagram`)**: Esquema eléctrico en doble columna con número de ranura, amperaje, voltaje, polos, tipos (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), habitaciones vinculadas y estado `ON` / `OFF` / `TRIPPED`.
- **Etiquetas QR sin Conexión y Vinculación DIY (`QrPayloadCodec`)**: Genera códigos QR `cratepin://bin/...` y `cratepin://breaker/...` con ZXing, o escanea y vincula códigos de barras comerciales y pegatinas caseras (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Copia de Seguridad ZIP Cifrada (`EncryptedVaultCodec`)**: Exporta y restaura habitaciones, cajas, artículos, cuadros, disyuntores y fotos incrustadas en un ZIP protegido con **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 iteraciones) o JSON/ZIP sin cifrar.

### Nivel Pro (IA 100 % en el Dispositivo y PDFs de Impresión/Seguros)
- **Etiquetador Visual IA (`BinVisionTagger`)**: Analiza fotos de cajas abiertas localmente mediante coincidencia de palabras clave OCR y heurísticas de color/contraste para sugerir etiquetas, categorías, valor estimado y coordenadas de pines.
- **OCR de Placas de Electrodomésticos y Herramientas (`ApplianceNameplateParser`)**: Extrae marca, modelo, número de serie y clasificación eléctrica (`V` / `A` / `W`) completamente sin conexión.
- **PDFs de Hojas de Etiquetas QR Multi-Up (`LabelSheetSpec` / `PdfExportEngine`)**: Genera PDFs listos para imprimir en **Avery 5160 (30/hoja)**, **Avery 5163 (10/hoja)**, **Avery 5164 (6/hoja)** y **Térmica 4×6** con desplazamiento de ranuras usadas y resumen de contenido.
- **Manifiesto de Mudanza y PDF de Valoración para Seguros (`InsuranceReportCalculator` / `PdfExportEngine`)**: Exporta informes multipágina con totales por categoría, listas detalladas, directorio eléctrico e índice fotográfico.

---

## Privacidad y Arquitectura Dual-Flavor

CajaPin separa las herramientas de código abierto sin conexión (`src/foss/`) de las integraciones opcionales de Google Play (`src/play/`) tras interfaces limpias en `src/main/`.

| Capacidad | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Permisos de Red | **Eliminados (`tools:node="remove"` en `INTERNET` y `ACCESS_NETWORK_STATE`)** | `INTERNET` y `ACCESS_NETWORK_STATE` (solo sincronización opcional) |
| Motor OCR y Visión | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + respaldo ZXing** |
| Autenticación | Solo perfil local sin conexión (cero GMS) | Google OAuth opcional mediante Credential Manager + Firebase Auth |
| Sincronización en Nube | Deshabilitada (`isCloudSyncSupported = false`) | Sincronización opcional de metadatos Firestore (con respaldo Vista Local si no está aprovisionado) |
| Anuncios / Rastreadores | **Ninguno** | **Ninguno** |
| Metadatos Reproducibles | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Aislamiento de Inquilino y Base de Datos (Play Cloud Sync)
Cuando la copia opcional en la nube está configurada en la versión `play`, CajaPin aplica estricto aislamiento:
- **Inquilino Firebase Auth**: `crate-pin-y00ly`
- **Base Firestore Nombrada**: `crate-pin`
- **Rutas de Documentos Firestore**: Estrictamente bajo `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` con reglas de seguridad de `ownerUid` inmutable.
- **Garantía de Privacidad**: Cero PII y cero campos de facturación en documentos en la nube. Los datos locales permanecen 100 % offline-first al cerrar sesión.

### Centro Dedicado de Ajustes y Pro
CajaPin incluye un **Centro de Ajustes y Cuenta**:
- **Inicio de Sesión / Registro Opcional**: Google OAuth fluido con Credential Manager + Firebase Auth (Correo/Contraseña y Google).
- **Eliminación de Cuenta**: Baja completa de autoservicio que purga de forma segura los datos remotos.
- **Gestión del Plan Pro**: Selector en vivo Gratis ↔ Pro y estado de licencia para probar y desbloquear etiquetado IA, OCR de placas, PDFs Avery/Térmicos e informes de valoración.

---

## Compilar y Probar desde el Código Fuente

Requiere **JDK 17** y **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100% open source (cero dependencias Google/Firebase)
./gradlew assembleFossDebug

# Ejecutar pruebas unitarias JVM + Robolectric para la variante FOSS
./gradlew testFossDebugUnitTest
```

Otras tareas útiles:
- `./gradlew assembleFossRelease` — APK FOSS reproducible de lanzamiento
- `./gradlew detekt spotlessCheck lintFossDebug` — Análisis estático, formato y Android Lint

---

## Stack Tecnológico

- **Lenguaje y UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistencia**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Cámara y Visión**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Integración del Sistema**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Calidad y Herramientas**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Licencia

Distribuido bajo la licencia **Apache License, Version 2.0**. Consulta [`LICENSE`](../../LICENSE) para ver el texto completo.
