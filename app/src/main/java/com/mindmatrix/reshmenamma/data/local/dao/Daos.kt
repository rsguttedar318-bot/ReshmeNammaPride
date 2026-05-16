package com.mindmatrix.reshmenamma.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import com.mindmatrix.reshmenamma.data.local.entities.IdealClimateRange
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {
    @Query("SELECT * FROM batches ORDER BY createdAt DESC")
    fun getAllBatches(): Flow<List<Batch>>

    @Query("SELECT * FROM batches WHERE isActive = 1 ORDER BY createdAt DESC LIMIT 1")
    fun observeActiveBatch(): Flow<Batch?>

    @Query("SELECT * FROM batches WHERE isActive = 1 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getActiveBatch(): Batch?

    @Query("SELECT * FROM batches WHERE id = :batchId")
    fun observeBatchById(batchId: Long): Flow<Batch?>

    @Query("SELECT * FROM batches WHERE id = :batchId")
    suspend fun getBatchById(batchId: Long): Batch?

    @Query("SELECT COUNT(*) FROM batches WHERE batchName = :name AND id != :ignoreId")
    suspend fun countByName(name: String, ignoreId: Long = 0): Int

    @Insert
    suspend fun insertBatch(batch: Batch): Long

    @Update
    suspend fun updateBatch(batch: Batch)

    @Delete
    suspend fun deleteBatch(batch: Batch)

    @Query("UPDATE batches SET isActive = 0 WHERE isActive = 1")
    suspend fun deactivateAll()
}

@Dao
interface ClimateEntryDao {
    @Query("SELECT * FROM climate_entries WHERE batchId = :batchId ORDER BY timestamp DESC")
    fun getEntriesByBatch(batchId: Long): Flow<List<ClimateEntry>>

    @Query("SELECT * FROM climate_entries WHERE batchId = :batchId ORDER BY timestamp DESC LIMIT 1")
    fun observeLastEntry(batchId: Long): Flow<ClimateEntry?>

    @Query("SELECT * FROM climate_entries WHERE batchId = :batchId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastEntry(batchId: Long): ClimateEntry?

    @Query("SELECT * FROM climate_entries WHERE batchId = :batchId ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getEntriesPaginated(batchId: Long, limit: Int, offset: Int): List<ClimateEntry>

    @Query("SELECT COUNT(*) FROM climate_entries WHERE batchId = :batchId AND dayNumber = :dayNumber AND entryTime = :entryTime")
    suspend fun duplicateCount(batchId: Long, dayNumber: Int, entryTime: String): Int

    @Insert
    suspend fun insertEntry(entry: ClimateEntry): Long

    @Delete
    suspend fun deleteEntry(entry: ClimateEntry)

    @Query("DELETE FROM climate_entries WHERE timestamp < :cutoffTime")
    suspend fun deleteOldEntries(cutoffTime: Long)
}

@Dao
interface HarvestDao {
    @Query("SELECT * FROM harvests WHERE batchId = :batchId LIMIT 1")
    fun observeHarvest(batchId: Long): Flow<Harvest?>

    @Query("SELECT * FROM harvests WHERE batchId = :batchId LIMIT 1")
    suspend fun getHarvest(batchId: Long): Harvest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHarvest(harvest: Harvest): Long

    @Delete
    suspend fun deleteHarvest(harvest: Harvest)
}

@Dao
interface IdealClimateRangeDao {
    @Query("SELECT * FROM ideal_climate_ranges ORDER BY stage")
    fun observeRanges(): Flow<List<IdealClimateRange>>

    @Query("SELECT * FROM ideal_climate_ranges WHERE stage = :stage LIMIT 1")
    suspend fun getRangeByStage(stage: Int): IdealClimateRange

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ranges: List<IdealClimateRange>)
}
