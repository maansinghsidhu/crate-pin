package io.appfactory.cratepin.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Mode — Architectural Drafting Vellum
val DraftingVellum = Color(0xFFF5F7FA)
val DraftingSheetWhite = Color(0xFFFFFFFF)
val BlueprintTrayLight = Color(0xFFEBF0F6)
val BlueprintTrayHighLight = Color(0xFFE2E9F2)
val BlueprintTrayHighestLight = Color(0xFFD4DFEC)
val DraftingInkSlate = Color(0xFF0F172A)
val TechnicalGraphite = Color(0xFF475569)
val GridHairlineLight = Color(0xFFDCE4F0)
val OutlineLight = Color(0xFF64748B)
val OutlineVariantLight = Color(0xFFCBD5E1)

// Dark Mode — Blueprint Navy
val BlueprintNavy = Color(0xFF0D1526)
val DeepDraftingSlate = Color(0xFF131E35)
val IlluminatedTable = Color(0xFF172540)
val IlluminatedTableHigh = Color(0xFF1E2F4F)
val IlluminatedTableHighest = Color(0xFF263B61)
val DraftingChalkWhite = Color(0xFFF1F5F9)
val CyanotypeMist = Color(0xFF94A3B8)
val GridHairlineDark = Color(0xFF1B2D4D)
val OutlineDark = Color(0xFF475569)
val OutlineVariantDark = Color(0xFF223659)

// Signature Accents
val BlueprintCyan = Color(0xFF0369A1)
val BlueprintCyanLight = Color(0xFF38BDF8)
val BlueprintCyanContainerLight = Color(0xFFE0F2FE)
val OnBlueprintCyanContainerLight = Color(0xFF075985)
val BlueprintCyanContainerDark = Color(0xFF0C4A6E)
val OnBlueprintCyanContainerDark = Color(0xFFE0F2FE)

val LabelTapeAmber = Color(0xFFEAB308)
val OnLabelTapeAmber = Color(0xFF1A1400)
val LabelAmberInkLight = Color(0xFFB45309)
val LabelAmberBrightDark = Color(0xFFFACC15)
val LabelAmberContainerLight = Color(0xFFFEF08A)
val OnLabelAmberContainerLight = Color(0xFF422006)
val LabelAmberContainerDark = Color(0xFF422006)
val OnLabelAmberContainerDark = Color(0xFFFEF08A)

val BreakerCrimsonLight = Color(0xFFBE123C)
val BreakerCrimsonDark = Color(0xFFFB7185)
val BreakerCrimsonContainerLight = Color(0xFFFFE4E6)
val OnBreakerCrimsonContainerLight = Color(0xFF881337)
val BreakerCrimsonContainerDark = Color(0xFF881337)
val OnBreakerCrimsonContainerDark = Color(0xFFFFE4E6)

val CircuitEmeraldLight = Color(0xFF047857)
val CircuitEmeraldDark = Color(0xFF34D399)

@Immutable
data class CratePinExtendedColors(
    val gridHairline: Color,
    val labelTapeAmber: Color,
    val onLabelTapeAmber: Color,
    val circuitEmerald: Color,
    val onCircuitEmerald: Color,
    val breakerCrimson: Color,
    val onBreakerCrimson: Color,
    val blueprintCyan: Color,
    val onBlueprintCyan: Color,
)

val LightExtendedColors =
    CratePinExtendedColors(
        gridHairline = GridHairlineLight,
        labelTapeAmber = LabelTapeAmber,
        onLabelTapeAmber = OnLabelTapeAmber,
        circuitEmerald = CircuitEmeraldLight,
        onCircuitEmerald = Color.White,
        breakerCrimson = BreakerCrimsonLight,
        onBreakerCrimson = Color.White,
        blueprintCyan = BlueprintCyan,
        onBlueprintCyan = Color.White,
    )

val DarkExtendedColors =
    CratePinExtendedColors(
        gridHairline = GridHairlineDark,
        labelTapeAmber = LabelTapeAmber,
        onLabelTapeAmber = OnLabelTapeAmber,
        circuitEmerald = CircuitEmeraldDark,
        onCircuitEmerald = Color(0xFF052E16),
        breakerCrimson = BreakerCrimsonDark,
        onBreakerCrimson = Color(0xFF4C0519),
        blueprintCyan = BlueprintCyanLight,
        onBlueprintCyan = Color(0xFF082F49),
    )

val LocalCratePinColors = staticCompositionLocalOf { LightExtendedColors }

val CratePinLightColorScheme =
    lightColorScheme(
        primary = BlueprintCyan,
        onPrimary = Color.White,
        primaryContainer = BlueprintCyanContainerLight,
        onPrimaryContainer = OnBlueprintCyanContainerLight,
        secondary = LabelAmberInkLight,
        onSecondary = Color.White,
        secondaryContainer = LabelAmberContainerLight,
        onSecondaryContainer = OnLabelAmberContainerLight,
        tertiary = BreakerCrimsonLight,
        onTertiary = Color.White,
        tertiaryContainer = BreakerCrimsonContainerLight,
        onTertiaryContainer = OnBreakerCrimsonContainerLight,
        background = DraftingVellum,
        onBackground = DraftingInkSlate,
        surface = DraftingSheetWhite,
        onSurface = DraftingInkSlate,
        surfaceVariant = BlueprintTrayLight,
        onSurfaceVariant = TechnicalGraphite,
        surfaceContainerLowest = DraftingSheetWhite,
        surfaceContainerLow = Color(0xFFF0F4F9),
        surfaceContainer = BlueprintTrayLight,
        surfaceContainerHigh = BlueprintTrayHighLight,
        surfaceContainerHighest = BlueprintTrayHighestLight,
        outline = OutlineLight,
        outlineVariant = OutlineVariantLight,
        error = BreakerCrimsonLight,
        onError = Color.White,
    )

val CratePinDarkColorScheme =
    darkColorScheme(
        primary = BlueprintCyanLight,
        onPrimary = Color(0xFF082F49),
        primaryContainer = BlueprintCyanContainerDark,
        onPrimaryContainer = OnBlueprintCyanContainerDark,
        secondary = LabelAmberBrightDark,
        onSecondary = OnLabelTapeAmber,
        secondaryContainer = LabelAmberContainerDark,
        onSecondaryContainer = OnLabelAmberContainerDark,
        tertiary = BreakerCrimsonDark,
        onTertiary = Color(0xFF4C0519),
        tertiaryContainer = BreakerCrimsonContainerDark,
        onTertiaryContainer = OnBreakerCrimsonContainerDark,
        background = BlueprintNavy,
        onBackground = DraftingChalkWhite,
        surface = DeepDraftingSlate,
        onSurface = DraftingChalkWhite,
        surfaceVariant = IlluminatedTable,
        onSurfaceVariant = CyanotypeMist,
        surfaceContainerLowest = Color(0xFF09101E),
        surfaceContainerLow = Color(0xFF101A30),
        surfaceContainer = IlluminatedTable,
        surfaceContainerHigh = IlluminatedTableHigh,
        surfaceContainerHighest = IlluminatedTableHighest,
        outline = OutlineDark,
        outlineVariant = OutlineVariantDark,
        error = BreakerCrimsonDark,
        onError = Color(0xFF4C0519),
    )
