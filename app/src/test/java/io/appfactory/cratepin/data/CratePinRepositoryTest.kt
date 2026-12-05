package io.appfactory.cratepin.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.data.preferences.UserPreferencesRepository
import io.appfactory.cratepin.data.repository.CratePinRepository
import io.appfactory.cratepin.domain.backup.VaultBackupPayload
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.ZoneType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class CratePinRepositoryTest {
    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var database: CratePinDatabase
    private lateinit var repository: CratePinRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cratepin_test").toFile()
        database = CratePinDatabase.buildInMemory(context)
        repository = CratePinRepository(database, File(tempDir, "photos"))
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun crudAndCascadeDelete_cleansUpChildrenAndUpdatesSummaryStats() = runTest {
        val room = RoomZone("r1", "Garage", ZoneType.GARAGE, "1F", createdAtMs = 1L, updatedAtMs = 10L)
        val bin = StorageBin("b1", "r1", "Camping Tote", "BIN-GAR-01", createdAtMs = 1L, updatedAtMs = 20L)
        val item = InventoryItem(
            id = "i1",
            binId = "b1",
            name = "LED Lantern",
            quantity = 2,
            replacementValueCents = 4500L,
            createdAtMs = 1L,
            updatedAtMs = 30L,
        )
        val panel = BreakerPanel("p1", "Main Panel", "Garage", 200, createdAtMs = 1L, updatedAtMs = 40L)
        val breaker = CircuitBreaker(
            id = "br1",
            panelId = "p1",
            panelName = "Main Panel",
            slotNumber = 4,
            label = "Garage GFCI",
            breakerType = BreakerType.GFCI,
            status = BreakerStatus.TRIPPED,
            roomId = "r1",
            createdAtMs = 1L,
            updatedAtMs = 50L,
        )

        repository.upsertRoom(room)
        repository.upsertBin(bin)
        repository.upsertItem(item)
        repository.upsertPanel(panel)
        repository.upsertBreaker(breaker)

        val stats = repository.summaryStatsFlow.first()
        assertEquals(1, stats.totalRooms)
        assertEquals(1, stats.totalBins)
        assertEquals(1, stats.totalItems)
        assertEquals(2, stats.totalItemUnits)
        assertEquals(9000L, stats.totalInsuredValueCents)
        assertEquals(1, stats.trippedBreakerCount)
        assertEquals(50L, stats.lastActivityMs)

        repository.deleteRoom("r1")
        assertTrue(repository.roomsFlow.first().isEmpty())
        assertTrue(repository.binsFlow.first().isEmpty())
        assertTrue(repository.itemsFlow.first().isEmpty())

        repository.deletePanel("p1")
        assertTrue(repository.panelsFlow.first().isEmpty())
        assertTrue(repository.breakersFlow.first().isEmpty())
    }

    @Test
    fun searchUnified_findsBinsItemsAndBreakersWithSanitizedFtsQuery() = runTest {
        assertEquals("\"bin\"* \"gar\"* \"01\"*", CratePinDatabase.buildFtsMatchQuery("bin-gar:01*()"))
        assertEquals("", CratePinDatabase.buildFtsMatchQuery("---***"))

        repository.upsertRoom(RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertBin(
            StorageBin("b1", "r1", "Winter Gear Tote", "BIN-GAR-01", createdAtMs = 1L, updatedAtMs = 2L),
        )
        repository.upsertItem(
            InventoryItem(
                id = "i1",
                binId = "b1",
                name = "DeWalt Hammer Drill",
                brand = "DeWalt",
                modelNumber = "DCD996",
                createdAtMs = 1L,
                updatedAtMs = 3L,
            ),
        )
        repository.upsertBreaker(
            CircuitBreaker(
                id = "br1",
                panelId = "p1",
                panelName = "Main Panel",
                slotNumber = 7,
                label = "Kitchen Fridge",
                roomId = "r1",
                createdAtMs = 1L,
                updatedAtMs = 4L,
            ),
        )

        val binHits = repository.searchUnified("Winter")
        assertTrue(binHits.any { it is UnifiedSearchResult.BinMatch && it.bin.id == "b1" })

        val itemHits = repository.searchUnified("DCD996")
        assertTrue(itemHits.any { it is UnifiedSearchResult.ItemMatch && it.item.id == "i1" })

        val breakerHits = repository.searchUnified("Fridge")
        assertTrue(breakerHits.any { it is UnifiedSearchResult.BreakerMatch && it.breaker.id == "br1" })
    }

    @Test
    fun qrLookupAndPinMutations_workEndToEnd() = runTest {
        repository.upsertBin(StorageBin("b1", "r1", "Tools", "BIN-TLS-01", createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertItem(InventoryItem("i1", "b1", "Torque Wrench", createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertBreaker(
            CircuitBreaker("br1", "p1", "Main", 1, "Lights", createdAtMs = 1L, updatedAtMs = 1L),
        )

        assertNotNull(repository.findBinByQr("cratepin://bin/b1"))
        repository.bindExternalQrToBin("b1", "EXT-UPC-998877")
        val byExternal = repository.findBinByQr("EXT-UPC-998877")
        assertEquals("b1", byExternal?.id)
        assertNull(repository.findBinByQr("cratepin://breaker/br1"))

        repository.updateItemPin("i1", 0.25f, 0.75f)
        val pinnedItem = repository.itemsFlow.first().single()
        assertEquals(0.25f, pinnedItem.pinX)
        assertEquals(0.75f, pinnedItem.pinY)

        repository.updateBreakerPin("br1", 0.4f, 0.6f)
        repository.cycleBreakerStatus("br1")
        assertEquals(BreakerStatus.OFF, repository.breakersFlow.first().single().status)
        repository.setBreakerStatus("br1", BreakerStatus.TRIPPED)
        assertEquals(BreakerStatus.TRIPPED, repository.breakersFlow.first().single().status)
    }

    @Test
    fun backupExportAndRestore_remapsEmbeddedPhotosAndRebuildsFts() = runTest {
        val sourcePhoto = File(tempDir, "source_tote.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }
        repository.upsertRoom(RoomZone("r1", "Basement", ZoneType.BASEMENT, createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertBin(
            StorageBin(
                id = "b1",
                roomId = "r1",
                label = "Holiday Decor",
                codeTag = "BIN-BAS-01",
                photoPath = sourcePhoto.absolutePath,
                createdAtMs = 1L,
                updatedAtMs = 2L,
            ),
        )

        val payload = repository.exportBackupPayload()
        assertEquals(1, payload.embeddedPhotosBase64.size)

        repository.deleteRoom("r1")
        assertTrue(repository.binsFlow.first().isEmpty())

        repository.restoreBackupPayload(payload, replaceExisting = true)
        val restoredBin = repository.binsFlow.first().single()
        assertNotNull(restoredBin.photoPath)
        assertTrue(File(restoredBin.photoPath!!).exists())
        assertTrue(repository.searchUnified("Holiday").isNotEmpty())
        assertEquals(1, repository.snapshotForWidget().stats.totalBins)
    }

    @Test
    fun userPreferencesRepository_persistsAndEmitsUpdates() = runTest {
        val prefsFile = File(tempDir, "prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
        val prefsRepo = UserPreferencesRepository(dataStore)

        prefsRepo.setTheme(ThemePreference.DARK)
        prefsRepo.setDynamicColor(true)
        prefsRepo.recordSync(12345L, "Synced 5 records")
        prefsRepo.recordBackup(67890L)
        prefsRepo.setPinnedWidgetPanelId("panel-main")

        val stored = prefsRepo.preferences.first()
        assertEquals(ThemePreference.DARK, stored.theme)
        assertTrue(stored.dynamicColor)
        assertEquals(12345L, stored.lastSyncedAtMs)
        assertEquals("Synced 5 records", stored.lastSyncSummary)
        assertEquals(67890L, stored.lastBackupAtMs)
        assertEquals("panel-main", stored.pinnedWidgetPanelId)
    }

    @Test
    fun restoreBackupPayload_stripsUnremappedPhotoPaths() = runTest {
        val maliciousPayload =
            VaultBackupPayload(
                exportedAtMs = 100L,
                rooms = listOf(RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L)),
                bins = listOf(
                    StorageBin(
                        id = "b1",
                        roomId = "r1",
                        label = "Tote",
                        codeTag = "BIN-01",
                        photoPath = "/data/user/0/io.appfactory.cratepin/databases/cratepin.db",
                        createdAtMs = 1L,
                        updatedAtMs = 1L,
                    ),
                ),
                items = listOf(
                    InventoryItem(
                        id = "i1",
                        binId = "b1",
                        name = "Wrench",
                        photoPath = "/etc/hosts",
                        createdAtMs = 1L,
                        updatedAtMs = 1L,
                    ),
                ),
                panels = listOf(
                    BreakerPanel(
                        id = "p1",
                        name = "Main",
                        photoPath = "/sdcard/private.jpg",
                        createdAtMs = 1L,
                        updatedAtMs = 1L,
                    ),
                ),
                embeddedPhotosBase64 = emptyMap(),
            )

        repository.restoreBackupPayload(maliciousPayload, replaceExisting = true)

        assertNull(repository.binsFlow.first().single().photoPath)
        assertNull(repository.itemsFlow.first().single().photoPath)
        assertNull(repository.panelsFlow.first().single().photoPath)
    }

    @Test
    fun deleteBinRoomAndPanel_removesOwnedPhotoFilesFromPhotoStorageDir() = runTest {
        val photosDir = File(tempDir, "photos").apply { mkdirs() }
        val binPhoto = File(photosDir, "bin_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val roomBinPhoto = File(photosDir, "bin_2.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val panelPhoto = File(photosDir, "panel_1.jpg").apply { writeBytes(byteArrayOf(7, 8, 9)) }

        repository.upsertRoom(RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertBin(
            StorageBin(
                id = "b1",
                roomId = "r1",
                label = "Bin 1",
                codeTag = "BIN-01",
                photoPath = binPhoto.absolutePath,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            ),
        )
        repository.upsertBin(
            StorageBin(
                id = "b2",
                roomId = "r1",
                label = "Bin 2",
                codeTag = "BIN-02",
                photoPath = roomBinPhoto.absolutePath,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            ),
        )
        repository.upsertPanel(
            BreakerPanel(
                id = "p1",
                name = "Main Panel",
                photoPath = panelPhoto.absolutePath,
                createdAtMs = 1L,
                updatedAtMs = 1L,
            ),
        )

        repository.deleteBin("b1")
        assertFalse(binPhoto.exists())
        assertTrue(roomBinPhoto.exists())

        repository.deleteRoom("r1")
        assertFalse(roomBinPhoto.exists())

        repository.deletePanel("p1")
        assertFalse(panelPhoto.exists())
    }

    @Test
    fun fts5DirtyFlag_forcesRebuildEvenWhenRowCountsMatch() = runTest {
        repository.upsertRoom(RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L))
        repository.upsertBin(
            StorageBin("b1", "r1", "Winter Tote", "BIN-01", createdAtMs = 1L, updatedAtMs = 1L),
        )

        // Simulate an FTS5 sync failure after an underlying Room row update (count stays 1)
        val writableDb = database.openHelper.writableDatabase
        writableDb.execSQL("UPDATE bins SET label = 'Summer Kayak Gear' WHERE id = 'b1'")
        database.markFts5Dirty()

        val hits = repository.searchUnified("Kayak")
        assertTrue(hits.any { it is UnifiedSearchResult.BinMatch && it.bin.id == "b1" })
        assertFalse(database.fts5Dirty)
    }
}
