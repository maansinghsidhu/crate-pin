package io.appfactory.cratepin.domain.vision

import java.util.Locale

data class VisualSceneHints(
    val dominantColors: List<String> = emptyList(),
    val clusterCount: Int = 1,
    val meanBrightness: Float = 0.5f,
    val highContrastDetailRatio: Float = 0.3f,
)

data class VisionTagSuggestion(
    val label: String,
    val category: String,
    val confidence: Float,
    val suggestedValueCents: Long,
    val pinX: Float,
    val pinY: Float,
)

data class BinVisionAnalysis(
    val primaryCategory: String,
    val tags: List<String>,
    val suggestions: List<VisionTagSuggestion>,
    val summary: String,
)

/**
 * Pure-Kotlin on-device Bin Vision Tagger combining OCR token labels with image region/color heuristics.
 */
object BinVisionTagger {
    private data class KeywordRule(
        val keywords: List<String>,
        val label: String,
        val category: String,
        val estimatedValueCents: Long,
    )

    private val keywordRules =
        listOf(
            KeywordRule(
                listOf("DRILL", "SAW", "WRENCH", "SOCKET", "DEWALT", "MAKITA", "MILWAUKEE", "DRIVER", "BIT", "TOOL"),
                "Power & Hand Tool Kit",
                "Tools",
                12500L,
            ),
            KeywordRule(
                listOf("HDMI", "USB", "CABLE", "ETHERNET", "CHARGER", "ROUTER", "ADAPTER", "DISPLAYPORT", "POWER"),
                "Cables & Power Adapters",
                "Electronics",
                4500L,
            ),
            KeywordRule(
                listOf("TENT", "LANTERN", "STOVE", "SLEEPING", "CAMP", "COLEMAN", "TRAIL", "THERMOS", "HEADLAMP"),
                "Camping & Outdoor Gear",
                "Outdoor",
                14000L,
            ),
            KeywordRule(
                listOf("ORNAMENT", "LIGHTS", "WREATH", "HOLIDAY", "GARLAND", "CHRISTMAS", "HALLOWEEN", "DECOR"),
                "Seasonal Decor Tote",
                "Seasonal",
                6500L,
            ),
            KeywordRule(
                listOf("TAPE", "GLUE", "SCREW", "ANCHOR", "BOLT", "NAIL", "SANDPAPER", "CAULK", "PRIMER"),
                "Fasteners & Hardware",
                "Hardware",
                3500L,
            ),
            KeywordRule(
                listOf("BREAKER", "GFCI", "WIRE", "OUTLET", "SWITCH", "CONDUIT", "MULTIMETER", "VOLT"),
                "Electrical Supplies",
                "Electrical",
                7500L,
            ),
            KeywordRule(
                listOf("TAX", "DEED", "MANUAL", "WARRANTY", "PASSPORT", "FILE", "FOLDER", "BINDER"),
                "Household Records & Manuals",
                "Documents",
                0L,
            ),
            KeywordRule(
                listOf("BLENDER", "MIXER", "KETTLE", "PAN", "CAST IRON", "ESPRESSO", "GLASSWARE"),
                "Kitchen & Serveware",
                "Kitchen",
                9000L,
            ),
        )

    fun analyze(ocrText: String, hints: VisualSceneHints = VisualSceneHints()): BinVisionAnalysis {
        val upper = ocrText.uppercase(Locale.ROOT)
        val matchedRules =
            keywordRules.filter { rule ->
                rule.keywords.any { kw -> upper.contains(kw) }
            }

        val suggestions = mutableListOf<VisionTagSuggestion>()
        matchedRules.forEachIndexed { index, rule ->
            val slot = index % 4
            val x = (0.24f + (slot % 2) * 0.48f).coerceIn(0.15f, 0.85f)
            val y = (0.30f + (slot / 2) * 0.36f).coerceIn(0.15f, 0.85f)
            suggestions +=
                VisionTagSuggestion(
                    label = rule.label,
                    category = rule.category,
                    confidence = 0.86f,
                    suggestedValueCents = rule.estimatedValueCents,
                    pinX = x,
                    pinY = y,
                )
        }

        if (suggestions.isEmpty()) {
            suggestions += fallbackVisualSuggestions(hints)
        }

        val tags =
            buildList {
                addAll(suggestions.map { it.category })
                addAll(hints.dominantColors.map { "${it.lowercase(Locale.ROOT)}-case" })
                if (hints.clusterCount >= 3) add("multi-item-tote")
                if (hints.highContrastDetailRatio > 0.45f) add("labeled-contents")
            }.distinct()

        val primaryCategory = suggestions.firstOrNull()?.category ?: "General"
        val summary =
            "Detected ${suggestions.size} item cluster(s) · Primary: $primaryCategory" +
                if (hints.dominantColors.isNotEmpty()) " (${hints.dominantColors.joinToString("/")})" else ""

        return BinVisionAnalysis(
            primaryCategory = primaryCategory,
            tags = tags,
            suggestions = suggestions,
            summary = summary,
        )
    }

    private fun fallbackVisualSuggestions(hints: VisualSceneHints): List<VisionTagSuggestion> {
        val colors = hints.dominantColors.map { it.uppercase(Locale.ROOT) }
        val result = mutableListOf<VisionTagSuggestion>()
        when {
            colors.contains("YELLOW") || colors.contains("ORANGE") -> {
                result +=
                    VisionTagSuggestion(
                        label = "Workshop Tool / Safety Gear",
                        category = "Tools",
                        confidence = 0.68f,
                        suggestedValueCents = 8500L,
                        pinX = 0.36f,
                        pinY = 0.44f,
                    )
            }
            colors.contains("RED") -> {
                result +=
                    VisionTagSuggestion(
                        label = "Emergency / Seasonal Kit",
                        category = "Emergency",
                        confidence = 0.64f,
                        suggestedValueCents = 6000L,
                        pinX = 0.35f,
                        pinY = 0.48f,
                    )
            }
            colors.contains("GREEN") -> {
                result +=
                    VisionTagSuggestion(
                        label = "Outdoor / Garden Gear",
                        category = "Outdoor",
                        confidence = 0.62f,
                        suggestedValueCents = 5500L,
                        pinX = 0.52f,
                        pinY = 0.46f,
                    )
            }
        }
        if (result.isEmpty() || hints.clusterCount >= 2) {
            val itemLabel =
                if (hints.highContrastDetailRatio > 0.4f) {
                    "Assorted Hardware & Parts"
                } else {
                    "General Stored Item"
                }
            result +=
                VisionTagSuggestion(
                    label = itemLabel,
                    category = "General",
                    confidence = 0.58f,
                    suggestedValueCents = 3000L,
                    pinX = 0.64f,
                    pinY = 0.58f,
                )
        }
        return result
    }
}
