package io.appfactory.cratepin.platform

import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.VaultSummaryStats

data class CloudSyncOutcome(
    val syncedAtMs: Long,
    val destinationPath: String,
    val recordsSynced: Int,
    val summary: String,
)

data class CloudSyncSnapshotRequest(
    val accountState: AccountState,
    val rooms: List<RoomZone>,
    val bins: List<StorageBin>,
    val items: List<InventoryItem>,
    val breakers: List<CircuitBreaker>,
    val stats: VaultSummaryStats,
    val appVersion: String,
)

/**
 * Optional tenant-isolated cloud sync strictly scoped to `/tenants/crate-pin/users/{uid}/...`
 * in Play builds (Named Firestore Database `crate-pin`), and 100% offline local-only in FOSS builds.
 */
interface CloudSyncRepository {
    val isCloudSyncSupported: Boolean

    suspend fun syncTenantMetadata(request: CloudSyncSnapshotRequest): Result<CloudSyncOutcome>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>
}
