package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "analysis_sessions")
data class AnalysisSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientResearchId: String,
    val sessionTitle: String,
    val channelName: String,
    val createdAtMillis: Long,
    val durationSec: Double,
    val windowsAnalyzed: Int,
    val rawDetectionsCount: Int,
    val postProcessedEventsCount: Int,
    val peakSeizureProb: Float,
    val falseAlarmRatePerHour: Float,
    val modelMode: String,
    val hasGroundTruth: Boolean,
    val sensitivity: Float?,
    val specificity: Float?,
    val f1Score: Float?,
    val summaryCsvText: String
)

@Dao
interface AnalysisSessionDao {
    @Query("SELECT * FROM analysis_sessions ORDER BY createdAtMillis DESC")
    fun observeAllSessions(): Flow<List<AnalysisSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AnalysisSessionEntity): Long

    @Query("DELETE FROM analysis_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("SELECT COUNT(*) FROM analysis_sessions")
    suspend fun countSessions(): Int
}

@Database(entities = [AnalysisSessionEntity::class], version = 1, exportSchema = false)
abstract class NeoGuardDatabase : RoomDatabase() {
    abstract fun analysisSessionDao(): AnalysisSessionDao

    companion object {
        @Volatile
        private var INSTANCE: NeoGuardDatabase? = null

        fun getInstance(context: Context): NeoGuardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeoGuardDatabase::class.java,
                    "neoguard_eeg.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
