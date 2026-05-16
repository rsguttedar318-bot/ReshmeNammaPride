package com.mindmatrix.reshmenamma.domain.usecase

import com.mindmatrix.reshmenamma.data.local.dao.IdealClimateRangeDao
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.IdealClimateRange
import com.mindmatrix.reshmenamma.domain.model.ClimateStatus
import com.mindmatrix.reshmenamma.domain.model.Recommendation
import com.mindmatrix.reshmenamma.domain.model.RecommendationPriority
import kotlin.math.abs

class AnalyzeClimateUseCase {
    operator fun invoke(temp: Float, humidity: Float, range: IdealClimateRange): ClimateStatus {
        val score = (abs(temp - range.idealTemp) * 10f) + (abs(humidity - range.idealHumidity) * 5f)
        return when {
            score <= 20f -> ClimateStatus.SAFE
            score <= 50f -> ClimateStatus.CAUTION
            else -> ClimateStatus.DANGER
        }
    }
}

class CalculateInstarStageUseCase {
    operator fun invoke(dayNumber: Int): Int = when {
        dayNumber <= 5 -> 1
        dayNumber <= 9 -> 2
        dayNumber <= 14 -> 3
        dayNumber <= 20 -> 4
        else -> 5
    }
}

class GetRecommendationUseCase(
    private val idealClimateRangeDao: IdealClimateRangeDao
) {
    suspend operator fun invoke(entry: ClimateEntry, stage: Int): Recommendation {
        val ideal = idealClimateRangeDao.getRangeByStage(stage)
        val status = runCatching { ClimateStatus.valueOf(entry.climateStatus.trim().uppercase()) }.getOrDefault(ClimateStatus.SAFE)
        return when (status) {
            ClimateStatus.SAFE -> Recommendation(
                status = ClimateStatus.SAFE,
                title = "All Good!",
                message = "Conditions are perfect for ${ideal.stageName}.",
                actions = listOf("Maintain current ventilation", "Continue regular feeding schedule", "Next entry in 6-8 hours"),
                priority = RecommendationPriority.LOW
            )
            ClimateStatus.CAUTION -> caution(entry.temperature, entry.humidity, ideal)
            ClimateStatus.DANGER -> danger(entry.temperature, entry.humidity, ideal)
        }
    }

    private fun caution(temp: Float, humidity: Float, ideal: IdealClimateRange): Recommendation {
        val actions = mutableListOf<String>()
        if (temp > ideal.maxTemp) actions += listOf("Open windows and doors for ventilation", "Spray water lightly on floor, not on worms", "Reduce direct sunlight")
        if (temp < ideal.minTemp) actions += listOf("Close some ventilation openings", "Use heating if available")
        if (humidity < ideal.minHumidity) actions += listOf("Spread wet gunny bags", "Spray water in the room")
        if (humidity > ideal.maxHumidity) actions += listOf("Increase ventilation", "Remove wet materials")
        actions += "Check again in 2 hours"
        return Recommendation(ClimateStatus.CAUTION, "Attention Needed", "Conditions are slightly off for ${ideal.stageName}.", actions.distinct(), RecommendationPriority.MEDIUM)
    }

    private fun danger(temp: Float, humidity: Float, ideal: IdealClimateRange): Recommendation {
        val actions = mutableListOf<String>()
        if (temp > ideal.maxTemp + 3f) actions += listOf("IMMEDIATELY open all ventilation", "Spread wet gunny bags around the house", "Use coolers or fans if available")
        if (temp < ideal.minTemp - 3f) actions += listOf("IMMEDIATELY close ventilation", "Use heating lamps or bulbs", "Cover with insulation material")
        if (humidity < ideal.minHumidity - 10f) actions += listOf("Spray water frequently", "Keep wet cloth or gunny bags")
        if (humidity > ideal.maxHumidity + 10f) actions += listOf("Remove damp material", "Run fans to reduce moisture")
        actions += listOf("Monitor every 30 minutes", "Consider contacting an expert")
        return Recommendation(ClimateStatus.DANGER, "IMMEDIATE ACTION REQUIRED!", "Critical conditions detected for ${ideal.stageName}. Your batch is at risk.", actions.distinct(), RecommendationPriority.CRITICAL)
    }
}
