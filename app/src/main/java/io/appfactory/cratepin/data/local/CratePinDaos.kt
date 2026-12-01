// Aggregates five focused Room DAO interfaces for the CratePin schema in one file.
@file:Suppress("TooManyFunctions")

package io.appfactory.cratepin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<RoomZoneEntity>>

    @Query("SELECT * FROM rooms ORDER BY sortOrder ASC, name ASC")
    suspend fun snapshot(): List<RoomZoneEntity>

    @Query("SELECT * FROM rooms WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): RoomZoneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RoomZoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RoomZoneEntity>)

    @Query("DELETE FROM rooms WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM rooms")
    suspend fun deleteAll()
}

@Dao
interface BinDao {
    @Query("SELECT * FROM bins ORDER BY updatedAtMs DESC, label ASC")
    fun observeAll(): Flow<List<StorageBinEntity>>

    @Query("SELECT * FROM bins ORDER BY updatedAtMs DESC, label ASC")
    suspend fun snapshot(): List<StorageBinEntity>

    @Query("SELECT * FROM bins WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): StorageBinEntity?

    @Query("SELECT * FROM bins WHERE qrPayload = :qrPayload LIMIT 1")
    suspend fun findByQrPayload(qrPayload: String): StorageBinEntity?

    @Query("SELECT id FROM bins WHERE roomId = :roomId")
    suspend fun findIdsByRoomId(roomId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StorageBinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<StorageBinEntity>)

    @Query("DELETE FROM bins WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bins WHERE roomId = :roomId")
    suspend fun deleteByRoomId(roomId: String)

    @Query("DELETE FROM bins")
    suspend fun deleteAll()

    @Query(
        """
        SELECT * FROM bins
        WHERE label LIKE :pattern ESCAPE '\'
           OR codeTag LIKE :pattern ESCAPE '\'
           OR category LIKE :pattern ESCAPE '\'
           OR shelfPosition LIKE :pattern ESCAPE '\'
           OR notes LIKE :pattern ESCAPE '\'
        ORDER BY updatedAtMs DESC, label ASC
        LIMIT :limit
        """,
    )
    suspend fun searchBinsFallback(pattern: String, limit: Int = 60): List<StorageBinEntity>
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY updatedAtMs DESC, name ASC")
    fun observeAll(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM items ORDER BY updatedAtMs DESC, name ASC")
    suspend fun snapshot(): List<InventoryItemEntity>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): InventoryItemEntity?

    @Query("SELECT id FROM items WHERE binId = :binId")
    suspend fun findIdsByBinId(binId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<InventoryItemEntity>)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM items WHERE binId = :binId")
    suspend fun deleteByBinId(binId: String)

    @Query("DELETE FROM items WHERE binId IN (:binIds)")
    suspend fun deleteByBinIds(binIds: List<String>)

    @Query("DELETE FROM items")
    suspend fun deleteAll()

    @Query(
        """
        SELECT * FROM items
        WHERE name LIKE :pattern ESCAPE '\'
           OR category LIKE :pattern ESCAPE '\'
           OR brand LIKE :pattern ESCAPE '\'
           OR modelNumber LIKE :pattern ESCAPE '\'
           OR serialNumber LIKE :pattern ESCAPE '\'
           OR tagsCsv LIKE :pattern ESCAPE '\'
           OR notes LIKE :pattern ESCAPE '\'
        ORDER BY updatedAtMs DESC, name ASC
        LIMIT :limit
        """,
    )
    suspend fun searchItemsFallback(pattern: String, limit: Int = 80): List<InventoryItemEntity>
}

@Dao
interface BreakerPanelDao {
    @Query("SELECT * FROM breaker_panels ORDER BY name ASC")
    fun observeAll(): Flow<List<BreakerPanelEntity>>

    @Query("SELECT * FROM breaker_panels ORDER BY name ASC")
    suspend fun snapshot(): List<BreakerPanelEntity>

    @Query("SELECT * FROM breaker_panels WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): BreakerPanelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BreakerPanelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BreakerPanelEntity>)

    @Query("DELETE FROM breaker_panels WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM breaker_panels")
    suspend fun deleteAll()
}

@Dao
interface BreakerDao {
    @Query("SELECT * FROM breakers ORDER BY panelName ASC, slotNumber ASC")
    fun observeAll(): Flow<List<CircuitBreakerEntity>>

    @Query("SELECT * FROM breakers ORDER BY panelName ASC, slotNumber ASC")
    suspend fun snapshot(): List<CircuitBreakerEntity>

    @Query("SELECT * FROM breakers WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): CircuitBreakerEntity?

    @Query("SELECT id FROM breakers WHERE panelId = :panelId")
    suspend fun findIdsByPanelId(panelId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CircuitBreakerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CircuitBreakerEntity>)

    @Query("DELETE FROM breakers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM breakers WHERE panelId = :panelId")
    suspend fun deleteByPanelId(panelId: String)

    @Query("DELETE FROM breakers")
    suspend fun deleteAll()

    @Query(
        """
        SELECT * FROM breakers
        WHERE label LIKE :pattern ESCAPE '\'
           OR panelName LIKE :pattern ESCAPE '\'
           OR notes LIKE :pattern ESCAPE '\'
           OR roomId IN (SELECT id FROM rooms WHERE name LIKE :pattern ESCAPE '\')
           OR CAST(slotNumber AS TEXT) LIKE :pattern ESCAPE '\'
           OR CAST(amperage AS TEXT) LIKE :pattern ESCAPE '\'
        ORDER BY panelName ASC, slotNumber ASC
        LIMIT :limit
        """,
    )
    suspend fun searchBreakersFallback(pattern: String, limit: Int = 60): List<CircuitBreakerEntity>
}
