package com.mindmatrix.reshmenamma.di

import android.content.Context
import com.mindmatrix.reshmenamma.data.local.database.SericultureDatabase
import com.mindmatrix.reshmenamma.data.repository.BatchRepository
import com.mindmatrix.reshmenamma.data.repository.ClimateRepository
import com.mindmatrix.reshmenamma.data.repository.HarvestRepository
import com.mindmatrix.reshmenamma.domain.usecase.AnalyzeClimateUseCase
import com.mindmatrix.reshmenamma.domain.usecase.CalculateInstarStageUseCase
import com.mindmatrix.reshmenamma.domain.usecase.GetRecommendationUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton fun db(@ApplicationContext context: Context): SericultureDatabase = SericultureDatabase.getDatabase(context)
    @Provides fun batchDao(db: SericultureDatabase) = db.batchDao()
    @Provides fun climateDao(db: SericultureDatabase) = db.climateEntryDao()
    @Provides fun harvestDao(db: SericultureDatabase) = db.harvestDao()
    @Provides fun rangeDao(db: SericultureDatabase) = db.idealClimateRangeDao()
    @Provides fun analyzeClimate() = AnalyzeClimateUseCase()
    @Provides fun calculateStage() = CalculateInstarStageUseCase()
    @Provides fun recommendations(db: SericultureDatabase) = GetRecommendationUseCase(db.idealClimateRangeDao())
    @Provides @Singleton fun batchRepository(db: SericultureDatabase) = BatchRepository(db.batchDao())
    @Provides @Singleton fun climateRepository(db: SericultureDatabase, analyze: AnalyzeClimateUseCase) = ClimateRepository(db.climateEntryDao(), db.idealClimateRangeDao(), analyze)
    @Provides @Singleton fun harvestRepository(db: SericultureDatabase, batchRepository: BatchRepository) = HarvestRepository(db.harvestDao(), batchRepository)
}
