package io.appfactory.cratepin.platform

/**
 * 100% offline FOSS cloud sync implementation: zero network calls, zero Firebase SDK references.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncTenantMetadata(request: CloudSyncSnapshotRequest): Result<CloudSyncOutcome> {
        val total = request.rooms.size + request.bins.size + request.breakers.size
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = System.currentTimeMillis(),
                destinationPath = "Local Device Only (FOSS)",
                recordsSynced = total,
                summary = "FOSS builds keep all ${request.bins.size} bin(s) and " +
                    "${request.breakers.size} breaker(s) 100% offline.",
            ),
        )
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)
}
