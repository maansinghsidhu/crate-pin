# 箱钉收纳（CratePin）— 隐私政策

**最后更新：** 2026-12-03 · **应用包名：** `io.appfactory.cratepin`

> **语言：** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 离线优先存储
所有房间、收纳箱、照片、物品估值和断路器配电箱数据均 **100% 本地存储** 在您设备的 Room SQLite 数据库与应用内部存储中。相机画面、二维码扫描和铭牌 OCR 识别绝不会离开您的手机。

## 2. 零广告与零追踪器
箱钉收纳不包含**任何广告 SDK**、**行为分析统计**或**第三方追踪库**。

## 3. 开源离线模式（`foss` 构建版）
开源的 `foss` 构建版（发布于 F-Droid、IzzyOnDroid 和 GitHub Releases）彻底移除了 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限，仅使用开源 Tesseract 5 与 ZXing。所有清单数据、照片、电箱图和 AES-256-GCM 加密 ZIP 备份均完全保留在您的设备本地。

## 4. 可选云端同步（`play` 构建版）
登录账号完全自愿。如果您在 Google Play 版中选择通过 Google 登录或邮箱密码开启同步，仅有保险库元数据（房间名称、箱贴标签、物品摘要、断路器排期与统计数量——绝不包含收纳箱照片或账单凭据）会被同步到箱钉收纳独立的租户隔离数据库（`crate-pin` Firestore 数据库），且严格受限于您的已验证用户 ID。

## 5. 加密备份与数据控制权
您始终拥有数据的完整所有权与控制权：
- 直接在**工作室**或**设置**中，将整套保险库（含照片）导出或恢复为 **AES-256-GCM + PBKDF2-HMAC-SHA256** 加密 ZIP 归档或普通 JSON/ZIP。
- 一键清除临时缩略图与导出的 PDF/贴纸缓存文件。
- 随时在**设置 -> 账号 -> 删除账号**或通过 [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin) 永久删除您的云端账号及同步的云端数据，同时完好保留本地设备保险库。
- 查看发布者官方政策：[Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin)。

## 6. 用电安全免责声明
箱钉收纳的断路器地图与配电箱文档仅供参考记录使用。请务必遵守当地电气规范，检修配电箱前切断总电源，并在触碰任何电线或元件前使用经认证的验电笔确认零电压。
