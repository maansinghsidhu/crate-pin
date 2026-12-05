# 크레이트핀(CratePin) — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.cratepin`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 오프라인 우선 저장
모든 방, 보관함, 사진, 물품 평가액 및 차단기 패널 정보는 Room SQLite와 앱 내부 저장소를 통해 **100% 기기 내부에 로컬 저장**됩니다. 카메라 프레임, QR 스티커 스캔 및 명판 OCR 데이터는 절대 기기 밖으로 전송되지 않습니다.

## 2. 광고 제로 및 추적기 제로
크레이트핀에는 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 버전)
F-Droid, IzzyOnDroid 및 GitHub Releases를 통해 배포되는 오픈소스 `foss` 빌드는 `INTERNET` 및 `ACCESS_NETWORK_STATE` 권한을 완전히 제거하며 오픈소스 Tesseract 5 + ZXing을 사용합니다. 모든 재고, 사진, 차단기 지도 및 AES-256-GCM 암호화 ZIP 백업은 오직 사용자의 기기에만 머무릅니다.

## 4. 선택형 클라우드 동기화 (`play` 버전)
계정 로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 로그인 또는 이메일·비밀번호로 동기화를 활성화하면, 인증된 사용자 ID로 범위가 제한된 크레이트핀의 테넌트 격리 데이터베이스(`crate-pin` Firestore 데이터베이스)에 보관함 메타데이터(방 이름, 보관함 라벨, 물품 요약, 차단기 목록 및 요약 수치만 포함 — 보관함 사진이나 결제 자격 증명은 절대 전송되지 않음)만 동기화됩니다.

## 5. 암호화 백업 및 데이터 제어
사용자는 언제나 자신의 데이터에 대한 완전한 소유권과 제어권을 가집니다.
- **스튜디오** 또는 **설정**에서 사진이 포함된 전체 보관함을 **AES-256-GCM + PBKDF2-HMAC-SHA256** 암호화 ZIP 아카이브 또는 일반 JSON/ZIP으로 내보내고 복원할 수 있습니다.
- 탭 한 번으로 임시 썸네일과 내보낸 PDF/스티커 캐시 파일을 삭제할 수 있습니다.
- 기기의 로컬 보관함을 그대로 유지한 채 **설정 -> 계정 -> 계정 삭제**에서 언제든 클라우드 계정과 동기화된 클라우드 데이터를 영구 삭제하거나 [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin)을 통해 요청할 수 있습니다.
- 게시자 공식 개인정보 처리방침: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin)

## 6. 전기 안전 고지
크레이트핀의 차단기 지도와 분전함 문서는 개인 참고 기록 용도로만 제공됩니다. 항상 지역 전기 규정을 준수하고, 패널 점검 전 주 전원을 차단하며, 배선이나 부품을 만지기 전에 공인된 검전기로 무전압 상태를 반드시 확인하십시오.
