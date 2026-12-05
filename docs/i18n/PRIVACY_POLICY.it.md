# CassaPin — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.cratepin`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Archiviazione Offline-First
Tutte le stanze, le scatole, le foto, le valutazioni degli oggetti e i quadri elettrici vengono salvati **al 100% localmente sul tuo dispositivo** in Room SQLite e nella memoria interna dell'app. I fotogrammi della fotocamera, le scansioni QR e l'OCR delle targhette non lasciano mai il tuo telefono.

## 2. Zero Pubblicità e Zero Tracciamento
CassaPin non contiene **alcun SDK pubblicitario**, **nessuna analisi comportamentale** e **nessuna libreria di tracciamento di terze parti**.

## 3. Modalità Offline Open Source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) rimuove completamente i permessi `INTERNET` e `ACCESS_NETWORK_STATE` e utilizza Tesseract 5 + ZXing open source. Tutto l'inventario, le foto, le mappe elettriche e i backup ZIP cifrati AES-256-GCM restano esclusivamente sul tuo dispositivo.

## 4. Sincronizzazione Cloud Opzionale (Variante `play`)
L'accesso con account è strettamente facoltativo. Se scegli di attivarlo nella variante Google Play tramite Google o Email e Password, vengono sincronizzati esclusivamente i metadati dell'archivio (nomi stanze, etichette scatole, riepiloghi oggetti, elenchi interruttori e conteggi — mai foto delle scatole o credenziali di fatturazione) nel database isolato per tenant di CassaPin (`crate-pin` su Firestore) associato al tuo ID utente autenticato.

## 5. Backup Cifrati e Controllo dei Dati
Mantieni in ogni momento la piena proprietà e il controllo dei tuoi dati:
- Esporta e ripristina l'intero archivio (foto incluse) come archivio ZIP cifrato **AES-256-GCM + PBKDF2-HMAC-SHA256** o JSON/ZIP semplice da **Studio** o **Impostazioni**.
- Cancella miniature temporanee e file PDF/etichette in cache con un tocco.
- Elimina definitivamente il tuo account cloud e i dati sincronizzati in qualsiasi momento da **Impostazioni -> Account -> Elimina Account**, mantenendo intatto il tuo archivio locale, oppure tramite [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Consulta l'informativa ufficiale dell'editore: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Avviso sulla Sicurezza Elettrica
Le mappe degli interruttori e la documentazione dei quadri elettrici di CassaPin hanno scopo esclusivamente di riferimento personale. Rispetta sempre le normative elettriche locali, togli l'alimentazione generale prima di intervenire sui quadri e verifica l'assenza di tensione con un tester omologato prima di toccare cavi o componenti.
