package io.appfactory.cratepin.platform

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.Timestamp
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.domain.model.BreakerStatus
import io.appfactory.cratepin.domain.model.BreakerType
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.VaultSummaryStats
import io.appfactory.cratepin.domain.model.ZoneType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayTenantIsolationTest {
    private val forbiddenPiiAndPrivilegeKeys =
        setOf(
            "email",
            "phone",
            "phoneNumber",
            "displayName",
            "photoUrl",
            "address",
            "tier",
            "isPro",
            "role",
            "admin",
            "isAdmin",
            "entitlement",
        )

    @Test
    fun tenantConfig_enforcesCratePinTenantBoundary() {
        assertEquals("crate-pin", TenantConfig.APP_TENANT_ID)
        assertTrue(TenantConfig.SCHEMA_VERSION in 1..100)
        assertNotNull(BuildConfig.FIREBASE_AUTH_TENANT_ID)
        assertEquals("crate-pin-y00ly", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("crate-pin", BuildConfig.FIRESTORE_DATABASE_ID)
    }

    @Test
    fun playAuthAndCloudSync_fallBackCleanlyUnderRobolectricPreview() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authRepo = PlatformAccountAuthRepository(context)
        val syncRepo = PlatformCloudSyncRepository(context)

        assertFalse(authRepo.isFirebaseConfigured)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
        assertTrue(syncRepo.isCloudSyncSupported)

        val signInResult = authRepo.signIn(null)
        assertTrue(signInResult.isSuccess)
        val signedIn = signInResult.getOrThrow()
        assertTrue(signedIn.isPreviewSession)
        assertEquals("preview-crate-pin-user", signedIn.uid)
        assertEquals(signedIn, authRepo.accountState.value)

        val room = RoomZone("r1", "Garage", ZoneType.GARAGE, createdAtMs = 10L, updatedAtMs = 20L)
        val bin = StorageBin("b1", "r1", "Camping Tote", "BIN-GAR-01", createdAtMs = 10L, updatedAtMs = 20L)
        val item = InventoryItem("i1", "b1", "Lantern", quantity = 2, createdAtMs = 10L, updatedAtMs = 20L)
        val breaker =
            CircuitBreaker(
                id = "br1",
                panelId = "p1",
                panelName = "Main Panel",
                slotNumber = 4,
                label = "Garage GFCI",
                breakerType = BreakerType.GFCI,
                status = BreakerStatus.ON,
                roomId = "r1",
                createdAtMs = 10L,
                updatedAtMs = 20L,
            )
        val stats = VaultSummaryStats(totalRooms = 1, totalBins = 1, totalItems = 1, totalBreakers = 1)

        val syncResult =
            syncRepo.syncTenantMetadata(
                CloudSyncSnapshotRequest(
                    accountState = signedIn,
                    rooms = listOf(room),
                    bins = listOf(bin),
                    items = listOf(item),
                    breakers = listOf(breaker),
                    stats = stats,
                    appVersion = "1.0.0",
                ),
            )
        assertTrue(syncResult.isSuccess)
        val outcome = syncResult.getOrThrow()
        assertEquals("tenants/crate-pin/users/preview-crate-pin-user (Preview)", outcome.destinationPath)
        assertEquals(3, outcome.recordsSynced)

        val previewFile = File(context.filesDir, "tenant_preview/crate-pin-sync-preview.txt")
        assertTrue(previewFile.exists())
        previewFile.delete()

        authRepo.signOut()
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun playPreviewEmailAuthReauthAndDelete_invokesCleanupAndRemovesSnapshot() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authRepo = PlatformAccountAuthRepository(context)
        val syncRepo = PlatformCloudSyncRepository(context)

        val invalidSignIn = authRepo.signInWithEmail("not-an-email", "secret123")
        assertTrue(invalidSignIn.isFailure)

        val emailSignIn = authRepo.signInWithEmail("alex@cratepin.dev", "secret123")
        assertTrue(emailSignIn.isSuccess)
        val signedIn = emailSignIn.getOrThrow()
        assertTrue(signedIn.isPreviewSession)
        assertEquals(AuthMethod.EMAIL_PASSWORD, signedIn.authMethod)
        assertEquals("alex@cratepin.dev", signedIn.email)

        val shortPasswordSignUp = authRepo.createAccountWithEmail("Alex", "alex@cratepin.dev", "short")
        assertTrue(shortPasswordSignUp.isFailure)

        val createResult = authRepo.createAccountWithEmail("Alex Home", "alex2@cratepin.dev", "secret1234")
        assertTrue(createResult.isSuccess)
        val created = createResult.getOrThrow()
        assertTrue(created.isPreviewSession)
        assertEquals("Alex Home", created.displayName)
        assertEquals("alex2@cratepin.dev", created.email)
        assertEquals(created, authRepo.accountState.value)

        assertTrue(authRepo.sendPasswordReset("invalid-email").isFailure)
        assertTrue(authRepo.sendPasswordReset("alex2@cratepin.dev").isSuccess)

        assertTrue(authRepo.reauthenticateWithEmail("").isFailure)
        assertTrue(authRepo.reauthenticateWithEmail("secret1234").isSuccess)

        val syncResult =
            syncRepo.syncTenantMetadata(
                CloudSyncSnapshotRequest(
                    accountState = created,
                    rooms = emptyList(),
                    bins = emptyList(),
                    items = emptyList(),
                    breakers = emptyList(),
                    stats = VaultSummaryStats(),
                    appVersion = "1.0.0",
                ),
            )
        assertTrue(syncResult.isSuccess)
        val previewFile = File(context.filesDir, "tenant_preview/crate-pin-sync-preview.txt")
        assertTrue(previewFile.exists())

        val beforeDeleteUids = mutableListOf<String>()
        val deleteResult =
            authRepo.deleteAccount { uid ->
                beforeDeleteUids.add(uid)
                syncRepo.deleteUserCloudData(uid)
            }
        assertEquals(DeleteAccountResult.Deleted, deleteResult)
        assertEquals(listOf(created.uid), beforeDeleteUids)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
        assertFalse(previewFile.exists())
    }

    @Test
    fun userProfilePayload_matchesFirestoreRulesSchema() {
        val uid = "uid-cratepin-01"
        val created = Timestamp(Date(1_760_000_000_000L))
        val payload = CratePinFirestorePayloads.userProfile(uid, "1.0.0", created, 1_760_000_050_000L)

        val allowed =
            setOf(
                "tenantId",
                "ownerUid",
                "schemaVersion",
                "syncEnabled",
                "appVersion",
                "lastDeviceLabel",
                "createdAt",
                "updatedAt",
            )
        val required = setOf("tenantId", "ownerUid", "schemaVersion", "syncEnabled", "createdAt", "updatedAt")
        assertMatchesFirestoreBase(payload, uid, allowed, required)

        assertTrue((payload["schemaVersion"] as Int) in 1..100)
        assertTrue(payload["syncEnabled"] is Boolean)
        (payload["appVersion"] as? String)?.let { assertTrue(it.length in 1..32) }
        (payload["lastDeviceLabel"] as? String)?.let { assertTrue(it.length in 1..64) }
    }

    @Test
    fun roomPayload_matchesFirestoreRulesSchemaAndBounds() {
        val uid = "uid-cratepin-02"
        val created = Timestamp(Date(1_760_000_000_000L))
        val validZones =
            setOf(
                "garage",
                "basement",
                "attic",
                "closet",
                "kitchen",
                "bedroom",
                "living",
                "office",
                "shed",
                "utility",
                "other",
            )
        val allowed =
            setOf(
                "tenantId",
                "ownerUid",
                "roomId",
                "name",
                "zoneType",
                "floorLabel",
                "colorHex",
                "sortOrder",
                "notes",
                "createdAt",
                "updatedAt",
            )
        val required = setOf("tenantId", "ownerUid", "roomId", "name", "zoneType", "createdAt", "updatedAt")

        val room =
            RoomZone(
                id = "room-1",
                name = "X".repeat(120),
                zoneType = ZoneType.GARAGE,
                floorLabel = "F".repeat(50),
                colorHex = "#0284C7",
                sortOrder = 99_999,
                notes = "N".repeat(1500),
                createdAtMs = 1L,
                updatedAtMs = 2L,
            )
        val payload = CratePinFirestorePayloads.room(uid, room, created, 1_760_000_100_000L)
        assertMatchesFirestoreBase(payload, uid, allowed, required)

        assertTrue((payload["roomId"] as String).length in 1..128)
        assertTrue((payload["name"] as String).length in 1..80)
        assertTrue(payload["zoneType"] in validZones)
        assertTrue((payload["floorLabel"] as String).length in 1..32)
        assertTrue(Regex("^#[0-9A-Fa-f]{6}$").matches(payload["colorHex"] as String))
        assertTrue((payload["sortOrder"] as Int) in 0..10_000)
        assertTrue((payload["notes"] as String).length in 0..1000)

        val invalidColorRoom = room.copy(name = "   ", colorHex = "not-a-hex", floorLabel = "")
        val sanitized = CratePinFirestorePayloads.room(uid, invalidColorRoom, created, 1_760_000_100_000L)
        assertEquals("Room", sanitized["name"])
        assertFalse(sanitized.containsKey("colorHex"))
        assertFalse(sanitized.containsKey("floorLabel"))
    }

    @Test
    fun binPayload_matchesFirestoreRulesSchemaAndBounds() {
        val uid = "uid-cratepin-03"
        val created = Timestamp(Date(1_760_000_000_000L))
        val allowed =
            setOf(
                "tenantId",
                "ownerUid",
                "binId",
                "roomId",
                "label",
                "codeTag",
                "shelfPosition",
                "category",
                "itemCount",
                "itemsSummary",
                "isFragile",
                "isSeasonal",
                "notes",
                "createdAt",
                "updatedAt",
            )
        val required = setOf("tenantId", "ownerUid", "binId", "roomId", "label", "itemCount", "createdAt", "updatedAt")

        val bin =
            StorageBin(
                id = "bin-1",
                roomId = "room-1",
                label = "L".repeat(100),
                codeTag = "BIN-GAR-01",
                shelfPosition = "Rack B2",
                category = "Power Tools",
                isFragile = true,
                isSeasonal = false,
                notes = "N".repeat(1200),
                createdAtMs = 1L,
                updatedAtMs = 2L,
            )
        val items =
            listOf(
                InventoryItem("i1", "bin-1", "Hammer Drill", quantity = 2, createdAtMs = 1L, updatedAtMs = 1L),
                InventoryItem("i2", "bin-1", "Socket Set", quantity = 1, createdAtMs = 1L, updatedAtMs = 1L),
            )
        val payload = CratePinFirestorePayloads.bin(uid, bin, items, created, 1_760_000_100_000L)
        assertMatchesFirestoreBase(payload, uid, allowed, required)

        assertTrue((payload["binId"] as String).length in 1..128)
        assertTrue((payload["roomId"] as String).length in 1..128)
        assertTrue((payload["label"] as String).length in 1..80)
        assertTrue((payload["codeTag"] as String).length in 1..64)
        assertTrue((payload["shelfPosition"] as String).length in 1..64)
        assertTrue((payload["category"] as String).length in 1..40)
        assertEquals(2, payload["itemCount"])
        assertTrue((payload["itemsSummary"] as String).length in 0..4000)
        assertTrue(payload["isFragile"] is Boolean)
        assertTrue(payload["isSeasonal"] is Boolean)
        assertTrue((payload["notes"] as String).length in 0..1000)
    }

    @Test
    fun breakerPayload_matchesFirestoreRulesSchemaAndBounds() {
        val uid = "uid-cratepin-04"
        val created = Timestamp(Date(1_760_000_000_000L))
        val breakerTypes = setOf("standard", "gfci", "afci", "dual_function", "main", "subpanel")
        val breakerAllowed =
            setOf(
                "tenantId",
                "ownerUid",
                "breakerId",
                "panelName",
                "slotNumber",
                "label",
                "amperage",
                "voltage",
                "poleCount",
                "breakerType",
                "roomId",
                "isCritical",
                "notes",
                "createdAt",
                "updatedAt",
            )
        val breakerRequired =
            setOf(
                "tenantId",
                "ownerUid",
                "breakerId",
                "panelName",
                "slotNumber",
                "label",
                "amperage",
                "createdAt",
                "updatedAt",
            )
        val breaker =
            CircuitBreaker(
                id = "br-1",
                panelId = "p-1",
                panelName = "Main Panel",
                slotNumber = 300,
                label = "Kitchen Fridge",
                amperage = 999,
                voltage = 240,
                poleCount = 2,
                breakerType = BreakerType.DUAL_FUNCTION,
                roomId = "room-kitchen",
                isCritical = true,
                notes = "Dedicated line",
                createdAtMs = 1L,
                updatedAtMs = 2L,
            )
        val breakerPayload = CratePinFirestorePayloads.breaker(uid, breaker, created, 1_760_000_100_000L)
        assertMatchesFirestoreBase(breakerPayload, uid, breakerAllowed, breakerRequired)
        assertTrue((breakerPayload["breakerId"] as String).length in 1..128)
        assertTrue((breakerPayload["panelName"] as String).length in 1..80)
        assertTrue((breakerPayload["slotNumber"] as Int) in 1..200)
        assertTrue((breakerPayload["label"] as String).length in 1..80)
        assertTrue((breakerPayload["amperage"] as Int) in 5..400)
        assertTrue((breakerPayload["voltage"] as Int) in 12..600)
        assertTrue((breakerPayload["poleCount"] as Int) in 1..4)
        assertTrue(breakerPayload["breakerType"] in breakerTypes)
        assertTrue((breakerPayload["roomId"] as String).length in 1..128)
        assertTrue(breakerPayload["isCritical"] is Boolean)
    }

    @Test
    fun statsPayload_matchesFirestoreRulesSchemaAndBounds() {
        val uid = "uid-cratepin-05"
        val created = Timestamp(Date(1_760_000_000_000L))
        val statsAllowed =
            setOf(
                "tenantId",
                "ownerUid",
                "totalRooms",
                "totalBins",
                "totalItems",
                "totalBreakers",
                "lastUpdatedActivityAt",
                "createdAt",
                "updatedAt",
            )
        val statsRequired =
            setOf(
                "tenantId",
                "ownerUid",
                "totalRooms",
                "totalBins",
                "totalItems",
                "totalBreakers",
                "createdAt",
                "updatedAt",
            )
        val stats =
            VaultSummaryStats(
                totalRooms = 4,
                totalBins = 28,
                totalItems = 142,
                totalBreakers = 24,
                lastActivityMs = 1_760_000_090_000L,
            )
        val statsPayload = CratePinFirestorePayloads.stats(uid, stats, created, 1_760_000_100_000L)
        assertMatchesFirestoreBase(statsPayload, uid, statsAllowed, statsRequired)
        assertTrue((statsPayload["totalRooms"] as Int) in 0..1000)
        assertTrue((statsPayload["totalBins"] as Int) in 0..100_000)
        assertTrue((statsPayload["totalItems"] as Int) in 0..1_000_000)
        assertTrue((statsPayload["totalBreakers"] as Int) in 0..10_000)
        assertTrue(statsPayload["lastUpdatedActivityAt"] is Timestamp)
    }

    private fun assertMatchesFirestoreBase(
        payload: Map<String, Any>,
        expectedUid: String,
        allowedKeys: Set<String>,
        requiredKeys: Set<String>,
    ) {
        assertTrue(
            "Unexpected keys in payload: ${payload.keys - allowedKeys}",
            allowedKeys.containsAll(payload.keys),
        )
        assertTrue(
            "Missing required keys in payload: ${requiredKeys - payload.keys}",
            payload.keys.containsAll(requiredKeys),
        )
        assertTrue(
            "Forbidden PII or privilege keys found",
            payload.keys.none { it in forbiddenPiiAndPrivilegeKeys },
        )
        assertEquals("crate-pin", payload["tenantId"])
        assertEquals(expectedUid, payload["ownerUid"])
        assertTrue(payload["createdAt"] is Timestamp)
        assertTrue(payload["updatedAt"] is Timestamp)
    }
}
