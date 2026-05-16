package com.mindmatrix.reshmenamma.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mindmatrix.reshmenamma.data.local.dao.BatchDao
import com.mindmatrix.reshmenamma.data.local.dao.ClimateEntryDao
import com.mindmatrix.reshmenamma.data.local.dao.HarvestDao
import com.mindmatrix.reshmenamma.data.local.dao.IdealClimateRangeDao
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import com.mindmatrix.reshmenamma.data.local.entities.IdealClimateRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Batch::class, ClimateEntry::class, Harvest::class, IdealClimateRange::class],
    version = 1,
    exportSchema = false
)
abstract class SericultureDatabase : RoomDatabase() {
    abstract fun batchDao(): BatchDao
    abstract fun climateEntryDao(): ClimateEntryDao
    abstract fun harvestDao(): HarvestDao
    abstract fun idealClimateRangeDao(): IdealClimateRangeDao

    companion object {
        @Volatile private var INSTANCE: SericultureDatabase? = null

        fun getDatabase(context: Context): SericultureDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    SericultureDatabase::class.java,
                    "sericulture_database"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                // Avoid recursive getDatabase() while the DB is being created.
                                INSTANCE?.idealClimateRangeDao()?.insertAll(defaultRanges())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                CoroutineScope(Dispatchers.IO).launch {
                    instance.idealClimateRangeDao().insertAll(defaultRanges())
                }
                instance
            }
        }

        fun defaultRanges() = listOf(
            IdealClimateRange(1, 26f, 28f, 27f, 80f, 85f, 82.5f, "Instar 1", 5),
            IdealClimateRange(2, 25f, 27f, 26f, 75f, 80f, 77.5f, "Instar 2", 4),
            IdealClimateRange(3, 24f, 26f, 25f, 70f, 80f, 75f, "Instar 3", 5),
            IdealClimateRange(4, 24f, 25f, 24.5f, 70f, 75f, 72.5f, "Instar 4", 6),
            IdealClimateRange(5, 23f, 25f, 24f, 65f, 70f, 67.5f, "Instar 5", 5)
        )
    }
}
