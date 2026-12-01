package io.appfactory.cratepin.domain.vision

import java.util.Locale

data class NameplateExtraction(
    val brand: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val electricalRating: String = "",
    val suggestedItemName: String = "",
    val suggestedCategory: String = "Appliances",
    val suggestedTags: List<String> = emptyList(),
    val confidence: Float = 0f,
    val rawText: String = "",
)

/**
 * Pure-Kotlin appliance/tool nameplate parser turning OCR lines into Brand, Model, Serial, and Volts/Amps.
 */
object ApplianceNameplateParser {
    private val knownBrands =
        listOf(
            "WHIRLPOOL",
            "SAMSUNG",
            "BOSCH",
            "FRIGIDAIRE",
            "MAYTAG",
            "KITCHENAID",
            "CARRIER",
            "TRANE",
            "LENNOX",
            "RHEEM",
            "DEWALT",
            "MILWAUKEE",
            "MAKITA",
            "RYOBI",
            "CRAFTSMAN",
            "DYSON",
            "SHARK",
            "MIELE",
            "BREVILLE",
            "CUISINART",
            "VITAMIX",
            "SONY",
            "APPLE",
            "DELL",
            "LENOVO",
            "UBIQUITI",
            "TP-LINK",
            "NETGEAR",
            "SQUARE D",
            "SIEMENS",
            "EATON",
            "LEVITON",
            "GENERAC",
            "HONDA",
            "KOHLER",
            "ECHO",
            "STIHL",
            "LG",
            "GE",
            "HP",
            "A.O. SMITH",
            "BRADFORD WHITE",
            "ECOWATER",
            "HONEYWELL",
            "ECOBEE",
        )

    private val modelPrefixRegex =
        Regex(
            """(?i)\b(?:MODEL(?:\s*NO\.?)?|MOD(?:\s*NO\.?)?|M/N|MDL|P/N|CAT(?:\s*NO\.?)?)\s*[:.#-]?\s*""" +
                """([A-Z0-9][A-Z0-9/_-]{2,24})""",
        )

    private val serialPrefixRegex =
        Regex(
            """(?i)\b(?:SERIAL(?:\s*NO\.?)?|SER(?:\s*NO\.?)?|S/N|SN)\s*[:.#-]?\s*([A-Z0-9][A-Z0-9-]{4,28})""",
        )

    private val fallbackCodeRegex =
        Regex("""\b(?=[A-Z0-9-]*[A-Z])(?=[A-Z0-9-]*\d)[A-Z0-9][A-Z0-9-]{4,20}\b""")

    private val voltageRegex = Regex("""(?i)\b(\d{2,3}(?:/\d{2,3})?)\s*V(?:AC|DC)?\b""")
    private val amperageRegex = Regex("""(?i)\b(\d{1,3}(?:\.\d)?)\s*A(?:MP|MPS)?\b""")
    private val wattageRegex = Regex("""(?i)\b(\d{2,5})\s*W(?:ATTS)?\b""")

    private val ignoredTokens =
        setOf(
            "MODEL",
            "SERIAL",
            "NUMBER",
            "VOLTS",
            "AMPS",
            "WATTS",
            "MADE",
            "CHINA",
            "MEXICO",
            "LISTED",
            "CAUTION",
            "WARNING",
            "60HZ",
            "50HZ",
            "120V",
            "240V",
            "115V",
            "230V",
        )

    fun parse(rawText: String): NameplateExtraction {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return NameplateExtraction()

        val upper = cleaned.uppercase(Locale.ROOT)
        val brand = detectBrand(upper)
        val model = extractModel(cleaned)
        val serial = extractSerial(cleaned, excludeModel = model)
        val rating = extractElectricalRating(cleaned)
        val category = inferCategory(upper, brand)
        val tags = buildTags(brand, category, rating)
        val suggestedName = buildSuggestedName(brand, model, category)
        val confidence = computeConfidence(brand, model, serial, rating)

        return NameplateExtraction(
            brand = brand,
            modelNumber = model,
            serialNumber = serial,
            electricalRating = rating,
            suggestedItemName = suggestedName,
            suggestedCategory = category,
            suggestedTags = tags,
            confidence = confidence,
            rawText = cleaned,
        )
    }

    private fun detectBrand(upperText: String): String {
        val matched =
            knownBrands.firstOrNull { candidate ->
                val escaped = Regex.escape(candidate)
                Regex("""(?<![A-Z0-9])$escaped(?![A-Z0-9])""").containsMatchIn(upperText)
            } ?: return ""
        return matched
            .split(" ")
            .joinToString(" ") { part ->
                if (part.length <= 2) {
                    part
                } else {
                    part.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
                }
            }
    }

    private fun extractModel(text: String): String {
        val direct = modelPrefixRegex.find(text)?.groupValues?.getOrNull(1)?.trim()?.uppercase(Locale.ROOT)
        if (!direct.isNullOrBlank() && direct !in ignoredTokens) return direct

        val candidates =
            fallbackCodeRegex
                .findAll(text.uppercase(Locale.ROOT))
                .map { it.value }
                .filter { it !in ignoredTokens && !it.endsWith("HZ") && !it.endsWith("V") && !it.endsWith("W") }
                .toList()
        return candidates.firstOrNull().orEmpty()
    }

    private fun extractSerial(text: String, excludeModel: String): String {
        val direct = serialPrefixRegex.find(text)?.groupValues?.getOrNull(1)?.trim()?.uppercase(Locale.ROOT)
        if (!direct.isNullOrBlank() && direct != excludeModel && direct !in ignoredTokens) return direct

        val candidates =
            fallbackCodeRegex
                .findAll(text.uppercase(Locale.ROOT))
                .map { it.value }
                .filter {
                    it != excludeModel &&
                        it.length >= 6 &&
                        it !in ignoredTokens &&
                        !it.endsWith("HZ") &&
                        !it.endsWith("V") &&
                        !it.endsWith("W")
                }
                .toList()
        return candidates.firstOrNull().orEmpty()
    }

    private fun extractElectricalRating(text: String): String {
        val parts = mutableListOf<String>()
        voltageRegex.find(text)?.groupValues?.getOrNull(1)?.let { parts += "${it}V" }
        amperageRegex.find(text)?.groupValues?.getOrNull(1)?.let { parts += "${it}A" }
        wattageRegex.find(text)?.groupValues?.getOrNull(1)?.let { parts += "${it}W" }
        return parts.joinToString(" · ")
    }

    private fun inferCategory(upper: String, brand: String): String = when {
        listOf("DRILL", "SAW", "DRIVER", "CHARGER", "BATTERY", "DEWALT", "MILWAUKEE", "MAKITA", "RYOBI")
            .any { upper.contains(it) || brand.uppercase(Locale.ROOT) == it } -> "Power Tools"
        listOf("WASHER", "DRYER", "FRIDGE", "REFRIGERATOR", "OVEN", "DISHWASHER", "WHIRLPOOL", "MAYTAG", "KITCHENAID")
            .any { upper.contains(it) || brand.uppercase(Locale.ROOT) == it } -> "Appliances"
        listOf("FURNACE", "WATER HEATER", "HVAC", "BTU", "CARRIER", "TRANE", "RHEEM", "LENNOX")
            .any { upper.contains(it) || brand.uppercase(Locale.ROOT) == it } -> "HVAC & Utility"
        listOf("ROUTER", "MODEM", "SWITCH", "WIFI", "MAC", "SSID", "UBIQUITI", "NETGEAR", "TP-LINK")
            .any { upper.contains(it) || brand.uppercase(Locale.ROOT) == it } -> "Networking & Tech"
        else -> "Equipment"
    }

    private fun buildTags(brand: String, category: String, rating: String): List<String> = buildList {
        if (brand.isNotBlank()) add(brand)
        add(category)
        if (rating.isNotBlank()) add(rating)
        add("nameplate-ocr")
    }.distinct()

    private fun buildSuggestedName(brand: String, model: String, category: String): String = when {
        brand.isNotBlank() && model.isNotBlank() -> "$brand $model"
        brand.isNotBlank() -> "$brand $category"
        model.isNotBlank() -> "Unit $model"
        else -> "Inspected $category"
    }

    private fun computeConfidence(brand: String, model: String, serial: String, rating: String): Float {
        var score = 0f
        if (brand.isNotBlank()) score += 0.30f
        if (model.isNotBlank()) score += 0.35f
        if (serial.isNotBlank()) score += 0.25f
        if (rating.isNotBlank()) score += 0.10f
        return score.coerceIn(0f, 1f)
    }
}
