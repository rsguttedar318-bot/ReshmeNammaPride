package com.mindmatrix.reshmenamma.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "batches", indices = [Index(value = ["batchName"], unique = true)])
data class Batch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchName: String,
    val breed: String,
    val startDate: Long,
    val endDate: Long? = null,
    val isActive: Boolean = true,
    val totalEggs: Int,
    val currentStage: Int = 1,
    val notes: String = "",
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "climate_entries",
    foreignKeys = [
        ForeignKey(
            entity = Batch::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId"), Index("timestamp"), Index("climateStatus")]
)
data class ClimateEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val temperature: Float,
    val humidity: Float,
    val timestamp: Long = System.currentTimeMillis(),
    val entryTime: String,
    val climateStatus: String,
    val dayNumber: Int,
    val stage: Int,
    val notes: String = "",
    val imagePath: String? = null
)

@Entity(
    tableName = "harvests",
    foreignKeys = [
        ForeignKey(
            entity = Batch::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["batchId"], unique = true)]
)
data class Harvest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val harvestDate: Long,
    val cocoonsCount: Int,
    val weight: Float,
    val quality: String,
    val notes: String = "",
    val imagePath: String? = null
)

@Entity(tableName = "ideal_climate_ranges")
data class IdealClimateRange(
    @PrimaryKey val stage: Int,
    val minTemp: Float,
    val maxTemp: Float,
    val idealTemp: Float,
    val minHumidity: Float,
    val maxHumidity: Float,
    val idealHumidity: Float,
    val stageName: String,
    val durationDays: Int
)
