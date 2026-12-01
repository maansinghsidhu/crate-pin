package io.appfactory.cratepin.domain

import io.appfactory.cratepin.domain.backup.EncryptedVaultCodec
import io.appfactory.cratepin.domain.backup.VaultBackupPayload
import io.appfactory.cratepin.domain.export.InsuranceReportCalculator
import io.appfactory.cratepin.domain.export.LabelSheetPaginator
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.domain.qr.ParsedQrCode
import io.appfactory.cratepin.domain.qr.QrPayloadCodec
import io.appfactory.cratepin.domain.vision.ApplianceNameplateParser
import io.appfactory.cratepin.domain.vision.BinVisionTagger
import io.appfactory.cratepin.domain.vision.VisualSceneHints
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEnginesUnitTest {
    @Test
    fun qrPayloadCodec_roundTripsBinAndBreakerAndRejectsMalformed() {
        val binPayload = QrPayloadCodec.encodeBinPayload("bin-garage-01")
        assertEquals("cratepin://bin/bin-garage-01", binPayload)
        val parsedBin = QrPayloadCodec.parse(binPayload)
        assertEquals(ParsedQrCode.CratePinBin("bin-garage-01", binPayload), parsedBin)

        val breakerPayload = QrPayloadCodec.encodeBreakerPayload("br-slot-14")
        assertEquals("cratepin://breaker/br-slot-14", breakerPayload)
        val parsedBreaker = QrPayloadCodec.parse(breakerPayload)
        assertEquals(ParsedQrCode.CratePinBreaker("br-slot-14", breakerPayload), parsedBreaker)

        val upperBin = QrPayloadCodec.parse("  CRATEPIN://BIN/b-99  ")
        assertEquals(ParsedQrCode.CratePinBin("b-99", "CRATEPIN://BIN/b-99"), upperBin)

        assertNull(QrPayloadCodec.parse(""))
        assertNull(QrPayloadCodec.parse("   "))
        assertNull(QrPayloadCodec.parse("cratepin://bin/"))
        assertNull(QrPayloadCodec.parse("cratepin://bin/   "))
        assertNull(QrPayloadCodec.parse("cratepin://breaker/"))

        val external = QrPayloadCodec.parse("https://example.com/upc/0123456789")
        assertEquals(ParsedQrCode.ExternalSticker("https://example.com/upc/0123456789"), external)

        assertEquals("BIN-GAR-01", QrPayloadCodec.suggestCodeTag("Garage North", 1))
        assertEquals("BIN-ATT-12", QrPayloadCodec.suggestCodeTag("Attic", 12))
        assertEquals("BIN-BIN-05", QrPayloadCodec.suggestCodeTag("123 !@#", 5))
        assertEquals("BIN-BAS-9999", QrPayloadCodec.suggestCodeTag("Basement", 15000))
    }

    @Test
    fun applianceNameplateParser_extractsCarrierHvacNameplate() {
        val noisyCarrierOcr =
            """
            CARRIER CORPORATION
            MOD NO: 59SP6A080E17--16
            S/N: 1822A45901
            ELECTRICAL: 115VAC 60HZ 12.5A 1400W
            LISTED FURNACE
            """.trimIndent()

        val result = ApplianceNameplateParser.parse(noisyCarrierOcr)

        assertEquals("Carrier", result.brand)
        assertEquals("59SP6A080E17--16", result.modelNumber)
        assertEquals("1822A45901", result.serialNumber)
        assertEquals("115V · 12.5A · 1400W", result.electricalRating)
        assertEquals("HVAC & Utility", result.suggestedCategory)
        assertEquals("Carrier 59SP6A080E17--16", result.suggestedItemName)
        assertTrue(result.confidence >= 0.99f)
        assertTrue(result.suggestedTags.containsAll(listOf("Carrier", "HVAC & Utility", "nameplate-ocr")))
    }

    @Test
    fun applianceNameplateParser_extractsWhirlpoolAndDewaltAndHandlesBlank() {
        val whirlpoolOcr =
            """
            WHIRLPOOL CORP.
            MODEL: WTW5000DW3
            SERIAL NO. C84210984
            120V 60HZ 10A
            """.trimIndent()
        val whirlpool = ApplianceNameplateParser.parse(whirlpoolOcr)
        assertEquals("Whirlpool", whirlpool.brand)
        assertEquals("WTW5000DW3", whirlpool.modelNumber)
        assertEquals("C84210984", whirlpool.serialNumber)
        assertEquals("120V · 10A", whirlpool.electricalRating)
        assertEquals("Appliances", whirlpool.suggestedCategory)
        assertEquals("Whirlpool WTW5000DW3", whirlpool.suggestedItemName)

        val dewaltOcr =
            """
            DEWALT INDUSTRIAL TOOL
            CAT. NO. DCD996B
            SER: 2023480192A
            20V 4.5AMP
            """.trimIndent()
        val dewalt = ApplianceNameplateParser.parse(dewaltOcr)
        assertEquals("Dewalt", dewalt.brand)
        assertEquals("DCD996B", dewalt.modelNumber)
        assertEquals("2023480192A", dewalt.serialNumber)
        assertEquals("20V · 4.5A", dewalt.electricalRating)
        assertEquals("Power Tools", dewalt.suggestedCategory)

        val blank = ApplianceNameplateParser.parse("   ")
        assertEquals("", blank.brand)
        assertEquals("", blank.modelNumber)
        assertEquals(0f, blank.confidence, 0.001f)
    }

    @Test
    fun binVisionTagger_detectsToolKitchenHolidayAndPanelContexts() {
        val toolAnalysis =
            BinVisionTagger.analyze(
                ocrText = "DEWALT DRILL WRENCH SOCKET SET",
                hints =
                VisualSceneHints(
                    dominantColors = listOf("YELLOW", "BLACK"),
                    clusterCount = 4,
                    meanBrightness = 0.6f,
                    highContrastDetailRatio = 0.62f,
                ),
            )
        assertEquals("Tools", toolAnalysis.primaryCategory)
        assertTrue(toolAnalysis.suggestions.any { it.label == "Power & Hand Tool Kit" })
        assertTrue(
            toolAnalysis.tags.containsAll(listOf("Tools", "yellow-case", "multi-item-tote", "labeled-contents")),
        )

        val kitchenAnalysis = BinVisionTagger.analyze("KITCHENAID MIXER ESPRESSO CAST IRON PAN")
        assertEquals("Kitchen", kitchenAnalysis.primaryCategory)
        assertTrue(kitchenAnalysis.suggestions.any { it.label == "Kitchen & Serveware" })

        val holidayAnalysis = BinVisionTagger.analyze("CHRISTMAS ORNAMENT WREATH HOLIDAY LIGHTS")
        assertEquals("Seasonal", holidayAnalysis.primaryCategory)
        assertTrue(holidayAnalysis.suggestions.any { it.label == "Seasonal Decor Tote" })

        val panelAnalysis = BinVisionTagger.analyze("SQUARE D BREAKER GFCI MULTIMETER 240V")
        assertEquals("Electrical", panelAnalysis.primaryCategory)
        assertTrue(panelAnalysis.suggestions.any { it.label == "Electrical Supplies" })

        val fallback =
            BinVisionTagger.analyze(
                ocrText = "",
                hints =
                VisualSceneHints(
                    dominantColors = listOf("RED"),
                    clusterCount = 2,
                    highContrastDetailRatio = 0.5f,
                ),
            )
        assertEquals("Emergency", fallback.primaryCategory)
        assertTrue(fallback.suggestions.any { it.label == "Assorted Hardware & Parts" })
    }

    @Test
    fun encryptedVaultCodec_roundTripsAes256GcmZipAndRejectsWrongPassphrase() {
        val payload = sampleBackupPayload()
        val zipBytes = EncryptedVaultCodec.encodeZip(payload, "Correct-Horse-99!")

        val ok = EncryptedVaultCodec.decode(zipBytes, "Correct-Horse-99!")
        assertTrue(ok.isSuccess)
        val decoded = ok.getOrThrow()
        assertEquals(true, decoded.manifest?.encrypted)
        assertEquals("AES-256-GCM", decoded.manifest?.cipher)
        assertEquals("PBKDF2WithHmacSHA256", decoded.manifest?.kdf)
        assertEquals(1, decoded.manifest?.roomCount)
        assertEquals(1, decoded.manifest?.binCount)
        assertEquals(1, decoded.manifest?.itemCount)
        assertEquals(payload, decoded.payload)

        val wrongPass = EncryptedVaultCodec.decode(zipBytes, "Wrong-Passphrase")
        assertTrue(wrongPass.isFailure)

        val missingPass = EncryptedVaultCodec.decode(zipBytes, null)
        assertTrue(missingPass.isFailure)

        val blankPass = EncryptedVaultCodec.decode(zipBytes, "   ")
        assertTrue(blankPass.isFailure)
    }

    @Test
    fun encryptedVaultCodec_decodesUnencryptedZipAndRawJsonAndRejectsForeignTenant() {
        val payload = sampleBackupPayload()
        val plainZip = EncryptedVaultCodec.encodeZip(payload, passphrase = null)
        val blankPassZip = EncryptedVaultCodec.encodeZip(payload, passphrase = "   ")

        val plainResult = EncryptedVaultCodec.decode(plainZip, passphrase = null)
        assertTrue(plainResult.isSuccess)
        val decodedPlain = plainResult.getOrThrow()
        assertFalse(decodedPlain.manifest?.encrypted ?: true)
        assertEquals("NONE", decodedPlain.manifest?.cipher)
        assertEquals("NONE", decodedPlain.manifest?.kdf)
        assertEquals(payload, decodedPlain.payload)

        val blankPassResult = EncryptedVaultCodec.decode(blankPassZip, passphrase = "")
        assertTrue(blankPassResult.isSuccess)
        assertEquals(payload, blankPassResult.getOrThrow().payload)

        val rawJsonBytes = EncryptedVaultCodec.json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val rawResult = EncryptedVaultCodec.decode(rawJsonBytes, passphrase = null)
        assertTrue(rawResult.isSuccess)
        assertNull(rawResult.getOrThrow().manifest)
        assertEquals(payload, rawResult.getOrThrow().payload)

        val foreignJson =
            EncryptedVaultCodec.json
                .encodeToString(payload.copy(tenantId = "axlelog"))
                .toByteArray(Charsets.UTF_8)
        val foreignJsonResult = EncryptedVaultCodec.decode(foreignJson, null)
        assertTrue(foreignJsonResult.isFailure)
        assertTrue(foreignJsonResult.exceptionOrNull()?.message.orEmpty().contains("axlelog"))

        val foreignZip = EncryptedVaultCodec.encodeZip(payload.copy(tenantId = "meter-lens"), "secret-123")
        val foreignZipResult = EncryptedVaultCodec.decode(foreignZip, "secret-123")
        assertTrue(foreignZipResult.isFailure)
        assertTrue(foreignZipResult.exceptionOrNull()?.message.orEmpty().contains("meter-lens"))

        assertTrue(EncryptedVaultCodec.decode(ByteArray(0), null).isFailure)
    }

    @Test
    fun labelSheetPaginator_computesAveryAndThermalSlotsOffsetWrappingAndPages() {
        assertEquals(30, LabelSheetTemplate.AVERY_5160.labelsPerPage)
        assertEquals(10, LabelSheetTemplate.AVERY_5163.labelsPerPage)
        assertEquals(6, LabelSheetTemplate.AVERY_5164.labelsPerPage)
        assertEquals(1, LabelSheetTemplate.THERMAL_4X6.labelsPerPage)

        assertEquals(0, LabelSheetPaginator.pageCount(LabelSheetTemplate.AVERY_5160, 0))
        assertEquals(1, LabelSheetPaginator.pageCount(LabelSheetTemplate.AVERY_5160, 30, startSlotOffset = 0))
        assertEquals(2, LabelSheetPaginator.pageCount(LabelSheetTemplate.AVERY_5160, 31, startSlotOffset = 0))
        assertEquals(2, LabelSheetPaginator.pageCount(LabelSheetTemplate.AVERY_5163, 4, startSlotOffset = 8))
        assertEquals(5, LabelSheetPaginator.pageCount(LabelSheetTemplate.THERMAL_4X6, 5, startSlotOffset = 0))

        val avery5164 = LabelSheetTemplate.AVERY_5164
        val placements = LabelSheetPaginator.computePlacements(avery5164, labelCount = 4, startSlotOffset = 4)
        assertEquals(4, placements.size)

        assertEquals(0, placements[0].pageIndex)
        assertEquals(2, placements[0].row)
        assertEquals(0, placements[0].column)

        assertEquals(0, placements[1].pageIndex)
        assertEquals(2, placements[1].row)
        assertEquals(1, placements[1].column)

        assertEquals(1, placements[2].pageIndex)
        assertEquals(0, placements[2].row)
        assertEquals(0, placements[2].column)
        assertEquals(avery5164.marginLeftPt, placements[2].leftPt, 0.01f)
        assertEquals(avery5164.marginTopPt, placements[2].topPt, 0.01f)

        assertEquals(1, placements[3].pageIndex)
        assertEquals(0, placements[3].row)
        assertEquals(1, placements[3].column)
        assertEquals(
            avery5164.marginLeftPt + avery5164.labelWidthPt + avery5164.horizontalGapPt,
            placements[3].leftPt,
            0.01f,
        )
    }

    @Test
    fun insuranceReportCalculator_sumsRoomBinItemValuesAndCategoryBreakdown() {
        val rooms =
            listOf(
                RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L),
                RoomZone("r2", "Kitchen", ZoneType.KITCHEN, createdAtMs = 1L, updatedAtMs = 1L),
            )
        val bins =
            listOf(
                StorageBin("b1", "r1", "Tool Tote", "BIN-GAR-01", createdAtMs = 1L, updatedAtMs = 1L),
                StorageBin("b2", "r1", "Bench Drawer", "BIN-GAR-02", createdAtMs = 1L, updatedAtMs = 1L),
                StorageBin("b3", "r2", "Pantry Crate", "BIN-KIT-01", createdAtMs = 1L, updatedAtMs = 1L),
            )
        val items =
            listOf(
                InventoryItem("i1", "b1", "Impact Driver", "Tools", 2, 15_000L, createdAtMs = 1L, updatedAtMs = 1L),
                InventoryItem("i2", "b2", "Torque Wrench", "Tools", 1, 20_000L, createdAtMs = 1L, updatedAtMs = 1L),
                InventoryItem("i3", "b3", "Stand Mixer", "Appliances", 3, 10_000L, createdAtMs = 1L, updatedAtMs = 1L),
                InventoryItem("i4", "b3", "Spare Rack", "", 1, 20_000L, createdAtMs = 1L, updatedAtMs = 1L),
            )

        val summary = InsuranceReportCalculator.summarize(rooms, bins, items)
        assertEquals(2, summary.totalRooms)
        assertEquals(3, summary.totalBins)
        assertEquals(4, summary.totalItems)
        assertEquals(7, summary.totalUnits)
        assertEquals(100_000L, summary.totalReplacementValueCents)

        val garageRow = summary.roomBreakdown.first { it.roomId == "r1" }
        assertEquals(2, garageRow.binCount)
        assertEquals(2, garageRow.itemCount)
        assertEquals(50_000L, garageRow.totalValueCents)

        assertEquals(3, summary.categoryBreakdown.size)
        assertEquals("Tools", summary.categoryBreakdown[0].category)
        assertEquals(50_000L, summary.categoryBreakdown[0].totalValueCents)
        assertEquals(0.5f, summary.categoryBreakdown[0].shareFraction, 0.001f)
        assertEquals("Appliances", summary.categoryBreakdown[1].category)
        assertEquals(0.3f, summary.categoryBreakdown[1].shareFraction, 0.001f)
        assertEquals("General", summary.categoryBreakdown[2].category)
        assertEquals(0.2f, summary.categoryBreakdown[2].shareFraction, 0.001f)

        val zeroSummary = InsuranceReportCalculator.summarize(
            rooms = rooms,
            bins = bins,
            items = listOf(InventoryItem("z1", "b1", "Manual", createdAtMs = 1L, updatedAtMs = 1L)),
        )
        assertEquals(0f, zeroSummary.categoryBreakdown.single().shareFraction, 0.001f)
    }

    private fun sampleBackupPayload(): VaultBackupPayload = VaultBackupPayload(
        schemaVersion = 1,
        tenantId = "crate-pin",
        exportedAtMs = 1_760_000_000_000L,
        rooms = listOf(RoomZone("r1", "Garage", ZoneType.GARAGE, "1F", createdAtMs = 1L, updatedAtMs = 2L)),
        bins = listOf(StorageBin("b1", "r1", "Camping Tote", "BIN-GAR-01", createdAtMs = 1L, updatedAtMs = 2L)),
        items = listOf(
            InventoryItem(
                id = "i1",
                binId = "b1",
                name = "LED Lantern",
                category = "Outdoor",
                quantity = 2,
                replacementValueCents = 4500L,
                createdAtMs = 1L,
                updatedAtMs = 2L,
            ),
        ),
        panels = listOf(BreakerPanel("p1", "Main Panel", "Garage", 200, createdAtMs = 1L, updatedAtMs = 2L)),
        breakers = listOf(
            CircuitBreaker(
                id = "br1",
                panelId = "p1",
                panelName = "Main Panel",
                slotNumber = 4,
                label = "Garage GFCI",
                breakerType = BreakerType.GFCI,
                status = BreakerStatus.ON,
                roomId = "r1",
                createdAtMs = 1L,
                updatedAtMs = 2L,
            ),
        ),
        embeddedPhotosBase64 = mapOf("photo_1" to "AQIDBA=="),
    )
}
