package io.appfactory.cratepin.domain

import io.appfactory.cratepin.domain.backup.EncryptedVaultCodec
import io.appfactory.cratepin.domain.backup.VaultBackupPayload
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EncryptedVaultCodecSecurityTest {
    @Test
    fun validatePayload_sanitizesNanAndInfiniteCoordinatesAndClampsOutOfRange() {
        val base = validPayload()
        val dirty =
            base.copy(
                items = listOf(
                    base.items.single().copy(pinX = Float.NaN, pinY = Float.POSITIVE_INFINITY),
                    base.items.single().copy(id = "i2", pinX = -0.5f, pinY = 1.75f),
                ),
                breakers = listOf(
                    base.breakers.single().copy(pinX = Float.NEGATIVE_INFINITY, pinY = Float.NaN),
                    base.breakers.single().copy(id = "br2", pinX = 2.0f, pinY = -1.0f),
                ),
            )

        val sanitized = EncryptedVaultCodec.validatePayload(dirty)
        assertNull(sanitized.items[0].pinX)
        assertNull(sanitized.items[0].pinY)
        assertEquals(0f, sanitized.items[1].pinX!!, 0.0001f)
        assertEquals(1f, sanitized.items[1].pinY!!, 0.0001f)

        assertNull(sanitized.breakers[0].pinX)
        assertNull(sanitized.breakers[0].pinY)
        assertEquals(1f, sanitized.breakers[1].pinX!!, 0.0001f)
        assertEquals(0f, sanitized.breakers[1].pinY!!, 0.0001f)
    }

    @Test
    fun decode_sanitizesJsonOverflowInfinityCoordinates() {
        val jsonWithOverflowFloat =
            """
            {
              "schemaVersion": 1,
              "tenantId": "crate-pin",
              "exportedAtMs": 1000,
              "rooms": [{"id":"r1","name":"Garage","zoneType":"GARAGE","createdAtMs":1,"updatedAtMs":1}],
              "bins": [{"id":"b1","roomId":"r1","label":"Tote","codeTag":"BIN-01","createdAtMs":1,"updatedAtMs":1}],
              "items": [{
                "id":"i1","binId":"b1","name":"Drill","pinX":1e39,"pinY":-1e39,"createdAtMs":1,"updatedAtMs":1
              }],
              "panels": [],
              "breakers": []
            }
            """.trimIndent()

        val result = EncryptedVaultCodec.decode(jsonWithOverflowFloat.toByteArray(Charsets.UTF_8), null)
        assertTrue(result.isSuccess)
        val item = result.getOrThrow().payload.items.single()
        assertNull(item.pinX)
        assertNull(item.pinY)
    }

    @Test
    fun decode_rejectsOrphanForeignKeysAndDuplicateIds() {
        val base = validPayload()

        val orphanBin = base.copy(bins = listOf(base.bins.single().copy(roomId = "missing-room")))
        assertDecodeFails(orphanBin)

        val orphanItem = base.copy(items = listOf(base.items.single().copy(binId = "missing-bin")))
        assertDecodeFails(orphanItem)

        val orphanBreakerPanel = base.copy(breakers = listOf(base.breakers.single().copy(panelId = "missing-panel")))
        assertDecodeFails(orphanBreakerPanel)

        val orphanBreakerRoom = base.copy(breakers = listOf(base.breakers.single().copy(roomId = "missing-room")))
        assertDecodeFails(orphanBreakerRoom)

        val duplicateBin = base.copy(bins = listOf(base.bins.single(), base.bins.single().copy(label = "Dup")))
        assertDecodeFails(duplicateBin)

        val blankRoomId = base.copy(
            rooms = listOf(base.rooms.single().copy(id = "   ")),
            bins = emptyList(),
            items = emptyList(),
            breakers = emptyList(),
        )
        assertDecodeFails(blankRoomId)
    }

    @Test
    fun decode_enforcesBoundedStringsCountsPhotoSizesAndZipEntries() {
        val base = validPayload()

        val oversizedLabel = "X".repeat(EncryptedVaultCodec.MAX_STRING_LENGTH + 1)
        val oversizedItem = base.copy(items = listOf(base.items.single().copy(name = oversizedLabel)))
        assertDecodeFails(oversizedItem)

        val oversizedPhoto =
            base.copy(
                embeddedPhotosBase64 = mapOf(
                    "photo_1" to "A".repeat(EncryptedVaultCodec.MAX_PHOTO_BASE64_LENGTH + 1),
                ),
            )
        assertTrue(runCatching { EncryptedVaultCodec.validatePayload(oversizedPhoto) }.isFailure)

        val tooManyRooms =
            base.copy(
                rooms = (1..EncryptedVaultCodec.MAX_ROOMS + 1).map { idx ->
                    RoomZone("r-$idx", "Room $idx", ZoneType.OTHER, createdAtMs = 1L, updatedAtMs = 1L)
                },
                bins = emptyList(),
                items = emptyList(),
                breakers = emptyList(),
            )
        assertDecodeFails(tooManyRooms)

        val zipOut = ByteArrayOutputStream()
        ZipOutputStream(zipOut).use { zip ->
            for (idx in 1..(EncryptedVaultCodec.MAX_ZIP_ENTRIES + 1)) {
                zip.putNextEntry(ZipEntry("extra_$idx.txt"))
                zip.write("x".toByteArray())
                zip.closeEntry()
            }
        }
        assertTrue(EncryptedVaultCodec.decode(zipOut.toByteArray(), null).isFailure)
    }

    private fun assertDecodeFails(payload: VaultBackupPayload) {
        val raw = EncryptedVaultCodec.json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val res = EncryptedVaultCodec.decode(raw, null)
        assertTrue(res.isFailure)
    }

    private fun validPayload(): VaultBackupPayload = VaultBackupPayload(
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
    )
}
