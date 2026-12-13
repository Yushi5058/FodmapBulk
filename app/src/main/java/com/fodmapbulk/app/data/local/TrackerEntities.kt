package com.fodmapbulk.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val mealType: String,
    val foodName: String,
    val grams: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val stackingLoad: Float = 0.5f,
    val risk: FodmapRisk = FodmapRisk.GREEN,
    val fodmapStatusTag: String = "PHASE_1_GREEN",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SavedMealDao {
    @Query("SELECT * FROM saved_meals ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedMealEntity>>

    @Query("SELECT * FROM saved_meals ORDER BY createdAt DESC")
    suspend fun getAll(): List<SavedMealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: SavedMealEntity): Long

    @Delete
    suspend fun delete(meal: SavedMealEntity)
}

@Entity(tableName = "challenge_state")
data class ChallengeStateEntity(
    @PrimaryKey
    val id: Int = 1,
    val isActive: Boolean = false,
    val challengeName: String = "Perly Lactose Step-Up",
    val currentDay: Int = 1, // 1 = 80g, 2 = 160g, 3 = 240-250g
    val startedAtMillis: Long = 0L,
    val lastDoseAtMillis: Long = 0L,
    val lastDoseGrams: Int = 0,
    val resetWarningMessage: String? = null,
    val symptomNotes: String = ""
)

@Dao
interface ChallengeStateDao {
    @Query("SELECT * FROM challenge_state WHERE id = 1 LIMIT 1")
    fun observeState(): Flow<ChallengeStateEntity?>

    @Query("SELECT * FROM challenge_state WHERE id = 1 LIMIT 1")
    suspend fun getState(): ChallengeStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ChallengeStateEntity)
}

@Entity(tableName = "daily_metrics")
data class DailyMetricsEntity(
    @PrimaryKey
    val date: String, // YYYY-MM-DD
    val weightKg: Float? = null,
    val ibsScore: Int = 0, // 0-10
    val leftWristPain: Int = 0, // 0-10 TFCC / Rotational Pain
    val shinSoreness: Int = 0, // 0-10
    val sleepHours: Float? = null,
    val bedtime: String? = null,
    val wakeTime: String? = null,
    val medicationNote: String? = null, // e.g., Kalmacol / Calmagas
    val notes: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface DailyMetricsDao {
    @Query("SELECT * FROM daily_metrics ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyMetricsEntity>>

    @Query("SELECT * FROM daily_metrics ORDER BY date DESC")
    suspend fun getAll(): List<DailyMetricsEntity>

    @Query("SELECT * FROM daily_metrics WHERE date = :date LIMIT 1")
    fun observeForDate(date: String): Flow<DailyMetricsEntity?>

    @Query("SELECT * FROM daily_metrics WHERE date = :date LIMIT 1")
    suspend fun getForDate(date: String): DailyMetricsEntity?

    @Query("SELECT * FROM daily_metrics ORDER BY date DESC LIMIT 1")
    fun observeLatest(): Flow<DailyMetricsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metrics: DailyMetricsEntity)

    @Query("DELETE FROM daily_metrics WHERE date = :date")
    suspend fun delete(date: String)
}

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val templateName: String,
    val notes: String? = null,
    val totalTonnageKg: Float = 0f,
    val durationMinutes: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val tier: String, // "T1", "T2", "T3"
    val sets: Int,
    val reps: Int,
    val amrapReps: Int? = null,
    val weightValue: Float,
    val weightUnit: String = "kg", // "kg" or "lbs"
    val rpe: Float? = null,
    val completedCleanly: Boolean = true,
    val progressionHint: String? = null,
    val orderIndex: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val stage: Int = 0 // GZCLP ladder stage used for this lift
) {
    fun weightInKg(): Float =
        if (weightUnit.equals("lbs", ignoreCase = true)) weightValue * 0.45359237f else weightValue

    fun volumeKg(): Float {
        val totalReps = if (amrapReps != null && sets > 1) {
            (sets - 1) * reps + amrapReps
        } else {
            sets * reps
        }
        return totalReps * weightInKg()
    }
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sessions ORDER BY date DESC, createdAt DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY date DESC, createdAt DESC")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY orderIndex ASC, id ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY orderIndex ASC, id ASC")
    suspend fun getSetsForSession(sessionId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id ASC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY id ASC")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Delete
    suspend fun deleteSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    @Query("SELECT COUNT(*) FROM workout_sessions")
    suspend fun countSessions(): Int
}
