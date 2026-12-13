package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.WorkoutDao
import com.fodmapbulk.app.data.local.WorkoutProgressDao
import com.fodmapbulk.app.data.local.WorkoutProgressEntity
import com.fodmapbulk.app.data.local.WorkoutSessionEntity
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateDao
import com.fodmapbulk.app.data.local.WorkoutTemplateEntity
import com.fodmapbulk.app.domain.engine.GzclpProgram
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PreviousPerformance(
    val exerciseName: String,
    val date: String,
    val schemeLabel: String,
    val weightValue: Float,
    val weightUnit: String,
    val amrapReps: Int?,
    val completedCleanly: Boolean
)

data class ExercisePr(
    val exerciseName: String,
    val tier: String,
    val bestWeightKg: Float,
    val bestAmrapReps: Int,
    val estimated1RmKg: Float,
    val date: String
)

class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val templateDao: WorkoutTemplateDao,
    private val progressDao: WorkoutProgressDao
) {

    /** Seeds the four A1/B1/A2/B2 templates exactly once. */
    suspend fun ensureDefaultTemplates() {
        if (templateDao.countTemplates() > 0) return
        val (templates, exercises) = GzclpProgram.defaultTemplates()
        templateDao.upsertTemplates(templates)
        templateDao.upsertExercises(exercises)
    }

    suspend fun saveTemplate(template: WorkoutTemplateEntity) = templateDao.upsertTemplate(template)

    suspend fun saveTemplateExercise(exercise: com.fodmapbulk.app.data.local.WorkoutTemplateExerciseEntity): Long =
        templateDao.upsertExercise(exercise)

    suspend fun deleteTemplateExercise(exerciseId: Long) = templateDao.deleteExercise(exerciseId)

    suspend fun getTemplate(templateId: String): WorkoutTemplateEntity? =
        templateDao.getTemplate(templateId)

    suspend fun getTemplateExercises(templateId: String) = templateDao.getExercises(templateId)

    /**
     * Builds a fresh draft from a stored template, using the current progression
     * prescription (stage + next load) when one exists.
     */
    suspend fun buildDraft(templateId: String): List<WorkoutSetEntity> {
        ensureDefaultTemplates()
        val exercises = templateDao.getExercises(templateId)
        val progress = progressDao.getAll().associateBy { it.exerciseName to it.tier }
        return exercises.mapIndexed { index, exercise ->
            val tier = exercise.tier.uppercase()
            val state = progress[exercise.exerciseName to tier]
            val stage = state?.stage ?: 0
            val scheme = GzclpProgram.schemeFor(tier, stage)
            val weight = state?.weightValue ?: exercise.weightValue
            val unit = state?.weightUnit ?: exercise.weightUnit
            WorkoutSetEntity(
                sessionId = 0,
                exerciseName = exercise.exerciseName,
                tier = tier,
                sets = scheme.sets,
                reps = scheme.reps,
                amrapReps = null,
                weightValue = weight,
                weightUnit = unit,
                rpe = null,
                completedCleanly = true,
                progressionHint = progressionHint(tier, stage),
                orderIndex = index,
                stage = stage
            )
        }
    }

    suspend fun nextTemplateId(): String {
        val last = workoutDao.getAllSessions().firstOrNull()?.templateName
        return GzclpProgram.nextTemplateId(last)
    }

    /** Saves the session, then stores the next prescription for every logged exercise. */
    suspend fun saveSession(
        templateId: String,
        templateTitle: String,
        notes: String?,
        sets: List<WorkoutSetEntity>
    ): Long {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val tonnage = sets.sumOf { it.volumeKg().toDouble() }.toFloat()
        val sessionId = workoutDao.insertSession(
            WorkoutSessionEntity(
                date = today,
                templateName = templateId,
                notes = notes?.trim()?.ifBlank { null } ?: templateTitle,
                totalTonnageKg = tonnage,
                durationMinutes = 0
            )
        )
        workoutDao.insertSets(
            sets.mapIndexed { index, set -> set.copy(id = 0, sessionId = sessionId, orderIndex = index) }
        )

        sets.forEach { set ->
            val step = GzclpProgram.nextStep(
                tier = set.tier,
                stage = set.stage,
                weightValue = set.weightValue,
                weightUnit = set.weightUnit,
                completedCleanly = set.completedCleanly,
                amrapReps = set.amrapReps
            )
            val existing = progressDao.get(set.exerciseName, set.tier.uppercase())
            progressDao.upsert(
                WorkoutProgressEntity(
                    exerciseName = set.exerciseName,
                    tier = set.tier.uppercase(),
                    stage = step.stage,
                    weightValue = step.weightValue,
                    weightUnit = step.weightUnit,
                    amrapBest = maxOf(existing?.amrapBest ?: 0, set.amrapReps ?: 0)
                )
            )
        }
        return sessionId
    }

    /** Latest logged performance per exercise, for the "last time" reference. */
    suspend fun previousPerformances(): Map<String, PreviousPerformance> {
        val sessions = workoutDao.getAllSessions().associateBy { it.id }
        val result = mutableMapOf<String, PreviousPerformance>()
        workoutDao.getAllSets().forEach { set ->
            val session = sessions[set.sessionId] ?: return@forEach
            val current = result[set.exerciseName]
            if (current == null || session.date >= current.date) {
                result[set.exerciseName] = PreviousPerformance(
                    exerciseName = set.exerciseName,
                    date = session.date,
                    schemeLabel = "${set.sets}x${set.reps}${if (set.amrapReps != null) "+" else ""}",
                    weightValue = set.weightValue,
                    weightUnit = set.weightUnit,
                    amrapReps = set.amrapReps,
                    completedCleanly = set.completedCleanly
                )
            }
        }
        return result
    }

    /** Personal records: heaviest load, best AMRAP, and Epley e1RM per exercise. */
    suspend fun computePrs(): List<ExercisePr> {
        val sessions = workoutDao.getAllSessions().associateBy { it.id }
        val best = mutableMapOf<String, ExercisePr>()
        workoutDao.getAllSets().forEach { set ->
            val date = sessions[set.sessionId]?.date.orEmpty()
            val weightKg = set.weightInKg()
            val reps = set.amrapReps ?: set.reps
            val e1rm = if (reps > 0) weightKg * (1f + reps / 30f) else weightKg
            val current = best[set.exerciseName]
            best[set.exerciseName] = ExercisePr(
                exerciseName = set.exerciseName,
                tier = set.tier,
                bestWeightKg = maxOf(current?.bestWeightKg ?: 0f, weightKg),
                bestAmrapReps = maxOf(current?.bestAmrapReps ?: 0, set.amrapReps ?: 0),
                estimated1RmKg = maxOf(current?.estimated1RmKg ?: 0f, e1rm),
                date = if (current == null || date > current.date) date else current.date
            )
        }
        return best.values.sortedByDescending { it.estimated1RmKg }
    }

    fun progressionHint(tier: String, stage: Int): String = when (tier.uppercase()) {
        GzclpProgram.T1 -> "T1 ${GzclpProgram.schemeFor(tier, stage).label}: hit all reps, then +2.5 kg. Miss = next stage."
        GzclpProgram.T2 -> "T2 ${GzclpProgram.schemeFor(tier, stage).label}: hit all sets, then +2.5 kg. Miss twice = reset."
        else -> "T3 3x15+: add load when the last-set AMRAP reaches ${GzclpProgram.T3_AMRAP_TARGET}."
    }
}
