package com.mindmatrix.reshmenamma.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import com.mindmatrix.reshmenamma.data.local.entities.IdealClimateRange
import com.mindmatrix.reshmenamma.data.repository.BatchRepository
import com.mindmatrix.reshmenamma.data.repository.ClimateRepository
import com.mindmatrix.reshmenamma.data.repository.HarvestRepository
import com.mindmatrix.reshmenamma.domain.model.DashboardSummary
import com.mindmatrix.reshmenamma.domain.model.EntryTime
import com.mindmatrix.reshmenamma.domain.model.Recommendation
import com.mindmatrix.reshmenamma.domain.usecase.CalculateInstarStageUseCase
import com.mindmatrix.reshmenamma.domain.usecase.GetRecommendationUseCase
import com.mindmatrix.reshmenamma.utils.DateUtils
import com.mindmatrix.reshmenamma.utils.ExportHelper
import com.mindmatrix.reshmenamma.utils.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiMessage(val text: String, val filePath: String? = null)

data class EntryDraft(
    val entryTime: EntryTime = EntryTime.MORNING,
    val temperature: Float = 24f,
    val humidity: Float = 75f,
    val notes: String = "",
    val imagePath: String? = null
)

data class AnalysisResult(
    val entry: ClimateEntry,
    val recommendation: Recommendation,
    val range: IdealClimateRange
)

data class AppUiState(
    val selectedBatchId: Long? = null,
    val filter: String = "ALL",
    val search: String = "",
    val message: UiMessage? = null,
    val entryDraft: EntryDraft = EntryDraft(),
    val lastAnalysis: AnalysisResult? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SericultureViewModel @Inject constructor(
    private val batchRepository: BatchRepository,
    private val climateRepository: ClimateRepository,
    private val harvestRepository: HarvestRepository,
    private val calculateStage: CalculateInstarStageUseCase,
    private val recommendationUseCase: GetRecommendationUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState

    val batches = batchRepository.allBatches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeBatch = batchRepository.activeBatch.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val selectedBatch = _uiState.flatMapLatest { state ->
        state.selectedBatchId?.let { batchRepository.observeBatch(it) } ?: batchRepository.activeBatch
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val entries = selectedBatch.flatMapLatest { batch ->
        batch?.let { climateRepository.getEntriesByBatch(it.id) } ?: flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val harvest = selectedBatch.flatMapLatest { batch ->
        batch?.let { harvestRepository.observeHarvest(it.id) } ?: flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val ranges = climateRepository.ranges().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val summary = entries.combine(selectedBatch) { list, _ ->
        val count = list.size
        DashboardSummary(
            entriesLogged = count,
            avgTemp = if (count == 0) 0f else list.map { it.temperature }.average().toFloat(),
            avgHumidity = if (count == 0) 0f else list.map { it.humidity }.average().toFloat(),
            safeEntries = list.count { it.climateStatus == "SAFE" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    fun selectBatch(id: Long?) = _uiState.update { it.copy(selectedBatchId = id) }
    fun setFilter(value: String) = _uiState.update { it.copy(filter = value) }
    fun setSearch(value: String) = _uiState.update { it.copy(search = value) }
    fun clearMessage() = _uiState.update { it.copy(message = null) }
    fun setEntryTime(value: EntryTime) = _uiState.update { it.copy(entryDraft = it.entryDraft.copy(entryTime = value)) }
    fun setTemperature(value: Float) = _uiState.update { it.copy(entryDraft = it.entryDraft.copy(temperature = (value * 2f).toInt() / 2f)) }
    fun setHumidity(value: Float) = _uiState.update { it.copy(entryDraft = it.entryDraft.copy(humidity = value.toInt().toFloat())) }
    fun setEntryNotes(value: String) = _uiState.update { it.copy(entryDraft = it.entryDraft.copy(notes = value.take(150))) }
    fun setEntryImage(path: String?) = _uiState.update { it.copy(entryDraft = it.entryDraft.copy(imagePath = path)) }

    fun createBatch(name: String, breed: String, startDate: Long, eggs: String, stage: Int, notes: String, imagePath: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                require(name.trim().length in 3..30) { "Batch name must be 3-30 characters." }
                require(!batchRepository.isNameTaken(name)) { "Batch name already exists." }
                require(startDate <= System.currentTimeMillis()) { "Start date cannot be in the future." }
                val count = eggs.toIntOrNull() ?: error("Enter a valid eggs/larvae count.")
                require(count in 100..100000) { "Eggs/larvae count must be 100-100000." }
                val id = batchRepository.createBatch(name, breed, startDate, count, stage, notes, imagePath)
                _uiState.update { it.copy(selectedBatchId = id, message = UiMessage("Batch created.")) }
            }.onSuccess { onDone() }.onFailure { showError(it) }
        }
    }

    fun updateBatchImage(batch: Batch, imagePath: String?) {
        viewModelScope.launch { batchRepository.updateBatch(batch.copy(imagePath = imagePath)) }
    }

    fun saveClimate(context: Context, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val batch = selectedBatch.value ?: error("Create a batch first.")
                val day = DateUtils.dayNumber(batch.startDate)
                val newStage = calculateStage(day)
                if (newStage != batch.currentStage) {
                    batchRepository.updateStage(batch.id, newStage)
                    _uiState.update { it.copy(message = UiMessage("${batch.batchName} moved to Instar $newStage.")) }
                }
                val draft = _uiState.value.entryDraft
                val entry = climateRepository.addClimateEntry(batch.id, draft.temperature, draft.humidity, draft.entryTime.label, day, newStage, draft.notes, draft.imagePath)
                val recommendation = recommendationUseCase(entry, newStage)
                val range = climateRepository.getRange(newStage)
                if (entry.climateStatus == "DANGER") NotificationHelper.showCritical(context, batch)
                _uiState.update { it.copy(entryDraft = EntryDraft(), lastAnalysis = AnalysisResult(entry, recommendation, range)) }
            }.onSuccess { onDone() }.onFailure { showError(it) }
        }
    }

    fun deleteEntry(entry: ClimateEntry) {
        viewModelScope.launch { climateRepository.deleteEntry(entry) }
    }

    fun deleteBatch(batch: Batch, onDone: () -> Unit) {
        viewModelScope.launch {
            batchRepository.deleteBatch(batch)
            _uiState.update { it.copy(selectedBatchId = null, message = UiMessage("Batch deleted.")) }
            onDone()
        }
    }

    fun saveHarvest(batch: Batch, date: Long, cocoons: String, weight: String, quality: String, notes: String, imagePath: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                harvestRepository.saveHarvest(batch, date, cocoons.toIntOrNull() ?: error("Enter cocoon count."), weight.toFloatOrNull() ?: error("Enter weight."), quality, notes, imagePath)
                _uiState.update { it.copy(message = UiMessage("Harvest recorded.")) }
            }.onSuccess { onDone() }.onFailure { showError(it) }
        }
    }

    fun deleteHarvest(harvest: Harvest) {
        viewModelScope.launch { harvestRepository.deleteHarvest(harvest) }
    }

    fun exportCsv(context: Context) {
        val batch = selectedBatch.value ?: return showText("No batch selected.")
        val file = ExportHelper.exportToCsv(context, batch, entries.value)
        _uiState.update { it.copy(message = UiMessage("CSV exported: ${file.name}", file.absolutePath)) }
    }

    fun exportPdf(context: Context) {
        val batch = selectedBatch.value ?: return showText("No batch selected.")
        val file = ExportHelper.exportToPdf(context, batch, entries.value, harvest.value)
        _uiState.update { it.copy(message = UiMessage("PDF exported: ${file.name}", file.absolutePath)) }
    }

    fun clearOldRecords(months: Int) {
        viewModelScope.launch {
            val cutoff = System.currentTimeMillis() - months * 30L * 24L * 60L * 60L * 1000L
            climateRepository.deleteOldEntries(cutoff)
            showText("Old climate entries cleared.")
        }
    }

    private fun showError(error: Throwable) = showText(error.message ?: "Something went wrong.")
    private fun showText(text: String) = _uiState.update { it.copy(message = UiMessage(text)) }
}
