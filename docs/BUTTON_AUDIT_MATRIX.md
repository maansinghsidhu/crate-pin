# CratePin Button, Feature & Screen Audit Matrix

**App**: CratePin (`io.appfactory.cratepin` FOSS / `com.cratepin` Play)  
**Scope**: Complete inventory of every screen, navigation route, dialog, sheet, toggle, chip, and interactive control.  
**Audit Method**: Full source-code inspection + fixes applied for every defect found before Maestro KVM E2E verification.

---

## 1. Global Navigation & Native Superpowers

| Component | Control / Trigger | Expected Real Function | Code Status |
|---|---|---|---|
| Bottom Navigation / Side Rail (`AppRoot.kt`) | `Vault` tab (`R.string.nav_vault`) | Switches `activeTab` to `VAULT` and closes any sub-route | Verified |
| Bottom Navigation / Side Rail (`AppRoot.kt`) | `Breakers` tab (`R.string.nav_breakers`) | Switches `activeTab` to `BREAKERS` and closes any sub-route | Verified |
| Bottom Navigation / Side Rail (`AppRoot.kt`) | `Scan` tab (`R.string.nav_scan`) | Switches `activeTab` to `SCAN` and closes any sub-route | Verified |
| Bottom Navigation / Side Rail (`AppRoot.kt`) | `Studio` tab (`R.string.nav_studio`) | Switches `activeTab` to `STUDIO` and closes any sub-route | Verified |
| Glance Widget (`QuickBoxBreakerWidget.kt`) | Widget body tap | Launches `MainActivity` with `ACTION_SEARCH_LOOKUP` into Vault | Verified |
| Glance Widget (`QuickBoxBreakerWidget.kt`) | `Scan QR` pill tap | Launches `MainActivity` with `ACTION_SCAN_QR` into Scan tab | Verified |
| Glance Widget (`QuickBoxBreakerWidget.kt`) | Breakers count tap | Launches `MainActivity` with `ACTION_BREAKER_MAP` into Breakers tab | Verified |
| App Shortcuts (`shortcuts.xml`) | `Scan Bin QR`, `Breaker Map`, `New Bin` | Opens Scan, Breakers, or triggers New Bin/Room dialog on Vault | Verified |
| Share Target (`MainActivity.kt`) | `ACTION_SEND` (`image/*`) | Opens Scan tab and analyzes shared photo URI | Verified |

---

## 2. Vault Screen (`VaultScreen.kt` & `VaultDialogs.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| Settings Gear Icon (`vault_cd_settings`) | Opens `SettingsScreen` (`AppSubRoute.SETTINGS`) | Verified |
| `+ New Bin` (`vault_action_new_bin`) | Opens `CreateRoomDialog` if no rooms exist, else `BinEditorDialog` | Verified |
| `+ Room` (`vault_action_new_room`) | Opens `CreateRoomDialog` to create a Room/Zone | Verified |
| `Scan QR` (`vault_action_scan_qr`) | Navigates directly to Scan tab (`QR_SCANNER` mode) | Verified |
| Unified Search Input (`vault_search_placeholder`) | Runs live Room FTS5 / SQL-escaped fallback search across bins, items, and breakers | Verified |
| Search Clear Button (`vault_cd_clear_search`) | Clears search query and restores bin browse list | Verified |
| `SearchHitCard` tap | Opens `BinDetailScreen` (bin/item hit) or `Breakers` tab (breaker hit) | Verified |
| `Create First Room` (`vault_empty_create_first`) | Opens `CreateRoomDialog` from empty blueprint state | Verified |
| `Load Demo House (5 Bins + 200A Breaker Map)` | Seeds 4 rooms, 5 bins, 10 items, 1 panel, 8 breakers + sample photos into Room DB | Verified |
| Room Filter Chips (`All Rooms` + room names) | Filters bin list by `selectedRoomIdFilter` | Verified |
| Flag Filter Chips (`All`, `Fragile`, `Seasonal`, `Widget Pinned`) | Filters bin list by `BinFlagFilter` | Verified |
| `Create Storage Bin` (empty filtered state) | Opens `BinEditorDialog` pre-selected with active room filter | Verified |
| `StorageBinCard` tap | Opens `BinDetailScreen` for selected bin | Verified |
| `CreateRoomDialog` Zone Chips | Selects `ZoneType` (all 11 types) | **Fixed** (removed `.take(8)` cap that hid `Shed`, `Utility`, `Other`) |
| `CreateRoomDialog` -> `Save Room` / `Cancel` | Persists new `RoomZone` to Room DB + snackbar, or dismisses | Verified |
| `BinEditorDialog` -> Room chips, Fragile/Seasonal/Widget checkboxes, `Save Bin`, `Cancel` | Persists `StorageBin`, updates widget, opens `BinDetailScreen` | Verified |

---

## 3. Bin Detail Screen (`BinDetailScreen.kt`, `InteractivePhotoPinCanvas.kt`, `QrStickerCard.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| Back Arrow (`bin_detail_cd_back`) | Returns to Vault main list (and handles system `BackHandler`) | Verified |
| Edit Bin Icon (`bin_detail_cd_edit`) | Opens `BinEditorDialog` pre-filled with current bin | Verified |
| Delete Bin Icon (`bin_detail_cd_delete`) | Opens confirmation `AlertDialog` -> `Delete` removes bin & items / `Cancel` | Verified |
| `Drop Pin` / `Done Pinning` Chip | Toggles `isAddPinMode` for interactive photo pin placement | **Fixed** (added `weight(1f)` to header title to avoid long-locale crowding) |
| Canvas Tap (when `isAddPinMode` active) | Captures normalized `(x, y)` coordinates and opens `ItemEditorDialog` | Verified |
| Canvas Pinch-Zoom & Pan + `Reset zoom` Icon | Zooms 1x–4x, pans within bounds, resets zoom/pan to 1.0x | Verified |
| `Attach Photo` / `Change Photo` HUD Pill | Launches `PickVisualMedia(ImageOnly)` and saves oriented JPEG to bin | Verified |
| Pin Marker Tap / Drag | Tap selects pin & opens `PinInspectorCard`; drag persists new `(x, y)` | Verified |
| `PinInspectorCard` -> `Edit`, `Unpin`, `Delete` | Opens `ItemEditorDialog`, clears pin `(x, y)`, or deletes item | **Fixed** (switched action row to `FlowRow` + weighted title for long locales) |
| `Add Item` (`bin_detail_add_item`) | Opens `ItemEditorDialog` to add an item to current bin | **Fixed** (added `weight(1f)` to section title) |
| `BinItemRow` tap / Pin Icon tap | Row tap opens `ItemEditorDialog`; pin icon selects pin on canvas | Verified |
| `ItemEditorDialog` -> `Save Item` / `Cancel` | Validates price, computes cents, persists `InventoryItem` to Room DB | Verified |
| `Share QR Sticker` (`qr_card_share_button`) | Renders 360px QR sticker PNG and launches Android share chooser | **Fixed** (equal-weight buttons with 2-line wrap to avoid clipping) |
| `Bind Custom QR` (`qr_card_edit_button`) | Opens `BindCustomQrDialog` -> `Save QR Tag` binds external QR payload to bin | Verified |

---

## 4. Breakers Screen (`BreakersScreen.kt`, `BreakersDialogs.kt`, `LoadCenterDiagram.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| `+ Panel` (`breakers_new_panel_btn`) | Opens `CreatePanelDialog` to add a new electrical panel | **Fixed** (stacked header actions into scrollable row below title to prevent long-locale squeezing) |
| `+ Breaker` (`breakers_new_breaker_btn`) | Opens `BreakerEditorDialog` for active panel | **Fixed** (included in stacked header action row) |
| `Reset #N` (`TrippedAlertStrip`) | Cycles first tripped breaker status via `cycleBreakerStatus` | **Fixed** (added end padding on alert text column) |
| `Create Breaker Panel` / `Load Demo Blueprint` (empty state) | Opens `CreatePanelDialog` or seeds demo blueprint | Verified |
| Panel Selector `FilterChip`s | Switches `activePanelId` across configured panels | Verified |
| View Mode Segmented Control (`Photo Pin Map`, `Panel Diagram`, `Circuit List`) | Switches `BreakerViewMode` | Verified |
| `Pin Switch` / `Done Pinning` Chip (Photo Pin Map) | Toggles `isAddPinMode` on panel photo canvas | **Fixed** (added `weight(1f)` to panel title) |
| Panel Photo Canvas (`Attach/Change Photo`, Tap-drop, Drag, Select, Reset Zoom) | Attaches panel photo, places/moves breaker pins, opens `BreakerPinInspectorCard` | Verified |
| `BreakerPinInspectorCard` -> `Status: ...` / `Edit` | Cycles breaker `ON -> OFF -> TRIPPED -> ON`, or opens `BreakerEditorDialog` | Verified |
| `LoadCenterDiagram` -> `MiniBreakerHandle` / Cell Tap | Handle cycles breaker status; cell tap opens `BreakerEditorDialog` | **Fixed** (added `weight(1f)` to `PanelHeaderBus` title column) |
| `BreakerRockerTile` -> Rocker Switch / Tile Tap | Rocker switch cycles status with spring + haptic; tile opens `BreakerEditorDialog` | Verified |
| `CreatePanelDialog` -> `Save Panel` / `Cancel` | Persists `BreakerPanel` and sets active panel | Verified |
| `BreakerEditorDialog` -> Voltage/Pole, Type, Status, Room, Critical checkbox, `Save Breaker`, `Delete`, `Cancel` | Persists or deletes `CircuitBreaker` and updates widget | Verified |

---

## 5. Scan Screen (`ScanScreen.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| Mode Selector (`QR Sticker`, `AI Bin Tagger (PRO)`, `Serial OCR (PRO)`) | Switches `ScanStudioMode` | Verified |
| `ProUpgradePreviewCard` -> `Unlock CratePin Pro` / `Compare Free vs. Pro` | Switches tier to `PRO` or navigates to `SubscriptionScreen` | Verified |
| `Grant Camera Permission` | Requests `Manifest.permission.CAMERA` | Verified |
| Torch Toggle (`scan_cd_toggle_flashlight`) | Toggles CameraX torch state | Verified |
| `Capture & Analyze` (Pro modes with camera active) | Captures next camera frame and runs Tesseract / ML Kit OCR + scene hints | Verified |
| `Inspect Photo from Gallery` | Launches `PickVisualMedia(ImageOnly)` and runs QR/OCR analysis | Verified |
| QR Mode -> `Resolve Sticker` / `Reset` | Parses QR payload (`Manual / DIY Sticker` localized) and looks up matched bin/breaker | **Fixed** (localized engine label via `R.string.scan_engine_manual_diy`) |
| QR Mode -> `Open Matched Bin` | Navigates to Vault and opens matched `BinDetailScreen` | Verified |
| QR Mode -> Target Bin Chips + `Bind DIY Sticker to Selected Bin` | Binds unbound QR payload to selected bin | **Fixed** (removed `.take(6)` chip cap) |
| AI Bin Tagger -> `Test Demo Tote` / `Analyze` / Target Bin Chips / `Add N Item(s) to Bin` | Runs `BinVisionTagger` and inserts tagged `InventoryItem`s with pins | **Fixed** (removed `.take(6)` chip cap) |
| Serial OCR -> `Test Nameplate` / `Extract` / Target Bin Chips / `Save Extracted Item` | Runs `ApplianceNameplateParser` and saves appliance item with model/serial | **Fixed** (removed `.take(6)` chip cap) |

---

## 6. Studio Screen (`StudioScreen.kt` & `StudioPdfSections.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| Settings Gear Icon (`vault_cd_settings`) | Opens `SettingsScreen` | Verified |
| Label Sheet Card -> Pro Gate (`Unlock CratePin Pro` / `Compare Free vs. Pro`) | Unlocks Pro preview or opens `SubscriptionScreen` | Verified |
| Label Sheet Card -> Template Chips (`Avery 5160/5163/5164`, `Thermal 4×6`) | Selects `LabelSheetTemplate` and updates preview grid | Verified |
| Label Sheet Card -> `-1` / `+1` Skip Slot Buttons | Adjusts `startSlotOffset` within page capacity | Verified |
| Label Sheet Card -> Bin Selection Chips | Toggles bins included in label sheet | **Fixed** (removed `.take(8)` cap; added `weight(1f)` to header title) |
| Label Sheet Card -> `Export QR Sheet PDF` | Generates multi-up PDF and launches Android share sheet | Verified |
| Insurance Card -> Pro Gate / Packet Title / Photo & Breaker Checkboxes / `Generate & Share PDF Packet` | Configures and exports replacement-value PDF dossier | **Fixed** (localized default packet title across all 13 locales; added `weight(1f)` to header title) |
| Encrypted Backup Card -> Passphrase, `Export Backup`, `Restore` | Exports AES-256-GCM / plain ZIP and shares it; restores via `OpenDocument` | **Fixed** (localized 50 MB size limit error; added snackbar feedback) |
| Account & Settings Hub Card -> `Open Settings`, `CratePin Pro`, `Sign In for Cloud Sync` (Play) | Navigates to Settings, Subscription, or Auth sub-route | Verified |

---

## 7. Settings, Auth & Subscription Screens (`SettingsScreen.kt`, `SettingsDialogs.kt`, `AuthScreen.kt`, `SubscriptionScreen.kt`)

| Control / Button | Expected Real Function | Code Status |
|---|---|---|
| `SettingsScreen` -> Back Arrow | Returns from `SETTINGS` sub-route | Verified |
| `SettingsAccountCard` -> `Sign In / Create Account` (Play), `Sync Now`, `Log Out`, `Delete Account`, `Account Deletion Portal` | Opens Auth, triggers tenant Firestore sync, logout confirm, 2-step delete + reauth, or deletion portal URL | **Fixed** (translated `Account Deletion Portal` & `Northfield Software Ltd Privacy Policy` labels across all 13 locales) |
| `SettingsPlanCard` -> `Manage Plan & Compare Tiers` | Opens `SubscriptionScreen` | Verified |
| `SettingsPreferencesCard` -> Theme (`System`, `Vellum`, `Navy`), `Dynamic Color` switch, `Tactile Haptics` switch, `Default Breaker Voltage` (`120V`, `230V`) | Persists all preferences to DataStore and applies live | Verified |
| `SettingsLanguageCard` -> Row tap -> `LanguagePickerDialog` | Opens 13-language picker (`System Default` + 13 locales) and applies via `AppLocaleManager` | **Fixed** (added end padding on weighted label row) |
| `SettingsDataPrivacyCard` -> `Export ZIP`, `Restore`, `Clear Temporary Cache`, `Privacy Policy`, `Terms of Service` | Exports/restores backup, clears cache with confirmation, opens legal dialogs | **Fixed** (`Export ZIP` now also shows visible snackbar on SettingsScreen) |
| `SettingsAboutCard` -> `Rate CratePin`, `Share CratePin`, `Send Feedback`, `Open-Source Licenses` | Opens store/GitHub URL, share sheet, mailto/GitHub issues, licenses dialog | Verified |
| `CollapsibleDeveloperPreviewCard` -> Expand/Collapse + `FREE Tier` / `PRO Preview` | Hidden in Play Release; toggles `AppTier` in Debug / FOSS | Verified |
| `AuthScreen` -> Back, `Continue Offline`, `Continue with Google`, `Sign In` / `Create Account` mode, Password visibility toggle, `Forgot Password?` dialog, Submit | Performs optional Credential Manager / Firebase Auth (or Preview fallback in CI) | Verified |
| `SubscriptionScreen` -> Back, `Monthly`/`Yearly`/`Lifetime` plan cards, `Activate Pro` / `Switch Back to Free Plan`, `Restore`, `Manage` (Play), `Terms` / `Privacy` | Selects plan cycle, toggles local Pro preview, refreshes entitlement, opens Play subscriptions or legal dialogs | **Fixed** (added end padding on weighted plan row) |
