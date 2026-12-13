package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Editable GZCLP templates. The four built-ins are A1, B1, A2, B2; users can rename
 * them and add/remove exercises without losing logged history.
 */
@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val orderIndex: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workout_template_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateId")]
)
data class WorkoutTemplateExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val templateId: String,
    val exerciseName: String,
    val tier: String,
    val sets: Int,
    val reps: Int,
    val amrapReps: Int? = null,
    val weightValue: Float,
    val weightUnit: String = "kg",
    val orderIndex: Int = 0
)

/**
 * Prescription state per exercise+tier. [stage] indexes the GZCLP scheme ladder and
 * [weightValue] is the load for the *next* session.
 */
@Entity(tableName = "workout_progress", primaryKeys = ["exerciseName", "tier"])
data class WorkoutProgressEntity(
    val exerciseName: String,
    val tier: String,
    val stage: Int = 0,
    val weightValue: Float,
    val weightUnit: String = "kg",
    val amrapBest: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface WorkoutTemplateDao {
    @Query("SELECT * FROM workout_templates ORDER BY orderIndex ASC")
    fun observeTemplates(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates ORDER BY orderIndex ASC")
    suspend fun getTemplates(): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM workout_templates WHERE id = :templateId LIMIT 1")
    suspend fun getTemplate(templateId: String): WorkoutTemplateEntity?

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex ASC, id ASC")
    fun observeExercises(templateId: String): Flow<List<WorkoutTemplateExerciseEntity>>

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex ASC, id ASC")
    suspend fun getExercises(templateId: String): List<WorkoutTemplateExerciseEntity>

    @Query("SELECT COUNT(*) FROM workout_templates")
    suspend fun countTemplates(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: WorkoutTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplates(templates: List<WorkoutTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(exercise: WorkoutTemplateExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(exercises: List<WorkoutTemplateExerciseEntity>)

    @Query("DELETE FROM workout_template_exercises WHERE id = :id")
    suspend fun deleteExercise(id: Long)
}

@Dao
interface WorkoutProgressDao {
    @Query("SELECT * FROM workout_progress")
    fun observeAll(): Flow<List<WorkoutProgressEntity>>

    @Query("SELECT * FROM workout_progress")
    suspend fun getAll(): List<WorkoutProgressEntity>

    @Query("SELECT * FROM workout_progress WHERE exerciseName = :exerciseName AND tier = :tier LIMIT 1")
    suspend fun get(exerciseName: String, tier: String): WorkoutProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: WorkoutProgressEntity)
}
