package io.appfactory.cratepin.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.repository.CratePinRepository
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.platform.InsurancePacketRequest
import io.appfactory.cratepin.platform.LabelSheetRequest
import io.appfactory.cratepin.platform.PdfExportEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.File
import java.io.OutputStream
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class PdfAndCapacityRobolectricTest {
    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var database: CratePinDatabase
    private lateinit var repository: CratePinRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cratepin_pdf_capacity").toFile()
        database = CratePinDatabase.buildInMemory(context)
        repository = CratePinRepository(database, File(tempDir, "photos"))
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun insertMoreThan120Items_persistsAll125ItemsWithZeroCap() = runTest {
        val room = RoomZone("r-cap", "Warehouse Attic", ZoneType.ATTIC, createdAtMs = 1L, updatedAtMs = 1L)
        repository.upsertRoom(room)

        val bins =
            (0 until 5).map { idx ->
                StorageBin(
                    id = "b-cap-$idx",
                    roomId = room.id,
                    label = "Storage Tote $idx",
                    codeTag = "BIN-ATT-0${idx + 1}",
                    createdAtMs = 1L,
                    updatedAtMs = 2L + idx,
                )
            }
        bins.forEach { repository.upsertBin(it) }

        val itemCount = 125
        for (i in 0 until itemCount) {
            val binId = bins[i % bins.size].id
            repository.upsertItem(
                InventoryItem(
                    id = "item-cap-$i",
                    binId = binId,
                    name = "Cataloged Item-$i",
                    category = "Archive",
                    quantity = 2,
                    replacementValueCents = 1000L,
                    createdAtMs = 1L,
                    updatedAtMs = 100L + i,
                ),
            )
        }

        val persisted = repository.itemsFlow.first()
        val stats = repository.summaryStatsFlow.first()
        val snapshot = repository.snapshotForWidget()

        assertEquals(itemCount, persisted.size)
        assertEquals(itemCount, stats.totalItems)
        assertEquals(itemCount * 2, stats.totalItemUnits)
        assertEquals(itemCount * 2_000L, stats.totalInsuredValueCents)
        assertEquals(itemCount, snapshot.stats.totalItems)
        assertTrue(repository.searchUnified("Item-124").isNotEmpty())
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun generateLabelSheetPdf_averyAndThermalProducePdfWithHeader() {
        val room = RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L)
        val bins =
            (1..4).map { idx ->
                StorageBin(
                    id = "b$idx",
                    roomId = room.id,
                    label = "Hardware Tote $idx",
                    codeTag = "BIN-GAR-0$idx",
                    shelfPosition = "Bay $idx",
                    createdAtMs = 1L,
                    updatedAtMs = 1L,
                )
            }
        val itemsByBin =
            bins.associate { bin ->
                bin.id to listOf(
                    InventoryItem(
                        id = "i-${bin.id}",
                        binId = bin.id,
                        name = "Socket Set",
                        quantity = 1,
                        createdAtMs = 1L,
                        updatedAtMs = 1L,
                    ),
                )
            }

        val averyFile =
            PdfExportEngine.generateLabelSheetPdf(
                context = context,
                request =
                LabelSheetRequest(
                    template = LabelSheetTemplate.AVERY_5163,
                    bins = bins,
                    roomsById = mapOf(room.id to room),
                    itemsByBin = itemsByBin,
                    startSlotOffset = 2,
                    includeItemSummary = true,
                ),
            )
        val thermalFile =
            PdfExportEngine.generateLabelSheetPdf(
                context = context,
                request =
                LabelSheetRequest(
                    template = LabelSheetTemplate.THERMAL_4X6,
                    bins = bins.take(2),
                    roomsById = mapOf(room.id to room),
                    itemsByBin = itemsByBin,
                    startSlotOffset = 0,
                    includeItemSummary = true,
                ),
            )

        try {
            listOf(averyFile, thermalFile).forEach { pdfFile ->
                assertTrue(pdfFile.exists())
                assertTrue(pdfFile.length() > 0L)
                val header = pdfFile.inputStream().use { it.readNBytes(5).decodeToString() }
                assertEquals("%PDF-", header)
            }
        } finally {
            averyFile.delete()
            thermalFile.delete()
        }
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun generateInsurancePacketPdf_producesManifestPdfWithHeader() {
        val room = RoomZone("r1", "Basement", ZoneType.BASEMENT, createdAtMs = 1L, updatedAtMs = 1L)
        val bin =
            StorageBin(
                id = "b1",
                roomId = room.id,
                label = "Holiday Glassware",
                codeTag = "BIN-BAS-01",
                isFragile = true,
                isSeasonal = true,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            )
        val item =
            InventoryItem(
                id = "i1",
                binId = bin.id,
                name = "Crystal Ornaments",
                category = "Seasonal",
                quantity = 4,
                replacementValueCents = 8500L,
                brand = "CrateCo",
                modelNumber = "CR-10",
                serialNumber = "SN-9901",
                createdAtMs = 1L,
                updatedAtMs = 1L,
            )
        val panel = BreakerPanel("p1", "Main Load Center", "Basement Wall", 200, createdAtMs = 1L, updatedAtMs = 1L)
        val breakers =
            listOf(
                CircuitBreaker(
                    id = "br1",
                    panelId = panel.id,
                    panelName = panel.name,
                    slotNumber = 2,
                    label = "Sump Pump",
                    amperage = 20,
                    breakerType = BreakerType.GFCI,
                    status = BreakerStatus.TRIPPED,
                    roomId = room.id,
                    isCritical = true,
                    createdAtMs = 1L,
                    updatedAtMs = 1L,
                ),
            )

        val manifestFile =
            PdfExportEngine.generateInsurancePacketPdf(
                context = context,
                request =
                InsurancePacketRequest(
                    title = "Home Inventory Manifest",
                    rooms = listOf(room),
                    bins = listOf(bin),
                    items = listOf(item),
                    panels = listOf(panel),
                    breakers = breakers,
                    includePhotoIndex = false,
                    includeBreakerDirectory = true,
                ),
            )

        try {
            assertTrue(manifestFile.exists())
            assertTrue(manifestFile.length() > 0L)
            val header = manifestFile.inputStream().use { it.readNBytes(5).decodeToString() }
            assertEquals("%PDF-", header)
        } finally {
            manifestFile.delete()
        }
    }
}

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private val bitmaps = mutableListOf<Bitmap>()

    @Suppress("ktlint:standard:function-naming", "FunctionNaming")
    @Implementation
    fun __constructor__() = Unit

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        bitmaps += bitmap
        val canvas = Canvas(bitmap)
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ClassParameter.from(Canvas::class.java, canvas),
            ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo),
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(page.info.pageWidth > 0 && page.info.pageHeight > 0)
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n%%CratePinTestPdf\n".toByteArray(Charsets.US_ASCII))
    }

    @Implementation
    fun close() {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        bitmaps.clear()
    }
}
