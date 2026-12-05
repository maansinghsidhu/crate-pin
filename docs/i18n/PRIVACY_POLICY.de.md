# KistePin — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-03 · **Paket-ID:** `io.appfactory.cratepin`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Offline-First-Speicherung
Alle Räume, Aufbewahrungsboxen, Fotos, Artikelwerte und Sicherungskästen werden **zu 100 % lokal auf deinem Gerät** in Room SQLite und im internen App-Speicher abgelegt. Kamerabilder, QR-Scans und Typenschild-OCR verlassen niemals dein Telefon.

## 2. Keine Werbung und keine Tracker
KistePin enthält **keine Werbe-SDKs**, **keine Nutzungsanalysen** und **keine Tracking-Bibliotheken Dritter**.

## 3. Open-Source-Offlinemodus (`foss`-Variante)
Der quelloffene `foss`-Build (verteilt über F-Droid, IzzyOnDroid und GitHub Releases) entfernt die Berechtigungen `INTERNET` und `ACCESS_NETWORK_STATE` vollständig und nutzt quelloffenes Tesseract 5 + ZXing. Das gesamte Inventar, Fotos, Schaltpläne und AES-256-GCM-verschlüsselte ZIP-Backups bleiben ausschließlich auf deinem Gerät.

## 4. Optionale Cloud-Synchronisierung (`play`-Variante)
Eine Kontoanmeldung ist völlig optional. Wenn du dich in der Google-Play-Variante per Google oder E-Mail & Passwort anmeldest, werden ausschließlich Metadaten (Raumnamen, Box-Etiketten, Artikelzusammenfassungen, Sicherungspläne und Zähler — niemals Fotos oder Zahlungsdaten) in die mandantengetrennte KistePin-Datenbank (`crate-pin` Firestore-Datenbank) synchronisiert, die an deine authentifizierte Benutzer-ID gebunden ist.

## 5. Verschlüsselte Backups und Datenkontrolle
Du behältst jederzeit die volle Eigentümerschaft und Kontrolle über deine Daten:
- Exportiere und wiederherstelle deinen gesamten Tresor (inklusive Fotos) als mit **AES-256-GCM + PBKDF2-HMAC-SHA256** verschlüsseltes ZIP-Archiv oder als einfaches JSON/ZIP über **Studio** oder **Einstellungen**.
- Lösche temporäre Vorschaubilder sowie exportierte PDF-/Etiketten-Cachedateien mit einem Tipp.
- Lösche dein Cloud-Konto und synchronisierte Cloud-Daten jederzeit dauerhaft unter **Einstellungen -> Konto -> Konto löschen**, während dein lokaler Gerätetresor erhalten bleibt, oder über das [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Lies die offizielle Datenschutzerklärung des Herausgebers: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Hinweis zur elektrischen Sicherheit
KistePin-Sicherungspläne und Verteilerdokumentationen dienen ausschließlich der persönlichen Übersicht. Befolge stets die örtlichen Elektrovorschriften, schalte vor Arbeiten am Verteiler die Hauptstromversorgung ab und prüfe mit einem zugelassenen Spannungsprüfer auf Spannungsfreiheit, bevor du Leitungen oder Bauteile berührst.
