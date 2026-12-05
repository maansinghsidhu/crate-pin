# CratePin — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.cratepin` (Google Play) · `io.appfactory.cratepin` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Offline-First Storage
All rooms, storage bins, photos, item valuations, and circuit breaker panels are stored **100% locally on your device** in Room SQLite and internal app storage. Camera frames, QR sticker scans, and nameplate OCR never leave your phone.

## 2. Zero Ads & Zero Trackers
CratePin contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) strips `INTERNET` and `ACCESS_NETWORK_STATE` permissions completely and uses open-source Tesseract 5 + ZXing. All inventory, photos, breaker maps, and AES-256-GCM encrypted ZIP backups stay exclusively on your device.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you opt in on the Google Play flavor via Google Sign-In or Email & Password, only vault metadata (room names, bin labels, item summaries, breaker schedules, and summary counts — never bin photos or billing credentials) is synced to CratePin's isolated tenant database (`crate-pin` Firestore database) scoped to your authenticated user ID.

## 5. Encrypted Backups & Data Control
You retain full ownership and control of your data at all times:
- Export and restore your entire vault (including photos) as an **AES-256-GCM + PBKDF2-HMAC-SHA256** encrypted ZIP archive or plain JSON/ZIP directly from **Studio** or **Settings**.
- Clear temporary thumbnails and exported PDF/sticker cache files with one tap.
- Permanently delete your cloud account and synced cloud data anytime from **Settings -> Account -> Delete Account** while keeping your local device vault intact, or submit a web deletion request via the [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- View the publisher's official [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Electrical Safety Disclaimer
CratePin breaker maps and electrical panel documentation are provided for personal reference logs only. Always follow local electrical codes, shut off main power before servicing panels, and verify zero voltage with an approved voltage tester before touching any wiring or components.
