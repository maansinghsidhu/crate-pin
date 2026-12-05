# CratePin — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.cratepin`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Penyimpanan Offline-First
Semua ruangan, kotak penyimpanan, foto, penilaian barang, dan panel pemutus sirkuit disimpan **100% secara lokal di perangkat Anda** dalam Room SQLite dan penyimpanan internal aplikasi. Bingkai kamera, pemindaian stiker QR, dan OCR pelat nama tidak pernah meninggalkan ponsel Anda.

## 2. Nol Iklan & Nol Pelacak
CratePin tidak mengandung **SDK periklanan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menghapus izin `INTERNET` dan `ACCESS_NETWORK_STATE` sepenuhnya serta menggunakan Tesseract 5 + ZXing sumber terbuka. Semua inventaris, foto, peta sekring, dan cadangan ZIP terenkripsi AES-256-GCM tetap berada secara eksklusif di perangkat Anda.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Login akun sepenuhnya opsional. Jika Anda memilih ikut serta pada varian Google Play melalui Google Sign-In atau Email & Kata Sandi, hanya metadata brankas (nama ruangan, label kotak, ringkasan barang, jadwal sekring, dan jumlah ringkasan — tidak pernah foto kotak atau kredensial tagihan) yang disinkronkan ke database penyewa terisolasi CratePin (database Firestore `crate-pin`) sesuai ID pengguna terautentikasi Anda.

## 5. Cadangan Terenkripsi & Kontrol Data
Anda memegang kepemilikan dan kendali penuh atas data Anda setiap saat:
- Ekspor dan pulihkan seluruh brankas Anda (termasuk foto) sebagai arsip ZIP terenkripsi **AES-256-GCM + PBKDF2-HMAC-SHA256** atau JSON/ZIP biasa langsung dari **Studio** atau **Pengaturan**.
- Bersihkan thumbnail sementara dan file cache PDF/stiker yang diekspor dengan satu ketukan.
- Hapus akun cloud dan data cloud tersinkronisasi Anda secara permanen kapan saja dari **Pengaturan -> Akun -> Hapus Akun** sambil tetap menjaga brankas perangkat lokal tetap utuh, atau melalui [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Lihat kebijakan resmi penerbit: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Penafian Keselamatan Listrik
Peta sekring dan dokumentasi panel listrik CratePin disediakan hanya sebagai catatan referensi pribadi. Selalu patuhi peraturan kelistrikan setempat, matikan daya utama sebelum menyervis panel, dan verifikasi tegangan nol dengan penguji tegangan resmi sebelum menyentuh kabel atau komponen apa pun.
