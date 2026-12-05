# CaissePin — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID du paquet :** `io.appfactory.cratepin`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Stockage Hors Ligne d'Abord
Toutes les pièces, bacs de rangement, photos, évaluations d'objets et tableaux électriques sont stockés **100 % localement sur votre appareil** dans Room SQLite et le stockage interne de l'application. Les images caméra, scans QR et l'OCR de plaques signalétiques ne quittent jamais votre téléphone.

## 2. Zéro Publicité et Zéro Traceur
CaissePin ne contient **aucun SDK publicitaire**, **aucune télémétrie comportementale** et **aucune bibliothèque de suivi tierce**.

## 3. Mode Hors Ligne Open Source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) supprime totalement les autorisations `INTERNET` et `ACCESS_NETWORK_STATE` et utilise Tesseract 5 + ZXing open source. Tout l'inventaire, les photos, les plans électriques et les sauvegardes ZIP chiffrées AES-256-GCM restent exclusivement sur votre appareil.

## 4. Synchronisation Cloud Optionnelle (Variante `play`)
La connexion à un compte est strictement optionnelle. Si vous l'activez dans la version Google Play via Google ou E-mail et Mot de passe, seules les métadonnées du coffre (noms des pièces, libellés des bacs, résumés des objets, listes de disjoncteurs et compteurs — jamais les photos ni les informations de paiement) sont synchronisées vers la base isolée par locataire de CaissePin (base Firestore `crate-pin`) liée à votre identifiant authentifié.

## 5. Sauvegardes Chiffrées et Contrôle des Données
Vous conservez la pleine propriété et le contrôle total de vos données à tout moment :
- Exportez et restaurez l'ensemble de votre coffre (photos incluses) sous forme d'archive ZIP chiffrée **AES-256-GCM + PBKDF2-HMAC-SHA256** ou JSON/ZIP simple depuis **Studio** ou **Paramètres**.
- Effacez les miniatures temporaires et le cache PDF/étiquettes en un geste.
- Supprimez définitivement votre compte cloud et vos données synchronisées à tout moment dans **Paramètres -> Compte -> Supprimer le compte** tout en conservant votre coffre local intact, ou via le [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Consultez la politique officielle de l'éditeur : [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Avertissement de Sécurité Électrique
Les cartes de disjoncteurs et schémas électriques CaissePin sont fournis uniquement à titre de référence personnelle. Respectez toujours les normes électriques locales, coupez l'alimentation générale avant toute intervention et vérifiez l'absence de tension avec un vérificateur homologué avant de toucher un conducteur ou composant.
