# Design Identity — CratePin

> **Pre-UI Design Contract**: Every visual, typographic, tactile, and platform decision in CratePin is anchored to this blueprint before any Composable screen is implemented.

## 1. Visual Archetype & Brand Mood
- **Archetype**: **Blueprint & Tactile Label-Maker Grid** (*Tactile Instrument × Architectural Drafting Studio*)
- **Brand Mood**: Precision home-engineering workbench meets rugged industrial label maker. Users feel like they are drafting a clean, permanent blueprint of their home's physical storage and electrical nervous system—never filling out a generic spreadsheet or cloud-subscription CRM.
- **Anti-Slop Differentiation**:
  - Rejects generic rounded Material cards on flat grey/white backgrounds.
  - Uses subtle architectural cyanotype drafting grid backdrops (`DraftingGridBackground`), hairline coordinate rulers, chamfered/notched **Label-Tape Amber** (`#EAB308`) physical tape badges for bin IDs, numbered drafting pins with spring overshoot physics, and authentic dual-column load-center circuit breaker rocker graphics.

## 2. Color System (`ui/theme/Color.kt`)
Material You dynamic color is supported via an **optional toggle in Studio -> Appearance** (defaulting to `false` so CratePin's signature drafting aesthetic is immediately recognizable).

### Light Mode — Architectural Drafting Vellum
| Token | Hex | Role |
|---|---|---|
| `background` (Drafting Vellum) | `#F5F7FA` | Primary drafting sheet backdrop |
| `surface` (Crisp Drafting Sheet) | `#FFFFFF` | Elevated cards & blueprint frames |
| `surfaceContainer` (Grid Tray) | `#EBF0F6` | Inset panels, search well, schedule rows |
| `surfaceContainerHigh` | `#E2E9F2` | Segmented controls & active trays |
| `onBackground` / `onSurface` | `#0F172A` | High-contrast drafting ink (>= 13:1 on vellum) |
| `onSurfaceVariant` | `#475569` | Secondary technical labels (>= 6.5:1) |
| `primary` (Blueprint Cyan) | `#0284C7` | Primary actions, active pins, blueprint headers |
| `primaryContainer` / `onPrimaryContainer` | `#E0F2FE` / `#075985` | Selected chips, pin callout pills |
| `secondary` (Amber Ink) | `#B45309` | High-contrast secondary text/icons |
| `LabelTapeAmber` / `OnLabelTapeAmber` | `#EAB308` / `#1A1400` | Physical embossed bin code tape badges & caution pins |
| `tertiary` (Breaker-Tripped Crimson) | `#E11D48` | Tripped/critical breakers, 240V high-load warnings, fragile badges |
| `CircuitEnergizedEmerald` | `#059669` | Energized/verified circuits & backup verified status |
| `gridHairline` | `#DCE4F0` | Subtle 24dp architectural grid lines |

### Dark Mode — Blueprint Navy
| Token | Hex | Role |
|---|---|---|
| `background` (Blueprint Navy) | `#0D1526` | Deep cyanotype studio surface |
| `surface` (Deep Drafting Slate) | `#131E35` | Card & inspector surface |
| `surfaceContainer` (Illuminated Table) | `#172540` | Inset containers & circuit rows |
| `surfaceContainerHigh` | `#1E2F4F` | Interactive trays & sheets |
| `onBackground` / `onSurface` | `#F1F5F9` | Chalk white primary typography |
| `onSurfaceVariant` | `#94A3B8` | Cyanotype mist secondary text |
| `primary` (Luminous Blueprint Cyan) | `#38BDF8` | Primary actions, blueprint callouts, cyan pins |
| `primaryContainer` / `onPrimaryContainer` | `#0C4A6E` / `#E0F2FE` | Active pills & technical headers |
| `secondary` (Illuminated Label-Tape) | `#FACC15` | High-contrast secondary accents |
| `LabelTapeAmber` / `OnLabelTapeAmber` | `#EAB308` / `#1A1400` | Embossed bin ID tape markers |
| `tertiary` (Breaker-Tripped Coral) | `#FB7185` | Tripped/critical alerts & fragile pins |
| `CircuitEnergizedEmerald` | `#34D399` | Live verified circuits & clean sync state |
| `gridHairline` | `#1B2D4D` | Subtle dark-mode blueprint grid lines |

## 3. Typography Pairing (`ui/theme/Type.kt`)
All fonts are bundled offline in `app/src/main/res/font/` (zero Google Font downloads, 100% F-Droid compliant):
- **Display & Section Headings**: `Space Grotesk` (`Regular`, `Medium`, `Bold`) — geometric technical character with architectural proportions.
- **Body, Descriptions & Controls**: `Plus Jakarta Sans` (`Regular`, `Medium`, `SemiBold`, `Bold`) — crisp legibility down to `12sp` and clean scaling up to `1.5x`.
- **Bin IDs, Breaker Slots, Amperage, Serial/Model Numbers, Coordinates & Currency**: `JetBrains Mono` (`Regular`, `Medium`) with `fontFeatureSettings = "tnum"` so columns of amperages (`15A` / `20A` / `50A`), bin codes (`BIN-BSM-04`), and insured dollar values align vertically like an engineering spec sheet.

## 4. Shape Language (`ui/theme/Shape.kt`)
- `extraSmall = 4.dp`: Embossed label-tape strips and technical slot indicators
- `small = 8.dp`: Circuit breaker switches, filter chips, OCR confidence badges
- `medium = 14.dp`: Room cards, bin cards, photo-pinning viewport frames
- `large = 20.dp`: Pin inspector sheets, QR preview cards, modal bottom sheets

## 5. Signature Micro-Interactions & Tactile Haptics
1. **Interactive Photo-Pinning Blueprint Canvas**:
   - Pinch-to-zoom (`1x–4x`) and pan viewport with live normalized crosshair coordinates (`X:0.42 Y:0.68`) and drafting border ticks.
   - Tapping in Pin Mode triggers a **spring-physics pin drop** (`Spring.DampingRatioMediumBouncy`) with an expanding Blueprint Cyan / Amber / Crimson radar ring and `HapticFeedbackType.LongPress`.
   - Dragging any existing pin smoothly translates its normalized `[0f..1f]` position on the photo with subtle `HapticFeedbackType.TextHandleMove` ticks.
   - Tapping any pin immediately slides up the **Instant Pin Inspector** card with item/circuit details and quick-action toggles.
2. **Tactile Circuit Breaker Rocker & Embossed Label-Tape Badge**:
   - Load-center breaker tiles render physical rocker switches (`ON` Emerald / `OFF` Slate / `TRIPPED` pulsing Crimson) with animated switch-throw transitions and tactile click haptics.
   - Bin IDs render on notched `LabelTapeAmber` strips styled like physical punched label-maker tape.

## 6. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`QuickBoxBreakerWidget`)**: Resizable `SMALL`/`MEDIUM`/`LARGE` Blueprint-themed widget displaying total bins & breakers, pinned critical/tripped circuits, recent bins, and 1-tap `Scan QR` & `Lookup` launch targets.
2. **Static App Shortcuts (`res/xml/shortcuts.xml`)**:
   - `Scan Bin QR` (jumps straight to Camera QR scanner)
   - `Breaker Map` (jumps straight to Circuit Breaker Panels)
   - `New Storage Bin` (launches Vault with quick Create Bin sheet open)
3. **Android Share Sheet Receiver (`ACTION_SEND` `image/*`)**: Share any photo of an open storage tote, breaker box, or appliance nameplate directly into CratePin to pin or OCR-extract immediately.

## 7. Non-Negotiable UX & Accessibility Standards
- **Edge-to-Edge**: `enableEdgeToEdge()`, proper `WindowInsets` (`safeDrawing` / `navigationBarsPadding()` / `imePadding()`).
- **Instant Value**: Zero login wall, zero subscription nags, zero 100-item Sortly cap. Inviting empty state offers immediate `Create First Bin` + 1-tap `Load Demo Home Blueprint`.
- **Adaptive Layout**: Bottom `NavigationBar` on compact width (`< 600dp`), `NavigationRail` on medium/expanded tablet/landscape widths via `WindowSizeClass`.
- **Accessibility**: `>= 48.dp` touch targets on all pins, breaker switches, and icon buttons; descriptive `contentDescription` strings; `>= 4.5:1` contrast; resilient up to `1.5x` system font scaling; predictive back enabled.
