# CaissePin (CratePin)

**Inventaire domestique hors ligne d'abord, épinglage photo interactif, suivi de bacs par QR et carte de tableau électrique pour Android — sans publicité et sans plafond d'objets.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Canaux de distribution : **F-Droid** · **IzzyOnDroid** · **GitHub Releases (APK FOSS)** · **Google Play (Play AAB)**

---

## Identité Visuelle et Fonctionnalités Natives Android

Conçue avec une esthétique de **Plan d'Architecte et Grille Tactile d'Étiqueteuse** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) :
- **Thèmes** : Vélin de Dessin (Clair) et Bleu Marine Plan (Sombre) avec polices hors ligne embarquées (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` tabulaire) et couleur dynamique Material You en option.
- **Widget Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)** : Widget redimensionnable affichant compteurs de bacs et disjoncteurs, circuits critiques/déclenchés et scan QR en 1 geste.
- **Raccourcis d'Application** : `Scanner QR`, `Carte Disjoncteurs` et `Nouveau Bac` (`res/xml/shortcuts.xml`).
- **Récepteur de Partage** : Partagez toute image (`image/*`) depuis la caméra ou la galerie vers CaissePin pour épingler des objets ou lancer l'OCR.

---

## Détail Gratuit vs Pro

CaissePin s'appuie sur un `EntitlementRepository` propre (`BuildConfig.BILLING_ENABLED = false`) avec bascule à chaud **Aperçu Gratuit ↔ Pro** dans les Paramètres pour tester chaque flux hors ligne sans identifiants de facturation.

### Offre Gratuite (Coffre Central Illimité)
- **Pièces, Bacs, Objets et Tableaux Illimités** : Zéro limite à 100 articles et zéro mur d'abonnement.
- **Épinglage Photo Interactif (`InteractivePhotoPinCanvas`)** : Zoomez par pincement (`1x–4x`) sur les photos de bacs ou tableaux électriques et déposez des repères numérotés déplaçables (`[0f..1f]`).
- **Carte du Tableau Électrique (`LoadCenterDiagram`)** : Schéma bifilaire avec emplacements, ampérage, tension, pôles, types (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), pièces liées et état `ON` / `OFF` / `TRIPPED`.
- **Étiquettes QR Hors Ligne & Liaison DIY (`QrPayloadCodec`)** : Générez des QR codes `cratepin://bin/...` et `cratepin://breaker/...` via ZXing, ou scannez et liez vos étiquettes maison et codes-barres (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Sauvegarde ZIP Chiffrée (`EncryptedVaultCodec`)** : Exportez et restaurez pièces, bacs, objets, tableaux, disjoncteurs et photos intégrées dans un ZIP chiffré **AES-256-GCM + PBKDF2-HMAC-SHA256** (120 000 itérations) ou JSON/ZIP simple.

### Offre Pro (IA 100 % Embarquée & Exports PDF)
- **Étiqueteur Visuel IA (`BinVisionTagger`)** : Analyse les photos de bacs ouverts sur l'appareil par correspondance OCR et heuristiques couleur/contraste pour suggérer étiquettes, catégories, valeurs estimées et coordonnées.
- **OCR de Plaques Signalétiques (`ApplianceNameplateParser`)** : Extrait marque, modèle, numéro de série et puissance (`V` / `A` / `W`) totalement hors ligne.
- **PDFs de Planches QR Multi-Up (`LabelSheetSpec` / `PdfExportEngine`)** : Générez des PDFs prêts à imprimer pour **Avery 5160 (30/page)**, **Avery 5163 (10/page)**, **Avery 5164 (6/page)** et **Thermique 4×6** avec décalage des cases déjà utilisées.
- **Inventaire de Déménagement & PDF d'Assurance (`InsuranceReportCalculator` / `PdfExportEngine`)** : Exportez des dossiers multipages avec totaux par catégorie, listes détaillées, annuaire électrique et index photo.

---

## Confidentialité et Architecture Dual-Flavor

CaissePin sépare les outils open source hors ligne (`src/foss/`) des intégrations Google Play optionnelles (`src/play/`) derrière des interfaces `src/main/` nettes.

| Capacité | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Permissions Réseau | **Supprimées (`tools:node="remove"` sur `INTERNET` & `ACCESS_NETWORK_STATE`)** | `INTERNET` & `ACCESS_NETWORK_STATE` (synchro opt-in uniquement) |
| Moteur OCR & Vision | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + repli ZXing** |
| Authentification | Profil local hors ligne uniquement (zéro GMS) | Google OAuth optionnel via Credential Manager + Firebase Auth |
| Synchro Cloud | Désactivée (`isCloudSyncSupported = false`) | Synchro Firestore optionnelle des métadonnées (repli local si non provisionné) |
| Publicités / Traceurs | **Aucun** | **Aucun** |
| Métadonnées Reproductibles | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Isolation des Locataires et Bases (Play Cloud Sync)
Lorsque la sauvegarde cloud optionnelle est configurée dans la version `play`, CaissePin applique une isolation stricte :
- **Locataire Firebase Auth** : `crate-pin-y00ly`
- **Base Firestore Nommée** : `crate-pin`
- **Chemins Firestore** : Strictement sous `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` avec règles de sécurité sur `ownerUid` immuable.
- **Garantie de Confidentialité** : Zéro donnée personnelle sensible (PII) ni champ de facturation dans les documents cloud. Les données locales restent 100 % hors ligne après déconnexion.

### Espace Paramètres et Gestion Pro
CaissePin intègre un **Hub Paramètres & Compte** dédié :
- **Connexion / Inscription Optionnelle** : Google OAuth via Credential Manager + Firebase Auth (E-mail/Mot de passe et Google).
- **Suppression de Compte** : Clôture en libre-service purgeant de manière sécurisée les données cloud distantes.
- **Gestion de l'Offre Pro** : Bascule Gratuit ↔ Pro et statut d'abonnement pour tester et débloquer étiquetage IA, OCR de plaques, PDFs Avery/Thermiques et rapports d'assurance.

---

## Compiler et Tester depuis les Sources

Nécessite **JDK 17** et **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Compiler l'APK debug FOSS 100 % open source (zéro dépendance Google/Firebase)
./gradlew assembleFossDebug

# Lancer les tests unitaires JVM + Robolectric pour la variante FOSS
./gradlew testFossDebugUnitTest
```

Autres tâches utiles :
- `./gradlew assembleFossRelease` — APK FOSS reproductible de release
- `./gradlew detekt spotlessCheck lintFossDebug` — Analyse statique, formatage et Android Lint

---

## Stack Technique

- **Langage & UI** : Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistance** : Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Caméra & Vision** : CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Intégration Système** : Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Qualité & Outillage** : Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Licence

Distribué sous licence **Apache License, Version 2.0**. Voir [`LICENSE`](../../LICENSE) pour le texte intégral.
