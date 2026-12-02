package io.appfactory.cratepin.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.VaultSummaryStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Date

/**
 * Play-flavor tenant-isolated Firestore sync strictly scoped to Named Firestore DB `crate-pin`
 * (`BuildConfig.FIRESTORE_DATABASE_ID`).
 * Documents live exclusively under `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)`
 * with immutable `tenantId = "crate-pin"` and `ownerUid = uid`, and zero PII or entitlement fields.
 */
@Suppress("TooManyFunctions")
class PlatformCloudSyncRepository(private val context: Context) : CloudSyncRepository {
    private val isRobolectric: Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    override val isCloudSyncSupported: Boolean = true

    private fun hasLiveFirebase(): Boolean = !isRobolectric &&
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)

    private fun resolveFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        return if (dbId.isNotEmpty() && dbId != "(default)") {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun syncTenantMetadata(request: CloudSyncSnapshotRequest): Result<CloudSyncOutcome> =
        withContext(Dispatchers.IO) {
            try {
                val signedIn = request.accountState as? AccountState.SignedIn
                val nowMs = System.currentTimeMillis()
                if (hasLiveFirebase() && signedIn != null && !signedIn.isPreviewSession) {
                    syncLiveFirestore(signedIn.uid, request, nowMs)
                } else {
                    writeLocalPreviewSnapshot(signedIn, request, nowMs)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                Result.failure(
                    IllegalStateException(FirebaseErrorMapper.firestoreMessage(err, "Cloud sync failed.")),
                )
            }
        }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!hasLiveFirebase() || uid.startsWith("preview-")) {
                deletePreviewSnapshot()
                return@withContext Result.success(Unit)
            }
            val db = resolveFirestore()
            val userRoot =
                db.collection("tenants")
                    .document(TenantConfig.APP_TENANT_ID)
                    .collection("users")
                    .document(uid)

            val completed =
                withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                    deleteCollectionDocs(userRoot.collection("rooms"))
                    deleteCollectionDocs(userRoot.collection("bins"))
                    deleteCollectionDocs(userRoot.collection("breakers"))
                    deleteCollectionDocs(userRoot.collection("stats"))
                    runCatching { userRoot.delete().await() }
                    deletePreviewSnapshot()
                    true
                }
            if (completed == true) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Timed out removing cloud backup data."))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Result.failure(
                IllegalStateException(
                    FirebaseErrorMapper.firestoreMessage(err, "Could not remove cloud backup data."),
                ),
            )
        }
    }

    private suspend fun deleteCollectionDocs(collection: CollectionReference) {
        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            doc.reference.delete().await()
        }
    }

    private fun deletePreviewSnapshot() {
        val file = File(File(context.filesDir, "tenant_preview"), "${TenantConfig.APP_TENANT_ID}-sync-preview.txt")
        if (file.exists()) file.delete()
    }

    private suspend fun syncLiveFirestore(
        uid: String,
        request: CloudSyncSnapshotRequest,
        nowMs: Long,
    ): Result<CloudSyncOutcome> {
        val userRoot =
            resolveFirestore()
                .collection("tenants")
                .document(TenantConfig.APP_TENANT_ID)
                .collection("users")
                .document(uid)

        val itemsByBin = request.items.groupBy { it.binId }
        val totalRecords =
            withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                syncUserRootDoc(userRoot, uid, request.appVersion, nowMs)
                val syncedRooms = syncRooms(userRoot, uid, request.rooms, nowMs)
                val syncedBins = syncBins(userRoot, uid, request.bins, itemsByBin, nowMs)
                val syncedBreakers = syncBreakers(userRoot, uid, request.breakers, nowMs)
                syncStatsDoc(userRoot, uid, request.stats, nowMs)
                syncedRooms + syncedBins + syncedBreakers
            } ?: error("Tenant Firestore sync timed out.")

        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = nowMs,
                destinationPath = "tenants/${TenantConfig.APP_TENANT_ID}/users/$uid",
                recordsSynced = totalRecords,
                summary =
                "Synced ${request.rooms.size} room(s), ${request.bins.size} bin(s), " +
                    "${request.breakers.size} breaker(s) to cloud vault.",
            ),
        )
    }

    private suspend fun syncUserRootDoc(userRoot: DocumentReference, uid: String, appVersion: String, nowMs: Long) {
        val existingCreatedAt = fetchCreatedAt(userRoot, Timestamp(Date(nowMs)))
        userRoot.set(CratePinFirestorePayloads.userProfile(uid, appVersion, existingCreatedAt, nowMs)).await()
    }

    private suspend fun syncRooms(userRoot: DocumentReference, uid: String, rooms: List<RoomZone>, nowMs: Long): Int {
        val col = userRoot.collection("rooms")
        var count = 0
        for (room in rooms) {
            val docId = room.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val createdAt = fetchCreatedAt(docRef, Timestamp(Date(room.createdAtMs.coerceAtLeast(1L))))
            docRef.set(CratePinFirestorePayloads.room(uid, room, createdAt, nowMs)).await()
            count++
        }
        return count
    }

    private suspend fun syncBins(
        userRoot: DocumentReference,
        uid: String,
        bins: List<StorageBin>,
        itemsByBin: Map<String, List<InventoryItem>>,
        nowMs: Long,
    ): Int {
        val col = userRoot.collection("bins")
        var count = 0
        for (bin in bins) {
            val docId = bin.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val createdAt = fetchCreatedAt(docRef, Timestamp(Date(bin.createdAtMs.coerceAtLeast(1L))))
            val binItems = itemsByBin[bin.id].orEmpty()
            docRef.set(CratePinFirestorePayloads.bin(uid, bin, binItems, createdAt, nowMs)).await()
            count++
        }
        return count
    }

    private suspend fun syncBreakers(
        userRoot: DocumentReference,
        uid: String,
        breakers: List<CircuitBreaker>,
        nowMs: Long,
    ): Int {
        val col = userRoot.collection("breakers")
        var count = 0
        for (breaker in breakers) {
            val docId = breaker.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val createdAt = fetchCreatedAt(docRef, Timestamp(Date(breaker.createdAtMs.coerceAtLeast(1L))))
            docRef.set(CratePinFirestorePayloads.breaker(uid, breaker, createdAt, nowMs)).await()
            count++
        }
        return count
    }

    private suspend fun syncStatsDoc(userRoot: DocumentReference, uid: String, stats: VaultSummaryStats, nowMs: Long) {
        val ref = userRoot.collection("stats").document("summary")
        val createdAt = fetchCreatedAt(ref, Timestamp(Date(nowMs)))
        ref.set(CratePinFirestorePayloads.stats(uid, stats, createdAt, nowMs)).await()
    }

    private suspend fun fetchCreatedAt(docRef: DocumentReference, fallback: Timestamp): Timestamp =
        runCatching { docRef.get().await().getTimestamp("createdAt") ?: fallback }.getOrDefault(fallback)

    private fun writeLocalPreviewSnapshot(
        signedIn: AccountState.SignedIn?,
        request: CloudSyncSnapshotRequest,
        nowMs: Long,
    ): Result<CloudSyncOutcome> {
        val dir = File(context.filesDir, "tenant_preview").apply { mkdirs() }
        val uid = signedIn?.uid ?: "local-preview"
        val file = File(dir, "${TenantConfig.APP_TENANT_ID}-sync-preview.txt")
        file.writeText(
            "tenant=${TenantConfig.APP_TENANT_ID}\n" +
                "uid=$uid\n" +
                "rooms=${request.rooms.size}\n" +
                "bins=${request.bins.size}\n" +
                "items=${request.items.size}\n" +
                "breakers=${request.breakers.size}\n",
            Charsets.UTF_8,
        )
        val total = request.rooms.size + request.bins.size + request.breakers.size
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = nowMs,
                destinationPath = "tenants/${TenantConfig.APP_TENANT_ID}/users/$uid (Preview)",
                recordsSynced = total,
                summary =
                "Local Preview synced ${request.bins.size} bin(s) & ${request.breakers.size} breaker(s) " +
                    "to tenant '${TenantConfig.APP_TENANT_ID}'.",
            ),
        )
    }

    private companion object {
        const val SYNC_TIMEOUT_MS = 15_000L
    }
}

/**
 * Pure payload builders matching CratePin Firestore rules validators field-for-field.
 */
object CratePinFirestorePayloads {
    private val hexColorRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun userProfile(uid: String, appVersion: String, createdAt: Timestamp, nowMs: Long): Map<String, Any> = buildMap {
        put("tenantId", TenantConfig.APP_TENANT_ID)
        put("ownerUid", uid)
        put("schemaVersion", TenantConfig.SCHEMA_VERSION.coerceIn(1, 100))
        put("syncEnabled", true)
        val version = appVersion.trim().take(32)
        if (version.isNotEmpty()) put("appVersion", version)
        val device = Build.MODEL.orEmpty().trim().take(64)
        if (device.isNotEmpty()) put("lastDeviceLabel", device)
        put("createdAt", createdAt)
        put("updatedAt", Timestamp(Date(nowMs)))
    }

    fun room(uid: String, room: RoomZone, createdAt: Timestamp, nowMs: Long): Map<String, Any> = buildMap {
        put("tenantId", TenantConfig.APP_TENANT_ID)
        put("ownerUid", uid)
        put("roomId", room.id.trim().take(128))
        put("name", room.name.trim().ifEmpty { "Room" }.take(80))
        put("zoneType", room.zoneType.firestoreKey)
        val floor = room.floorLabel.trim().take(32)
        if (floor.isNotEmpty()) put("floorLabel", floor)
        val color = room.colorHex.trim()
        if (hexColorRegex.matches(color)) put("colorHex", color)
        put("sortOrder", room.sortOrder.coerceIn(0, 10_000))
        put("notes", room.notes.trim().take(1000))
        put("createdAt", createdAt)
        put("updatedAt", Timestamp(Date(nowMs)))
    }

    fun bin(
        uid: String,
        bin: StorageBin,
        items: List<InventoryItem>,
        createdAt: Timestamp,
        nowMs: Long,
    ): Map<String, Any> = buildMap {
        put("tenantId", TenantConfig.APP_TENANT_ID)
        put("ownerUid", uid)
        put("binId", bin.id.trim().take(128))
        put("roomId", bin.roomId.trim().take(128))
        put("label", bin.label.trim().ifEmpty { "Bin" }.take(80))
        val tag = bin.codeTag.trim().take(64)
        if (tag.isNotEmpty()) put("codeTag", tag)
        val shelf = bin.shelfPosition.trim().take(64)
        if (shelf.isNotEmpty()) put("shelfPosition", shelf)
        val cat = bin.category.trim().take(40)
        if (cat.isNotEmpty()) put("category", cat)
        put("itemCount", items.size.coerceIn(0, 10_000))
        val summary = items.joinToString(", ") { "${it.quantity}x ${it.name}" }.take(4000)
        put("itemsSummary", summary)
        put("isFragile", bin.isFragile)
        put("isSeasonal", bin.isSeasonal)
        put("notes", bin.notes.trim().take(1000))
        put("createdAt", createdAt)
        put("updatedAt", Timestamp(Date(nowMs)))
    }

    fun breaker(uid: String, breaker: CircuitBreaker, createdAt: Timestamp, nowMs: Long): Map<String, Any> = buildMap {
        put("tenantId", TenantConfig.APP_TENANT_ID)
        put("ownerUid", uid)
        put("breakerId", breaker.id.trim().take(128))
        put("panelName", breaker.panelName.trim().ifEmpty { "Main Panel" }.take(80))
        put("slotNumber", breaker.slotNumber.coerceIn(1, 200))
        put("label", breaker.label.trim().ifEmpty { "Circuit" }.take(80))
        put("amperage", breaker.amperage.coerceIn(5, 400))
        put("voltage", breaker.voltage.coerceIn(12, 600))
        put("poleCount", breaker.poleCount.coerceIn(1, 4))
        put("breakerType", breaker.breakerType.firestoreKey)
        val linkedRoom = breaker.roomId?.trim().orEmpty().take(128)
        if (linkedRoom.isNotEmpty()) put("roomId", linkedRoom)
        put("isCritical", breaker.isCritical)
        put("notes", breaker.notes.trim().take(1000))
        put("createdAt", createdAt)
        put("updatedAt", Timestamp(Date(nowMs)))
    }

    fun stats(uid: String, stats: VaultSummaryStats, createdAt: Timestamp, nowMs: Long): Map<String, Any> = buildMap {
        put("tenantId", TenantConfig.APP_TENANT_ID)
        put("ownerUid", uid)
        put("totalRooms", stats.totalRooms.coerceIn(0, 1000))
        put("totalBins", stats.totalBins.coerceIn(0, 100_000))
        put("totalItems", stats.totalItems.coerceIn(0, 1_000_000))
        put("totalBreakers", stats.totalBreakers.coerceIn(0, 10_000))
        if (stats.lastActivityMs > 0L) {
            put("lastUpdatedActivityAt", Timestamp(Date(stats.lastActivityMs)))
        }
        put("createdAt", createdAt)
        put("updatedAt", Timestamp(Date(nowMs)))
    }
}
