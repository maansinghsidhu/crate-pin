# CratePin — Deep QA Button, Feature, Screenshot & 13-Language Visual Audit Report

- **App / Package**: CratePin — `io.appfactory.cratepin` (`foss`), `com.cratepin` (`play`)
- **Branch / PR**: `feat/deep-qa-button-i18n-audit` → PR #3 (`https://github.com/maansinghsidhu/crate-pin/pull/3`)
- **Final Verified Commit**: `d87fb65a4bf53a78c0e359e78728584aefb0a7fa`
- **Final GitHub Actions Run**: [`#47721307905`](https://github.com/maansinghsidhu/crate-pin/actions/runs/47721307905) — **100% GREEN**
  - **Stage 1 — Compile, Lint & Unit Tests**: `success` (`spotlessCheck`, `detekt`, `lintFossDebug`, `compileFossDebugKotlin`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`)
  - **Stage 2 — Dual-Flavor R8 Release & KVM Maestro E2E**: `success` (Dual-flavor R8 release APKs built, FOSS binary purity passed with zero Firebase/GMS/Billing/`INTERNET`, **6/6 Maestro flows passed**, **46 button screenshots**, **26 i18n screenshots across all 13 locales**, zero `FATAL EXCEPTION` in `adb logcat`)
- **Locales Verified (13/13)**: `en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar` (`python scripts/validate_i18n.py crate-pin` → `[PASS] crate-pin: all i18n checks passed`)

---

## 1. Defects Found & Fixed During the Audit

### UI, Layout, Contrast & Interactive Behaviour Fixes
1. **Navy Dark Theme Header Low-Contrast Defect ([`AppRoot.kt`](../app/src/main/java/io/appfactory/cratepin/ui/AppRoot.kt))**:
   - **Found visually in** `37_settings_dark_theme.png`: `Scaffold(containerColor = Color.Transparent, ...)` did not pass `contentColor`, causing Material 3 `contentColorFor(Color.Transparent)` to fall back to `Color.Black`. In dark Navy theme, screen titles and back buttons rendered black-on-dark-navy.
   - **Fix**: Explicitly set `contentColor = MaterialTheme.colorScheme.onBackground` on `Scaffold`. Re-verified visually in run `47721307905` (`37_settings_dark_theme.png`): header title and back arrow now render in high-contrast chalk white (`#EEF4FB`).
2. **Photo Pin Canvas Scroll-Block Defect ([`InteractivePhotoPinCanvas.kt`](../app/src/main/java/io/appfactory/cratepin/ui/components/InteractivePhotoPinCanvas.kt))**:
   - **Fix**: Replaced unconditional `detectTransformGestures` with `pinCanvasTransformGestures` (`awaitEachGesture`) so single-finger vertical swipes at `zoomScale <= 1.01f` propagate cleanly to parent `LazyColumn` instead of consuming scroll events.
3. **Zone Chip Truncation (`RoomZone`) ([`VaultDialogs.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/VaultDialogs.kt))**:
   - **Fix**: Removed `.take(8)` cap on `ZoneType.entries` in `CreateRoomDialog` so all 11 zones (`Shed`, `Utility`, `Other` included) are selectable.
4. **Long-Locale Wrapping, Overflow & Clipping Fixes**:
   - [`VaultScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/VaultScreen.kt): Added `textAlign = TextAlign.Center` on the Demo Blueprint CTA button text so wrapped strings center cleanly (including Arabic RTL and Turkish).
   - [`BinDetailScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/BinDetailScreen.kt): Weighted header titles (`PinCanvasHeaderRow`, `StoredItemsHeader`, `PinInspectorCard`) with end padding and converted `PinInspectorCard` actions to `FlowRow`.
   - [`QrStickerCard.kt`](../app/src/main/java/io/appfactory/cratepin/ui/components/QrStickerCard.kt): Balanced equal-width `Share QR Sticker` and `Bind Custom QR` buttons (`maxLines = 2`, centered).
   - [`BreakersScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/BreakersScreen.kt) & [`LoadCenterDiagram.kt`](../app/src/main/java/io/appfactory/cratepin/ui/components/LoadCenterDiagram.kt): Stacked `BreakersHeaderRow` actions cleanly below header title in a horizontally scrollable row and added `weight(1f).padding(end = 8.dp)` to headers.
   - [`ScanScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/ScanScreen.kt) & [`StudioPdfSections.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/StudioPdfSections.kt): Removed `.take(6)` / `.take(8)` bin selector caps and weighted Studio card titles.
   - [`SettingsScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/SettingsScreen.kt) & [`SubscriptionScreen.kt`](../app/src/main/java/io/appfactory/cratepin/ui/screens/SubscriptionScreen.kt): Switched `SettingsAccountCard` header to `FlowRow` (fixing `de` badge mid-word wrapping) and allowed 2-line titles on `SettingsPlanCard`.

### Localization & String Resource Fixes
5. **Eliminated Remaining Hardcoded UI / Status Strings across [`CratePinViewModel.kt`](../app/src/main/java/io/appfactory/cratepin/ui/CratePinViewModel.kt) & `strings.xml` (All 13 Locales)**:
   - Localized `"Manual / DIY Sticker"` (`R.string.scan_engine_manual_diy`), `"Backup exceeds 50 MB size limit."` (`R.string.msg_err_backup_too_large`), and default insurance `packetTitle` (`R.string.studio_insurance_default_title`).
   - Added `snackbarMessage = statusMsg` feedback in `exportEncryptedBackup`.
   - Translated `legal_publisher_privacy_label` and `legal_account_deletion_portal_label` (removed `translatable="false"`), refined German (`values-de`) and Indonesian (`values-in`) wording, and expanded [`LocalizationTest.kt`](../app/src/test/java/io/appfactory/cratepin/LocalizationTest.kt) assertions across all 12 non-English locales.

### Test & CI Infrastructure Fixes
6. **Robolectric Test Determinism & Isolation ([`app/build.gradle.kts`](../app/build.gradle.kts), [`AuthScreenUiTest.kt`](../app/src/test/java/io/appfactory/cratepin/AuthScreenUiTest.kt), [`.github/workflows/ci.yml`](../.github/workflows/ci.yml))**:
   - Split Compose-rule `AuthScreenUiTest` out of `AuthSubscriptionSettingsTest` (preventing `Dispatchers.setMain` vs `AndroidUiDispatcher` collision), set `forkEvery = 1` + `maxParallelForks = 1`, added `~/.m2/repository/org/robolectric` cache + GCS Maven mirror (`ROBOLECTRIC_DEPENDENCY_REPO_URL`).
7. **KVM Maestro & 13-Locale Sweep Harness ([`.github/scripts/run-maestro-e2e.sh`](../.github/scripts/run-maestro-e2e.sh))**:
   - Executed flows sequentially in sorted order (`01_`–`06_`) with `< /dev/null` stdin isolation and automatic driver retry.
   - Added `dismiss_anr()` via `uiautomator dump` (`anr_show_background 0`) to clear transient `"System UI isn't responding"` emulator ANRs.
   - Polled `uiautomator dump` for the localized `vault_cd_settings` control before capturing `${LOCALE}_01_home.png`, eliminating cold-start splash captures across all 13 locales.

---

## 2. Button & Feature Verification Matrix (46 Screenshots)

Every interactive route, screen, toggle, dialog, sheet, and action was exercised on the real KVM API 33 emulator (`io.appfactory.cratepin`, run `47721307905`) and visually verified in `buttons_contact_sheet.png` + individual PNGs:

| # | Screenshot Filename | Maestro Flow | Verified Functional Outcome & Visual Verdict |
|---|---|---|---|
| 01 | `01_vault_empty_state.png` | `01_vault_and_bin_detail_flow` | Fresh state launches Vault (`0 Rooms · 0 Bins · 0 Items · $0`), empty card + CTAs crisp |
| 02 | `02_vault_first_room_created.png` | `01_vault_and_bin_detail_flow` | `+ Room` dialog saves `"Workshop"` (`1 Room`), room filter chip appears |
| 03 | `03_bin_detail_created.png` | `01_vault_and_bin_detail_flow` | `+ New Bin` saves `"Electrical Spares"` (`BIN-WOR-01`) and opens Bin Detail with QR card |
| 04 | `04_bin_item_added.png` | `01_vault_and_bin_detail_flow` | `Add Item` saves `"Multimeter"` (Room DB updated, `$45`, stored items `1`) |
| 05 | `05_bin_pin_dropped.png` | `01_vault_and_bin_detail_flow` | `Drop Pin` canvas tap saves pinned `"Test Leads"` (`(x,y)` pin + stored items `2`) |
| 06 | `06_bin_pin_unpinned.png` | `01_vault_and_bin_detail_flow` | Tapping pin -> `PinInspectorCard` -> `Unpin` clears coordinates while keeping item in list |
| 07 | `07_bin_edited.png` | `01_vault_and_bin_detail_flow` | `Edit Bin` icon updates `"Electrical Spares (Rev 2)"`; persisted & snackbar shown |
| 08 | `08_bin_custom_qr_bound.png` | `01_vault_and_bin_detail_flow` | `Bind Custom QR` saves custom payload & renders updated QR sticker code |
| 09 | `09_bin_share_sticker.png` | `01_vault_and_bin_detail_flow` | `Share QR Sticker` renders 360px PNG and opens Android System Sharesheet |
| 10 | `10_vault_bin_deleted.png` | `01_vault_and_bin_detail_flow` | `Delete Bin` confirmation dialog deletes bin (`0 Bins`), returns cleanly to Vault |
| 11 | `11_vault_demo_loaded.png` | `02_vault_demo_search_filters_flow` | `Load Demo House` seeds `4 Rooms · 5 Bins · 10 Items · $1,498 Insured` |
| 12 | `12_vault_room_filtered.png` | `02_vault_demo_search_filters_flow` | Room chip `"Basement Rack"` filters list strictly to basement bins |
| 13 | `13_vault_flag_fragile.png` | `02_vault_demo_search_filters_flow` | Flag chip `"Fragile"` filters to `"Winter Glass Ornaments"` (`BIN-ATT-04`) |
| 14 | `14_vault_flag_all.png` | `02_vault_demo_search_filters_flow` | Flag chip `"All"` restores full room bin list cleanly |
| 15 | `15_vault_search_to_breaker.png` | `02_vault_demo_search_filters_flow` | Search `"GFCI"` matches breaker `#5`; tapping hit navigates to Breakers Photo Map |
| 16 | `16_breakers_photo_map.png` | `03_breakers_full_flow` | Photo Pin Map renders demo 200A Load Center diagram with numbered circuit pins |
| 17 | `17_breakers_tripped_reset.png` | `03_breakers_full_flow` | `Reset #5` clears tripped banner alert & updates breaker `#5` status |
| 18 | `18_breakers_pin_added.png` | `03_breakers_full_flow` | `Pin Switch` tap saves new breaker `#9 Shop Compressor` directly onto canvas |
| 19 | `19_breakers_panel_diagram.png` | `03_breakers_full_flow` | `Panel Diagram` mode renders 2-column US load center schematic with `#9` ON pill |
| 20 | `20_breakers_circuit_list_cycled.png` | `03_breakers_full_flow` | `Circuit List` mode + rocker toggle cycles `#01 Kitchen Fridge` from `ON` to `OFF` |
| 21 | `21_breakers_deleted.png` | `03_breakers_full_flow` | Tapping `#9` -> `Delete Breaker` removes circuit `#9` cleanly |
| 22 | `22_breakers_panel_created.png` | `03_breakers_full_flow` | `+ Panel` creates `"Garage Subpanel"` (`100A`), active panel chip selected |
| 23 | `23_breakers_new_breaker.png` | `03_breakers_full_flow` | `+ Breaker` adds `"#1 EV Wallbox"` into newly created Garage Subpanel |
| 24 | `24_scan_qr_free.png` | `04_scan_and_studio_full_flow` | Scan tab (`QR Sticker` mode, `FREE` badge) renders camera/gallery & DIY field |
| 25 | `25_scan_qr_bound.png` | `04_scan_and_studio_full_flow` | `Resolve Sticker` + `Bind DIY Sticker to Selected Bin` binds `DIY-BOX-42`, shows `Open Matched Bin` |
| 26 | `26_scan_qr_reset.png` | `04_scan_and_studio_full_flow` | `Open Matched Bin` opens target Bin Detail; returning + `Reset` clears scanned state |
| 27 | `27_scan_pro_gate.png` | `04_scan_and_studio_full_flow` | `AI Bin Tagger (PRO)` on Free tier shows non-blocking `ProUpgradePreviewCard` gate |
| 28 | `28_scan_ai_bin_unlocked.png` | `04_scan_and_studio_full_flow` | `Unlock CratePin Pro` unlocks `PRO` mode and enables On-Device Bin Vision controls |
| 29 | `29_scan_ai_items_added.png` | `04_scan_and_studio_full_flow` | `Test Demo Tote` + adding suggested item saves `"Power & Hand Tool Kit"` to bin |
| 30 | `30_scan_nameplate_saved.png` | `04_scan_and_studio_full_flow` | `Serial OCR (PRO)` -> `Test Nameplate` -> `Save Extracted Appliance` saves `"Whirlpool WFW5620HW0"` |
| 31 | `31_studio_pro_unlocked.png` | `04_scan_and_studio_full_flow` | Studio tab reflects unlocked Pro label sheet & insurance dossier controls |
| 32 | `32_studio_label_sheet_configured.png` | `04_scan_and_studio_full_flow` | `Avery 5160 (30-Up)` + `+1` Skip Slot (`1`) + `BIN-BSM-01` filter updates PDF CTA dynamically |
| 33 | `33_studio_label_pdf_exported.png` | `04_scan_and_studio_full_flow` | `Export QR Sheet PDF` generates multi-up PDF and opens Sharesheet |
| 34 | `34_studio_insurance_pdf_exported.png` | `04_scan_and_studio_full_flow` | `Generate & Share PDF Packet` generates `cratepin-manifest-*.pdf` and opens Sharesheet |
| 35 | `35_studio_backup_exported.png` | `04_scan_and_studio_full_flow` | `Export Backup` with passphrase creates `.cratepin.zip` and opens Sharesheet |
| 36 | `36_settings_main.png` | `05_settings_and_subscription_full_flow` | Settings gear opens `CratePin Settings` with FOSS vault status card & controls |
| 37 | `37_settings_dark_theme.png` | `05_settings_and_subscription_full_flow` | `Navy` dark theme applies high-contrast `#EEF4FB` chalk ink across header & cards |
| 38 | `38_settings_preferences_updated.png` | `05_settings_and_subscription_full_flow` | `Vellum`, Dynamic Color, Haptics toggles, and `230V (IEC)` persist & render cleanly |
| 39 | `39_settings_language_dialog.png` | `05_settings_and_subscription_full_flow` | `Change` language opens radio dialog listing System Default + all 13 native scripts |
| 40 | `40_settings_cache_cleared.png` | `05_settings_and_subscription_full_flow` | `Clear Temporary Cache` confirmation clears cache safely (`0` bin photos lost) |
| 41 | `41_settings_privacy_dialog.png` | `05_settings_and_subscription_full_flow` | `Privacy Policy` dialog opens cleanly with full offline/deletion copy & external link |
| 42 | `42_settings_terms_dialog.png` | `05_settings_and_subscription_full_flow` | `Terms of Service` dialog opens cleanly |
| 43 | `43_settings_licenses_dialog.png` | `05_settings_and_subscription_full_flow` | `Open-Source Licenses` dialog lists Kotlin, Compose, Room, ZXing, Tesseract4Android, Fonts |
| 44 | `44_settings_dev_tier_pro.png` | `05_settings_and_subscription_full_flow` | `Developer & Tier Preview` expands & switches tier live to `PRO` with snackbar |
| 45 | `45_subscription_plan_activated.png` | `05_settings_and_subscription_full_flow` | `Manage Plan & Compare Tiers` -> `Lifetime` plan unlocks Pro (`Switch Back to Free Plan` active) |
| 46 | `46_subscription_restored.png` | `05_settings_and_subscription_full_flow` | `Switch Back to Free Plan` + `Restore` transitions cleanly with confirmation snackbar |

*(Flow `06_seed_demo_for_i18n.yaml` passed in `8s`, seeding the demo vault & 200A breaker map immediately prior to the 13-locale sweep so every locale home screenshot shows live populated cards, chips, counts, and metrics.)*

---

## 3. 13-Language Visual & RTL Verification (`i18n_contact_sheet.png` + 26 Full-Res PNGs)

| Locale | Native Display | Home Screenshot | Settings Screenshot | RTL / Script / Overflow Verdict |
|---|---|---|---|---|
| `en` | English | `en_01_home.png` | `en_02_settings.png` | Baseline reference — crisp alignment, zero clipping |
| `es` | Español (`CajaPin`) | `es_01_home.png` | `es_02_settings.png` | Clean wrapping, `GRATIS ILIMITADO`, `Cambiar` spaced cleanly |
| `pt-BR` | Português (Brasil) (`CaixaPin`) | `pt-BR_01_home.png` | `pt-BR_02_settings.png` | Zero clipping, long buttons wrap neatly (`Gerenciar plano e comparar`) |
| `fr` | Français (`CaissePin`) | `fr_01_home.png` | `fr_02_settings.png` | `Système / Vélin / Marine` + switch labels wrap cleanly without overlap |
| `de` | Deutsch (`KistePin`) | `de_01_home.png` | `de_02_settings.png` | Compound words (`Offline-Gerätetresor`, `Darstellungsoptionen`) intact; badge wraps cleanly |
| `it` | Italiano (`CassaPin`) | `it_01_home.png` | `it_02_settings.png` | `Preferenze planimetria` and segmented chips clean, zero truncation |
| `ja` | 日本語 (`クレートピン`) | `ja_01_home.png` | `ja_02_settings.png` | Crisp Noto CJK JP glyphs, balanced spacing across metrics & settings |
| `ko` | 한국어 (`크레이트핀`) | `ko_01_home.png` | `ko_02_settings.png` | Clean Hangul rendering across chips, counts, toggles, and language card |
| `zh-CN` | 简体中文 (`箱钉收纳`) | `zh-CN_01_home.png` | `zh-CN_02_settings.png` | Crisp Simplified Chinese rendering, clean alignment & contrast |
| `hi` | हिन्दी (`क्रेटपिन`) | `hi_01_home.png` | `hi_02_settings.png` | Clean Devanagari matra/ligature shaping, zero top/bottom clipping |
| `id` | Bahasa Indonesia (`CratePin`) | `id_01_home.png` | `id_02_settings.png` | Full Indonesian strings (`Ubah`, `Brankas Perangkat Offline`), zero overlap |
| `tr` | Türkçe (`KutuPin`) | `tr_01_home.png` | `tr_02_settings.png` | Turkish diacritics (`Ş, Ğ, Ü, Ç, İ`) clean, bottom tabs & cards crisp |
| `ar` | العربية (`كريت بن`) | `ar_01_home.png` | `ar_02_settings.png` | **Full RTL**: bottom nav, stats strip, chips, back arrow (`→`), and toggles properly mirrored; centered 2-line demo CTA clean; zero crashes |
