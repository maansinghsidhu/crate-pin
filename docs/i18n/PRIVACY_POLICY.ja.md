# クレートピン（CratePin）— プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.cratepin`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オフラインファーストの保存方式
すべての部屋、収納ボックス、写真、品目の評価額、分電盤データは、Room SQLite およびアプリ内部ストレージを用いて **100% お使いの端末内にローカル保存** されます。カメラ映像、QRステッカー読み取り、銘板OCRの内容が端末外へ送信されることはありません。

## 2. 広告ゼロ・トラッカーゼロ
クレートピンには **広告SDK**、**行動分析アナリティクス**、**サードパーティ製トラッキングライブラリ** が一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` 版）
F-Droid、IzzyOnDroid、GitHub Releases で配布されるオープンソースの `foss` 版では、`INTERNET` および `ACCESS_NETWORK_STATE` 権限を完全に削除し、オープンソースの Tesseract 5 と ZXing を使用しています。すべての在庫データ、写真、配線盤マップ、AES-256-GCM 暗号化ZIPバックアップはお使いの端末内のみにとどまります。

## 4. 任意のクラウド同期（`play` 版）
アカウントへのサインインは完全に任意です。Google Play 版にて Google サインインまたはメール・パスワードで有効にした場合、認証済みユーザーIDに紐づくクレートピン専用テナント分離データベース（`crate-pin` Firestore データベース）へ、保管庫のメタデータ（部屋名、ボックスラベル、品目概要、ブレーカー表、集計数のみ — ボックス写真や課金認証情報は一切含みません）のみが同期されます。

## 5. 暗号化バックアップとデータ管理
お客様はご自身のデータの完全な所有権と管理権を常に保持します。
- **スタジオ** または **設定** から、写真を含む保管庫全体を **AES-256-GCM + PBKDF2-HMAC-SHA256** 暗号化ZIPまたは平文JSON/ZIPとしてエクスポート・復元できます。
- 一時サムネイルや出力済みPDF・ステッカーのキャッシュファイルをワンタップで消去できます。
- 端末内のローカル保管庫を保持したまま、**設定 -> アカウント -> アカウントを削除** からいつでもクラウドアカウントと同期済みクラウドデータを完全に削除できます（Web申請: [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin)）。
- 発行元の公式プライバシーポリシー: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin)

## 6. 電気安全に関する免責事項
クレートピンのブレーカーマップおよび分電盤ドキュメントは、個人用参考記録としてのみ提供されます。地域の電気工事規程を必ず遵守し、作業前には主幹電源を遮断し、認可された検電器で無電圧を確認してから配線や部品に触れてください。
