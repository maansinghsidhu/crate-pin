package io.appfactory.cratepin

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.repository.CratePinRepository
import io.appfactory.cratepin.domain.ShadowPdfDocumentStub
import io.appfactory.cratepin.domain.backup.EncryptedVaultCodec
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.ValueFormatter
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.InsurancePacketRequest
import io.appfactory.cratepin.platform.PdfExportEngine
import io.appfactory.cratepin.platform.QrBitmapGenerator
import io.appfactory.cratepin.ui.CratePinTab
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.ScanStudioMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QaHardeningRobolectricTest {
    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var database: CratePinDatabase
    private lateinit var repository: CratePinRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cratepin_qa_hardening").toFile()
        database = CratePinDatabase.buildInMemory(context)
        repository = CratePinRepository(database, File(tempDir, "photos"))
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun shareHelper_sanitizesPathTraversalAndSeparators() {
        val posixTraversal = CratePinShareHelper.sanitizeExportFileName("../../etc/passwd")
        assertEquals("passwd", posixTraversal)

        val winTraversal = CratePinShareHelper.sanitizeExportFileName("..\\..\\dir\\sticker.png")
        assertFalse(winTraversal.contains(".."))
        assertFalse(winTraversal.contains("/"))
        assertFalse(winTraversal.contains("\\"))
        assertTrue(winTraversal.endsWith("sticker.png"))

        assertEquals("hidden.png", CratePinShareHelper.sanitizeExportFileName("...hidden.png"))
        assertEquals("export.png", CratePinShareHelper.sanitizeExportFileName("", fallback = "export.png"))
        assertEquals("export.png", CratePinShareHelper.sanitizeExportFileName("...", fallback = "export.png"))
        assertEquals("safe_label.pdf", CratePinShareHelper.sanitizeExportFileName("safe label.pdf"))
    }

    @Test
    fun qrBitmapGenerator_handlesOversizedPayloadWithoutThrowing() {
        val oversized = "A".repeat(3500)
        val bitmap = QrBitmapGenerator.generateQrBitmap(oversized, sizePx = 128)
        assertNotNull(bitmap)
        assertEquals(128, bitmap!!.width)
        assertEquals(128, bitmap.height)
        bitmap.recycle()

        assertNull(QrBitmapGenerator.generateQrBitmap("cratepin://bin/test", sizePx = 0))
        assertNull(QrBitmapGenerator.generateQrBitmap("cratepin://bin/test", sizePx = -1))
    }

    @Test
    fun encryptedVaultCodec_rejectsMissingTenantKeyAndZeroSchema() {
        val missingTenant = EncryptedVaultCodec.decode("""{"exportedAtMs":0}""".toByteArray(), null)
        assertTrue(missingTenant.isFailure)

        val zeroSchemaJson = """{"schemaVersion":0,"tenantId":"crate-pin","exportedAtMs":0}"""
        val zeroSchema = EncryptedVaultCodec.decode(zeroSchemaJson.toByteArray(), null)
        assertTrue(zeroSchema.isFailure)
    }

    @Test
    fun valueFormatter_safeMultiplyAndSafeAdd_preventLongOverflow() {
        assertEquals(Long.MAX_VALUE, ValueFormatter.safeMultiply(Long.MAX_VALUE, 2L))
        assertEquals(0L, ValueFormatter.safeMultiply(Long.MAX_VALUE, 0L))
        assertEquals(Long.MAX_VALUE, ValueFormatter.safeAdd(Long.MAX_VALUE, 100L))
        assertEquals(Long.MAX_VALUE, ValueFormatter.safeAdd(Long.MAX_VALUE - 10L, 50L))
    }

    @Test
    fun deleteRoom_clearsBreakerRoomReferenceAndUpdatesFts() = runTest {
        val room = RoomZone("r-del", "Subterranean Workshop", ZoneType.BASEMENT, createdAtMs = 1L, updatedAtMs = 1L)
        val panel = BreakerPanel("p-del", "Main 200A Panel", "Hallway", 200, createdAtMs = 1L, updatedAtMs = 1L)
        val breaker =
            CircuitBreaker(
                id = "br-del",
                panelId = panel.id,
                panelName = panel.name,
                slotNumber = 3,
                label = "Sump Pump Circuit",
                amperage = 20,
                breakerType = BreakerType.GFCI,
                status = BreakerStatus.ON,
                roomId = room.id,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            )
        repository.upsertRoom(room)
        repository.upsertPanel(panel)
        repository.upsertBreaker(breaker)

        assertTrue(repository.searchUnified("Subterranean").any { it is UnifiedSearchResult.BreakerMatch })

        repository.deleteRoom(room.id)

        val persisted = repository.breakersFlow.first().singleOrNull { it.id == breaker.id }
        assertNotNull(persisted)
        assertNull(persisted!!.roomId)
        val postDeleteHits = repository.searchUnified("Subterranean")
        assertTrue(postDeleteHits.none { it is UnifiedSearchResult.BreakerMatch && it.breaker.id == breaker.id })
    }

    @Test
    fun fallbackLikeSearch_escapesSqlWildcards() = runTest {
        val room = RoomZone("r-like", "Utility", ZoneType.UTILITY, createdAtMs = 1L, updatedAtMs = 1L)
        val bin = StorageBin("b-like", room.id, "Cordage Bin", "BIN-UTL-01", createdAtMs = 1L, updatedAtMs = 1L)
        repository.upsertRoom(room)
        repository.upsertBin(bin)
        repository.upsertItem(
            InventoryItem(
                id = "itm-pct",
                binId = bin.id,
                name = "100% Cotton Rope",
                createdAtMs = 1L,
                updatedAtMs = 10L,
            ),
        )
        repository.upsertItem(
            InventoryItem(
                id = "itm-num",
                binId = bin.id,
                name = "1000 Cotton Rope",
                createdAtMs = 1L,
                updatedAtMs = 20L,
            ),
        )
        repository.upsertItem(
            InventoryItem(
                id = "itm-reg",
                binId = bin.id,
                name = "Regular Rope",
                createdAtMs = 1L,
                updatedAtMs = 30L,
            ),
        )

        val matches = database.itemDao().searchItemsFallback("%100\\%%")

        assertEquals(listOf("100% Cotton Rope"), matches.map { it.name })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun viewModel_savedStateHandle_restoresNavigationAndFiltersAcrossRecreation() {
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val handle = SavedStateHandle()
        val store = ViewModelStore()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val prefsDs =
                PreferenceDataStoreFactory.create(scope = dsScope) {
                    File(tempDir, "vm_prefs.preferences_pb")
                }
            val entDs =
                PreferenceDataStoreFactory.create(scope = dsScope) {
                    File(tempDir, "vm_ent.preferences_pb")
                }
            val container =
                AppContainer(
                    context = context,
                    prefsDataStore = prefsDs,
                    entitlementDataStore = entDs,
                    databaseOverride = database,
                    photosDirOverride = File(tempDir, "vm_photos").apply { mkdirs() },
                    entitlementScope = dsScope,
                )

            val firstVm = CratePinViewModel(context, container, handle)
            store.put("first_vm", firstVm)
            firstVm.selectTab(CratePinTab.BREAKERS)
            firstVm.updateSearchQuery("GFCI")
            firstVm.setScanMode(ScanStudioMode.NAMEPLATE_OCR)

            val restoredVm = CratePinViewModel(context, container, handle)
            store.put("restored_vm", restoredVm)
            val restoredState = runBlocking { withTimeout(5_000L) { restoredVm.uiState.drop(1).first() } }

            assertEquals(CratePinTab.BREAKERS, restoredState.activeTab)
            assertEquals("GFCI", restoredState.searchQuery)
            assertEquals(ScanStudioMode.NAMEPLATE_OCR, restoredState.scanMode)
        } finally {
            store.clear()
            Dispatchers.resetMain()
            dsScope.cancel()
        }
    }

    @Config(sdk = [35], shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun insurancePdf_paginatesLargeBinWithSixtyItemsWithoutCrashing() {
        val room = RoomZone("r-pdf", "Archive Loft", ZoneType.ATTIC, createdAtMs = 1L, updatedAtMs = 1L)
        val bin = StorageBin("b-pdf", room.id, "Bulk Hardware Tote", "BIN-ATT-99", createdAtMs = 1L, updatedAtMs = 1L)
        val items =
            (1..60).map { idx ->
                InventoryItem(
                    id = "itm-pdf-$idx",
                    binId = bin.id,
                    name = "Cataloged Component #$idx",
                    category = "Hardware",
                    quantity = 1,
                    replacementValueCents = 1500L,
                    createdAtMs = 1L,
                    updatedAtMs = idx.toLong(),
                )
            }

        val pdfFile =
            PdfExportEngine.generateInsurancePacketPdf(
                context = context,
                request =
                InsurancePacketRequest(
                    title = "Large Bin Pagination Manifest",
                    rooms = listOf(room),
                    bins = listOf(bin),
                    items = items,
                    panels = emptyList(),
                    breakers = emptyList(),
                    includePhotoIndex = false,
                    includeBreakerDirectory = false,
                ),
            )

        try {
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 0L)
            val header = pdfFile.inputStream().use { it.readNBytes(5).decodeToString() }
            assertEquals("%PDF-", header)
        } finally {
            pdfFile.delete()
        }
    }
}
