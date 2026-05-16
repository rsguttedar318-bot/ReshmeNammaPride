package com.mindmatrix.reshmenamma.data.repository

import com.mindmatrix.reshmenamma.data.local.dao.BatchDao
import com.mindmatrix.reshmenamma.data.local.dao.ClimateEntryDao
import com.mindmatrix.reshmenamma.data.local.dao.HarvestDao
import com.mindmatrix.reshmenamma.data.local.dao.IdealClimateRangeDao
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import com.mindmatrix.reshmenamma.domain.model.ClimateStatus
import com.mindmatrix.reshmenamma.domain.usecase.AnalyzeClimateUseCase
import kotlinx.coroutines.flow.Flow

class BatchRepository(private val batchDao: BatchDao) {
    val allBatches: Flow<List<Batch>> = batchDao.getAllBatches()
    val activeBatch: Flow<Batch?> = batchDao.observeActiveBatch()
    suspend fun getActiveBatch(): Batch? = batchDao.getActiveBatch()
    fun observeBatch(id: Long): Flow<Batch?> = batchDao.observeBatchById(id)
    suspend fun getBatchById(id: Long): Batch? = batchDao.getBatchById(id)
    suspend fun isNameTaken(name: String, ignoreId: Long = 0) = batchDao.countByName(name.trim(), ignoreId) > 0

    suspend fun createBatch(name: String, breed: String, startDate: Long, totalEggs: Int, initialStage: Int, notes: String, imagePath: String?): Long {
        batchDao.deactivateAll()
        return batchDao.insertBatch(
            Batch(batchName = name.trim(), breed = breed, startDate = startDate, totalEggs = totalEggs, currentStage = initialStage, notes = notes.trim(), imagePath = imagePath)
        )
    }

    suspend fun updateBatch(batch: Batch) = batchDao.updateBatch(batch)
    suspend fun updateStage(batchId: Long, newStage: Int) = getBatchById(batchId)?.let { batchDao.updateBatch(it.copy(currentStage = newStage)) }
    suspend fun completeBatch(batchId: Long) = getBatchById(batchId)?.let { batchDao.updateBatch(it.copy(isActive = false, endDate = System.currentTimeMillis())) }
    suspend fun deleteBatch(batch: Batch) = batchDao.deleteBatch(batch)
}

class ClimateRepository(
    private val climateEntryDao: ClimateEntryDao,
    private val idealClimateRangeDao: IdealClimateRangeDao,
    private val analyzeClimateUseCase: AnalyzeClimateUseCase
) {
    fun getEntriesByBatch(batchId: Long): Flow<List<ClimateEntry>> = climateEntryDao.getEntriesByBatch(batchId)
    fun observeLastEntry(batchId: Long): Flow<ClimateEntry?> = climateEntryDao.observeLastEntry(batchId)
    suspend fun getLastEntry(batchId: Long): ClimateEntry? = climateEntryDao.getLastEntry(batchId)
    fun ranges() = idealClimateRangeDao.observeRanges()
    suspend fun getRange(stage: Int) = idealClimateRangeDao.getRangeByStage(stage)

    suspend fun addClimateEntry(batchId: Long, temperature: Float, humidity: Float, entryTime: String, dayNumber: Int, stage: Int, notes: String, imagePath: String?): ClimateEntry {
        require(temperature in 10f..45f) { "Temperature must be between 10C and 45C." }
        require(humidity in 40f..90f) { "Humidity must be between 40% and 90%." }
        require(climateEntryDao.duplicateCount(batchId, dayNumber, entryTime) == 0) { "$entryTime entry already exists for day $dayNumber." }
        val range = idealClimateRangeDao.getRangeByStage(stage)
        val status: ClimateStatus = analyzeClimateUseCase(temperature, humidity, range)
        val entry = ClimateEntry(
            batchId = batchId,
            temperature = temperature,
            humidity = humidity,
            entryTime = entryTime,
            climateStatus = status.name,
            dayNumber = dayNumber,
            stage = stage,
            notes = notes.trim(),
            imagePath = imagePath
        )
        return entry.copy(id = climateEntryDao.insertEntry(entry))
    }

    suspend fun deleteEntry(entry: ClimateEntry) = climateEntryDao.deleteEntry(entry)
    suspend fun deleteOldEntries(cutoffTime: Long) = climateEntryDao.deleteOldEntries(cutoffTime)
}

class HarvestRepository(private val harvestDao: HarvestDao, private val batchRepository: BatchRepository) {
    fun observeHarvest(batchId: Long): Flow<Harvest?> = harvestDao.observeHarvest(batchId)
    suspend fun getHarvest(batchId: Long): Harvest? = harvestDao.getHarvest(batchId)

    suspend fun saveHarvest(batch: Batch, date: Long, cocoons: Int, weight: Float, quality: String, notes: String, imagePath: String?): Long {
        require(date >= batch.startDate) { "Harvest date cannot be before batch start date." }
        require(cocoons in 0..batch.totalEggs) { "Cocoons cannot exceed initial larvae count." }
        require(weight > 0f) { "Weight must be greater than 0." }
        val id = harvestDao.insertHarvest(Harvest(batchId = batch.id, harvestDate = date, cocoonsCount = cocoons, weight = weight, quality = quality, notes = notes.trim(), imagePath = imagePath))
        batchRepository.completeBatch(batch.id)
        return id
    }

    suspend fun deleteHarvest(harvest: Harvest) = harvestDao.deleteHarvest(harvest)
}
