package com.mindmatrix.reshmenamma.domain.model

enum class ClimateStatus { SAFE, CAUTION, DANGER }

enum class RecommendationPriority { LOW, MEDIUM, HIGH, CRITICAL }

enum class EntryTime(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening")
}

data class InstarStage(
    val stage: Int,
    val name: String,
    val dayRange: IntRange,
    val minTemp: Float,
    val maxTemp: Float,
    val idealTemp: Float,
    val minHumidity: Float,
    val maxHumidity: Float,
    val idealHumidity: Float
)

data class Recommendation(
    val status: ClimateStatus,
    val title: String,
    val message: String,
    val actions: List<String>,
    val priority: RecommendationPriority
)

data class DashboardSummary(
    val entriesLogged: Int = 0,
    val avgTemp: Float = 0f,
    val avgHumidity: Float = 0f,
    val safeEntries: Int = 0
)
