# 크레이트핀 (CratePin)

**Android용 오프라인 우선 가정 재고 정리, 인터랙티브 사진 핀 고정, QR 보관함 추적기 및 차단기 패널 지도 앱 — 광고 제로, 물품 수량 제한 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> 배포 채널: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## 비주얼 아이덴티티 & 네이티브 Android 기능

**건축 청사진 및 촉각 라벨 메이커 그리드** 미학으로 설계 ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **테마**: 제도용 양피지(라이트)와 청사진 네이비(다크) 테마, 내장 오프라인 폰트(`Space Grotesk`, `Plus Jakarta Sans`, 고정폭 숫자 `JetBrains Mono`) 및 선택형 Material You 동적 색상.
- **Jetpack Glance 위젯 (`QuickBoxBreakerWidgetReceiver`)**: 보관함 및 차단기 수량, 중요/트립 회로 알림, 원탭 QR 스캔을 제공하는 크기 조절 가능 홈 화면 위젯.
- **앱 바로가기**: `보관함 QR 스캔`, `차단기 지도`, `새 보관함` (`res/xml/shortcuts.xml`).
- **공유 시트 수신기**: 카메라나 갤러리의 모든 이미지(`image/*`)를 크레이트핀으로 직접 공유해 물품 핀을 꽂거나 명판 OCR을 실행하세요.

---

## 무료(Free) vs 프로(Pro) 기능 비교

크레이트핀은 깔끔한 `EntitlementRepository`(`BuildConfig.BILLING_ENABLED = false`)와 설정 내 실시간 **무료 ↔ 프로 미리보기** 전환 스위치를 제공해 결제 자격 증명 없이 모든 흐름을 오프라인으로 테스트할 수 있습니다.

### 무료 플랜 (무제한 기본 보관함)
- **방, 보관함, 물품 & 분전함 무제한**: 100개 제한이나 구독 장벽이 전혀 없습니다.
- **인터랙티브 사진 핀 고정 (`InteractivePhotoPinCanvas`)**: 열린 상자, 공구함, 분전함 사진을 핀치 줌(`1x–4x`) 및 이동하며 드래그 가능한 번호 핀(정규화 좌표 `[0f..1f]`)을 바로 배치합니다.
- **차단기 패널 매퍼 (`LoadCenterDiagram`)**: 슬롯 번호, 암페어, 전압, 극수, 종류(`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), 연결된 방 및 `ON` / `OFF` / `TRIPPED` 상태를 추적하는 2열 분전함 도면.
- **오프라인 QR 라벨 & DIY 스티커 연결 (`QrPayloadCodec`)**: ZXing으로 `cratepin://bin/...` 및 `cratepin://breaker/...` QR 코드를 생성하거나 기존 시판 바코드·DIY 스티커(`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`)를 스캔해 바인딩합니다.
- **암호화 로컬 ZIP 백업 (`EncryptedVaultCodec`)**: 방, 보관함, 물품, 패널, 차단기 및 내장 사진을 비밀번호로 보호된 **AES-256-GCM + PBKDF2-HMAC-SHA256**(120,000회 반복) ZIP 아카이브 또는 일반 JSON/ZIP으로 내보내고 복원합니다.

### 프로 플랜 (100% 온디바이스 AI & 인쇄/보험 PDF)
- **온디바이스 AI 보관함 태거 (`BinVisionTagger`)**: 열린 상자 사진을 기기 내에서 OCR 키워드 매칭과 색상/대비 휴리스틱으로 분석해 물품 라벨, 카테고리, 추정 가치 및 핀 좌표를 자동 제안합니다.
- **가전 및 공구 명판 OCR (`ApplianceNameplateParser`)**: 장비 명판에서 브랜드, 모델 번호, 시리얼 번호, 전기 정격(`V` / `A` / `W`)을 완전 오프라인으로 추출합니다.
- **인쇄용 다중 QR 라벨 시트 PDF (`LabelSheetSpec` / `PdfExportEngine`)**: **Avery 5160(30면)**, **Avery 5163(10면)**, **Avery 5164(6면)**, **감열 4×6** 인쇄용 PDF를 시작 슬롯 건너뛰기 및 내용 요약과 함께 생성합니다.
- **이사 목록 & 주택 보험 재조달가액 PDF (`InsuranceReportCalculator` / `PdfExportEngine`)**: 카테고리별 합계, 세부 품목 내역, 차단기 디렉터리, 사진 색인이 포함된 다중 페이지 PDF 보고서를 내보냅니다.

---

## 개인정보 보호 & 듀얼 플레이버 아키텍처

크레이트핀은 오픈소스 오프라인 도구(`src/foss/`)와 선택적 Google Play 통합(`src/play/`)을 깔끔한 `src/main/` 인터페이스 뒤로 분리합니다.

| 기능 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
|---|---|---|
| 네트워크 권한 | **제거됨 (`INTERNET` 및 `ACCESS_NETWORK_STATE`에 `tools:node="remove"`)** | `INTERNET` & `ACCESS_NETWORK_STATE` (선택적 동기화 전용) |
| OCR & 비전 엔진 | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing 폴백** |
| 계정 인증 | 로컬 오프라인 프로필만 사용 (GMS 제로) | Credential Manager + Firebase Auth를 통한 선택적 Google OAuth |
| 클라우드 동기화 | 비활성화 (`isCloudSyncSupported = false`) | 선택적 Firestore 메타데이터 동기화 (미구성 시 로컬 미리보기 폴백) |
| 광고 / 추적기 | **없음** | **없음** |
| 재현 가능한 메타데이터 | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### 테넌트 & 데이터베이스 격리 (Play 클라우드 동기화)
`play` 빌드에서 선택적 클라우드 백업을 구성한 경우 엄격한 테넌트·DB 격리가 적용됩니다:
- **Firebase Auth 테넌트**: `crate-pin-y00ly`
- **지정 Firestore 데이터베이스**: `crate-pin`
- **Firestore 문서 경로**: 불변 `ownerUid` 보안 규칙이 적용된 `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` 하위 경로로 엄격히 제한.
- **개인정보 보장**: 클라우드 문서에 개인식별정보(PII)나 결제 필드가 전혀 저장되지 않습니다. 로그아웃 시 로컬 데이터는 100% 오프라인 우선으로 유지됩니다.

### 전용 설정 허브 & 프로 관리
크레이트핀은 전용 **설정 & 계정 허브**를 포함합니다:
- **선택적 로그인 / 회원가입**: Credential Manager + Firebase Auth(이메일/비밀번호 및 Google)를 통한 원활한 Google OAuth.
- **계정 삭제**: 원격 클라우드 데이터를 안전하게 삭제하는 완전한 셀프 서비스 계정 해지.
- **크레이트핀 프로 플랜 관리**: AI 보관함 태깅, 명판 OCR, 다중 Avery/감열 QR 라벨 PDF 및 보험 평가 리포트를 테스트하고 잠금 해제하기 위한 무료 ↔ 프로 전환.

---

## 소스에서 빌드 및 테스트

**JDK 17** 및 **Android SDK Platform 35**(`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)가 필요합니다.

```bash
# 100% 오픈소스 FOSS 디버그 APK 빌드 (Google/Firebase 의존성 제로)
./gradlew assembleFossDebug

# FOSS 플레이버용 JVM + Robolectric 단위 테스트 실행
./gradlew testFossDebugUnitTest
```

기타 유용한 작업:
- `./gradlew assembleFossRelease` — 재현 가능한 릴리스 FOSS APK
- `./gradlew detekt spotlessCheck lintFossDebug` — 정적 분석, 포맷팅 검사 및 Android Lint

---

## 기술 스택

- **언어 & UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **데이터 저장**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **카메라 & 비전**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **시스템 통합**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **품질 & 도구**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## 라이선스

**Apache License, Version 2.0**에 따라 라이선스가 부여됩니다. 전체 내용은 [`LICENSE`](../../LICENSE)를 참조하세요.
