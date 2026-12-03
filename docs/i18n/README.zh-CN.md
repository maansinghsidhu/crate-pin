# 箱钉收纳 (CratePin)

**适用于 Android 的离线优先家居清单、照片交互式图钉标注、二维码收纳箱追踪与断路器配电箱图应用 — 零广告、零物品数量上限。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> 分发渠道：**F-Droid** · **IzzyOnDroid** · **GitHub Releases (FOSS APK)** · **Google Play (Play AAB)**

---

## 视觉设计与原生 Android 特性

采用**建筑蓝图与触感标签机网格**设计语言（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）：
- **主题**：制图羊皮纸（浅色）与工程蓝图深蓝（深色），内置离线字体（`Space Grotesk`、`Plus Jakarta Sans`、等宽数字 `JetBrains Mono`），支持可选 Material You 动态取色。
- **Jetpack Glance 桌面微件（`QuickBoxBreakerWidgetReceiver`）**：可调整大小的主屏幕微件，实时显示收纳箱与断路器数量、关键/跳闸电路提醒及一键扫码。
- **应用快捷方式**：`扫描箱码`、`电箱图` 与 `新建收纳箱`（`res/xml/shortcuts.xml`）。
- **系统分享接收**：从相机或相册将任意图片（`image/*`）直接分享到箱钉收纳，进行图钉标注或铭牌 OCR。

---

## 免费版 vs Pro 版功能对比

箱钉收纳采用干净的 `EntitlementRepository`（`BuildConfig.BILLING_ENABLED = false`），在设置中提供运行时 **免费 ↔ Pro 预览** 切换开关，无需计费凭据即可离线完整测试所有流程。

### 免费版（无限核心保险库）
- **无限房间、收纳箱、物品与配电箱**：告别 100 件数量限制与强制订阅墙。
- **交互式照片插钉（`InteractivePhotoPinCanvas`）**：双指缩放（`1x–4x`）并拖动敞开的收纳箱、工具挂板或配电箱照片，直接放置可拖拽的编号图钉（`[0f..1f]` 归一化坐标）。
- **断路器配电箱绘制器（`LoadCenterDiagram`）**：双列配电箱拓扑图，记录槽位号、额定电流、电压、极数、类型（`STANDARD`、`GFCI`、`AFCI`、`DUAL_FUNCTION`、`TWO_POLE_240V`、`MAIN`）、关联房间及 `ON` / `OFF` / `TRIPPED` 状态。
- **离线二维码标签与 DIY 贴纸绑定（`QrPayloadCodec`）**：使用 ZXing 生成 `cratepin://bin/...` 与 `cratepin://breaker/...` 二维码，或扫描绑定已有条码及手工贴纸（`QR`、`Data Matrix`、`Code 128`、`Code 39`、`EAN-13`、`UPC-A`）。
- **加密本地 ZIP 备份（`EncryptedVaultCodec`）**：将房间、收纳箱、物品、配电箱、断路器及内嵌照片导出或恢复为密码保护的 **AES-256-GCM + PBKDF2-HMAC-SHA256**（120,000 次迭代）ZIP 归档，或普通 JSON/ZIP。

### Pro 版（100% 端侧 AI 与打印/保险 PDF 导出）
- **端侧 AI 装箱视觉标注（`BinVisionTagger`）**：通过本地 OCR 关键词匹配与色彩/对比度启发式算法分析敞开收纳箱照片，自动推荐物品名称、分类、估值与图钉坐标。
- **家电与工具铭牌 OCR（`ApplianceNameplateParser`）**：完全离线从设备铭牌提取品牌、型号、序列号及电气参数（`V` / `A` / `W`）。
- **多联二维码标签纸 PDF（`LabelSheetSpec` / `PdfExportEngine`）**：生成可用于打印的 **Avery 5160（30贴）**、**Avery 5163（10贴）**、**Avery 5164（6贴）** 和 **4×6 热敏纸** PDF，支持跳过已用格位及内嵌物品摘要。
- **搬家清单与房屋保险重置价值 PDF（`InsuranceReportCalculator` / `PdfExportEngine`）**：导出包含分类估值汇总、明细清单、断路器目录和照片索引的多页档案。

---

## 隐私保护与双风味（Dual-Flavor）架构

箱钉收纳将开源离线工具（`src/foss/`）与可选 Google Play 集成（`src/play/`）清晰隔离在 `src/main/` 接口之后。

| 能力 | `foss` 风味版 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味版 (Google Play) |
|---|---|---|
| 网络权限 | **完全移除（对 `INTERNET` 和 `ACCESS_NETWORK_STATE` 使用 `tools:node="remove"`）** | `INTERNET` 与 `ACCESS_NETWORK_STATE`（仅限自愿开启的同步） |
| OCR 与视觉引擎 | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + ZXing 回退** |
| 账号认证 | 仅本地离线档案（零 GMS） | 通过 Credential Manager + Firebase Auth 提供可选 Google OAuth |
| 云端同步 | 已禁用（`isCloudSyncSupported = false`） | 可选自愿开启 Firestore 元数据同步（未配置时自动回退本地预览） |
| 广告 / 追踪器 | **无** | **无** |
| 可重现构建元数据 | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### 租户与数据库隔离（Play 云端同步）
在 `play` 构建中启用可选云备份时，箱钉收纳执行严格的租户隔离：
- **Firebase Auth 租户**：`crate-pin-y00ly`
- **独立命名 Firestore 数据库**：`crate-pin`
- **Firestore 文档路径**：严格限定于 `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)`，配合不可变 `ownerUid` 安全规则。
- **隐私承诺**：云端文档绝不存储个人敏感信息（PII）或账单字段；退出登录后本地保险库保持 100% 离线优先。

### 专属设置中心与 Pro 管理
箱钉收纳提供独立的**设置与账号中心**：
- **可选登录/注册**：通过 Credential Manager + Firebase Auth（邮箱/密码及 Google）提供顺畅的 Google OAuth。
- **账号注销**：完整的自助注销流程，安全清除远程云端数据。
- **箱钉收纳 Pro 方案管理**：实时免费 ↔ Pro 切换与订阅状态展示，用于测试与解锁 AI 装箱标注、铭牌 OCR、多联 Avery/热敏二维码 PDF 及保险估值报告。

---

## 从源码构建与测试

需要 **JDK 17** 和 **Android SDK Platform 35**（`minSdk = 26`、`compileSdk = 35`、`targetSdk = 35`）。

```bash
# 构建 100% 开源的 FOSS 调试 APK（零 Google/Firebase 依赖）
./gradlew assembleFossDebug

# 运行 FOSS 风味的 JVM + Robolectric 单元测试
./gradlew testFossDebugUnitTest
```

其他常用命令：
- `./gradlew assembleFossRelease` — 可重现的 FOSS 发布版 APK
- `./gradlew detekt spotlessCheck lintFossDebug` — 静态代码检查、格式化校验与 Android Lint

---

## 技术栈

- **语言与 UI**：Kotlin `2.0.21`、Jetpack Compose (BOM `2024.12.01`)、Material 3 + `WindowSizeClass`、Navigation Compose
- **持久化**：Room `2.6.1` (KSP)、DataStore Preferences `1.1.1`、Kotlinx Serialization JSON `1.7.3`
- **相机与视觉**：CameraX `1.4.2`、ExifInterface、ZXing Core `3.5.3`、Tesseract4Android `4.9.0` (`foss`)、ML Kit Text & Barcode (`play`)
- **系统集成**：Jetpack Glance `1.1.1`、Android `PdfDocument`、`FileProvider`、`javax.crypto` (`AES/GCM/NoPadding`)
- **质量工具**：Detekt `1.23.7`、Spotless (`ktlint 1.4.1`)、JUnit 4、Robolectric `4.14.1`、Turbine `1.2.0`

---

## 开源协议

基于 **Apache License, Version 2.0** 许可开源。详见 [`LICENSE`](../../LICENSE)。
