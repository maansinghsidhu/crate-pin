# クレートピン（CratePin）

**完全オフラインファーストのホームインベントリ（家財・収納台帳）、インタラクティブな写真ピン留め、QR収納ボックストラッカー、分電盤ブレーカー配線図アプリ（Android版）— 広告ゼロ・登録点数の上限ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> 配布チャネル: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## ビジュアルアイデンティティとAndroidネイティブ機能

**建築設計図＆ラベルメーカーの触覚グリッド**をコンセプトに設計 ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **テーマ**: ドラフティング・ベラム（ライト）とブループリント・ネイビー（ダーク）の2種に、オフライン同梱フォント（`Space Grotesk`、`Plus Jakarta Sans`、等幅 `JetBrains Mono`）と任意のMaterial You動的配色を搭載。
- **Jetpack Glanceウィジェット（`QuickBoxBreakerWidgetReceiver`）**: 収納ボックス数・ブレーカー件数、重要／トリップ済み回路アラート、ワンタップQRスキャンを備えたサイズ変更可能なホーム画面ウィジェット。
- **アプリアイコンショートカット**: `QRスキャン`、`ブレーカー図`、`新規ボックス`（`res/xml/shortcuts.xml`）。
- **共有シート受信**: カメラやギャラリーから任意の画像（`image/*`）を直接クレートピンへ共有し、ピン留めや銘板OCRを実行できます。

---

## Free版とPro版の機能比較

クレートピンはクリーンな `EntitlementRepository`（`BuildConfig.BILLING_ENABLED = false`）を採用しており、設定画面の **Free ↔ Pro プレビュー** 切り替えにより課金認証情報なしで全ワークフローをオフラインテストできます。

### Freeプラン（無制限のコア保管庫）
- **部屋・ボックス・持ち物・分電盤を無制限登録**: Sortlyのような100点制限やサブスク壁はありません。
- **インタラクティブ写真ピン留め（`InteractivePhotoPinCanvas`）**: 開けた収納箱や工具ボード、分電盤の写真をピンチズーム（`1x–4x`）＆パンし、ドラッグ可能な番号付きピン（正規化座標 `[0f..1f]`）を配置できます。
- **ブレーカー配線盤マップ（`LoadCenterDiagram`）**: スロット番号、アンペア数、電圧、極数、種別（`STANDARD`、`GFCI`、`AFCI`、`DUAL_FUNCTION`、`TWO_POLE_240V`、`MAIN`）、担当部屋、`ON` / `OFF` / `TRIPPED` 状態を管理する2列分電盤図。
- **オフラインQRラベル＆DIYステッカー連携（`QrPayloadCodec`）**: ZXingで `cratepin://bin/...` や `cratepin://breaker/...` のQRコードを生成し、既存のバーコードや手作りシール（`QR`、`Data Matrix`、`Code 128`、`Code 39`、`EAN-13`、`UPC-A`）も読み取って紐づけ可能。
- **暗号化ローカルZIPバックアップ（`EncryptedVaultCodec`）**: 部屋、ボックス、持ち物、分電盤、ブレーカー、埋め込み写真を、パスワード保護された **AES-256-GCM + PBKDF2-HMAC-SHA256**（120,000回反復）ZIPアーカイブまたは平文JSON/ZIPとして出力・復元できます。

### Proプラン（100% 端末内AI ＆ 印刷・保険向けPDF出力）
- **端末内AIボックス解析タガー（`BinVisionTagger`）**: 開けたボックスの写真をOCRキーワード一致と色・コントラストヒューリスティクスで端末内解析し、アイテム名・カテゴリ・推定価額・ピン座標を自動提案。
- **家電・電動工具の銘板OCR（`ApplianceNameplateParser`）**: 機器の銘板からメーカー、型番、シリアル番号、電気定格（`V` / `A` / `W`）を完全オフラインで抽出。
- **印刷用マルチアップQRラベルシートPDF（`LabelSheetSpec` / `PdfExportEngine`）**: **Avery 5160（30面）**、**Avery 5163（10面）**、**Avery 5164（6面）**、**感熱 4×6** 用のPDFを、使用済み枠スキップ設定・中身サマリー付きで出力。
- **引っ越し目録＆家財保険再調達価額PDF（`InsuranceReportCalculator` / `PdfExportEngine`）**: カテゴリ別集計、明細一覧、ブレーカーディレクトリ、写真インデックスを含む複数ページの資料を出力。

---

## プライバシーとデュアルフレーバー構成

クレートピンはオープンソースのオフライン機能（`src/foss/`）と任意のGoogle Play連携（`src/play/`）を、`src/main/` のインターフェース背後に明確に分離しています。

| 機能 | `foss` フレーバー (F-Droid / IzzyOnDroid / GitHub) | `play` フレーバー (Google Play) |
|---|---|---|
| ネットワーク権限 | **削除済み（`INTERNET` と `ACCESS_NETWORK_STATE` に `tools:node="remove"`）** | `INTERNET` & `ACCESS_NETWORK_STATE`（オプトイン同期のみ） |
| OCR・ビジョンエンジン | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXingフォールバック** |
| アカウント認証 | ローカルオフラインプロフィールのみ（GMSゼロ） | Credential Manager + Firebase Auth による任意のGoogle OAuth |
| クラウド同期 | 無効（`isCloudSyncSupported = false`） | 任意のFirestoreメタデータ同期（未構成時はローカルプレビューへフォールバック） |
| 広告・トラッカー | **なし** | **なし** |
| 再現可能メタデータ | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### テナント＆データベース分離（Playクラウド同期）
`play` 版で任意のクラウドバックアップを有効にした場合、厳格な分離を実施します:
- **Firebase Auth テナント**: `crate-pin-y00ly`
- **名前付き Firestore データベース**: `crate-pin`
- **Firestore ドキュメントパス**: `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` に限定され、不変の `ownerUid` セキュリティルールで保護。
- **プライバシー保証**: クラウド文書にはPIIや課金情報を一切保存しません。サインアウト中は100%オフラインファーストで動作します。

### 専用の設定＆Pro管理ハブ
クレートピンには専用の **設定＆アカウントハブ** を備えています:
- **任意のサインイン／アカウント作成**: Credential Manager + Firebase Auth（メール/パスワード & Google）によるシームレスなGoogle OAuth。
- **アカウント削除**: リモートのクラウドデータを安全に消去するセルフサービス削除機能。
- **クレートピンProプラン管理**: AIボックスタギング、銘板OCR、Avery/感熱QRラベルPDF、保険評価レポートの検証と有効化。

---

## ソースからのビルドとテスト

**JDK 17** および **Android SDK Platform 35**（`minSdk = 26`、`compileSdk = 35`、`targetSdk = 35`）が必要です。

```bash
# 100% オープンソースの FOSS デバッグ APK をビルド（Google/Firebase 依存ゼロ）
./gradlew assembleFossDebug

# FOSS フレーバーの JVM + Robolectric ユニットテストを実行
./gradlew testFossDebugUnitTest
```

その他の便利なタスク:
- `./gradlew assembleFossRelease` — 再現可能なリリース用 FOSS APK
- `./gradlew detekt spotlessCheck lintFossDebug` — 静的解析、フォーマット検査、Android Lint

---

## 技術スタック

- **言語＆UI**: Kotlin `2.0.21`、Jetpack Compose (BOM `2024.12.01`)、Material 3 + `WindowSizeClass`、Navigation Compose
- **永続化**: Room `2.6.1` (KSP)、DataStore Preferences `1.1.1`、Kotlinx Serialization JSON `1.7.3`
- **カメラ＆ビジョン**: CameraX `1.4.2`、ExifInterface、ZXing Core `3.5.3`、Tesseract4Android `4.9.0` (`foss`)、ML Kit Text & Barcode (`play`)
- **システム連携**: Jetpack Glance `1.1.1`、Android `PdfDocument`、`FileProvider`、`javax.crypto` (`AES/GCM/NoPadding`)
- **品質＆ツール**: Detekt `1.23.7`、Spotless (`ktlint 1.4.1`)、JUnit 4、Robolectric `4.14.1`、Turbine `1.2.0`

---

## ライセンス

**Apache License, Version 2.0** の下でライセンスされています。全文は [`LICENSE`](../../LICENSE) を参照してください。
