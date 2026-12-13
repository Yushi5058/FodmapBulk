package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.WorkoutTemplateEntity
import com.fodmapbulk.app.data.local.WorkoutTemplateExerciseEntity

data class GzclpScheme(
    val sets: Int,
    val reps: Int,
    val amrapTarget: Int?,
    val label: String
)

data class GzclpStep(
    val stage: Int,
    val weightValue: Float,
    val weightUnit: String,
    val scheme: GzclpScheme,
    val reset: Boolean,
    val message: String
)

/**
 * Stage-based GZCLP progression.
 *
 * T1: 5x3+ -> 6x2+ -> 10x1+ -> (miss) reset 85% back to 5x3+
 * T2: 3x10 -> 3x8 -> 3x6 -> (miss) reset 85% back to 3x10
 * T3: 3x15+, add load once the last-set AMRAP reaches 25 reps
 *
 * A clean session adds load and stays on the same stage. A missed session moves one
 * stage down the ladder; missing the last stage resets the load.
 */
object GzclpProgram {

    const val T1 = "T1"
    const val T2 = "T2"
    const val T3 = "T3"

    val ROTATION = listOf("A1", "B1", "A2", "B2")

    val T1_STAGES = listOf(
        GzclpScheme(sets = 5, reps = 3, amrapTarget = 3, label = "5x3+"),
        GzclpScheme(sets = 6, reps = 2, amrapTarget = 2, label = "6x2+"),
        GzclpScheme(sets = 10, reps = 1, amrapTarget = 1, label = "10x1+")
    )

    val T2_STAGES = listOf(
        GzclpScheme(sets = 3, reps = 10, amrapTarget = null, label = "3x10"),
        GzclpScheme(sets = 3, reps = 8, amrapTarget = null, label = "3x8"),
        GzclpScheme(sets = 3, reps = 6, amrapTarget = null, label = "3x6")
    )

    val T3_SCHEME = GzclpScheme(sets = 3, reps = 15, amrapTarget = 25, label = "3x15+")

    const val T3_AMRAP_TARGET = 25

    fun stagesFor(tier: String): List<GzclpScheme> = when (tier.uppercase()) {
        T1 -> T1_STAGES
        T2 -> T2_STAGES
        else -> listOf(T3_SCHEME)
    }

    fun schemeFor(tier: String, stage: Int): GzclpScheme {
        val stages = stagesFor(tier)
        return stages[stage.coerceIn(0, stages.lastIndex)]
    }

    fun increment(unit: String): Float =
        if (unit.equals("lbs", ignoreCase = true)) 5f else 2.5f

    fun nextStep(
        tier: String,
        stage: Int,
        weightValue: Float,
        weightUnit: String,
        completedCleanly: Boolean,
        amrapReps: Int? = null
    ): GzclpStep {
        val normalizedTier = tier.uppercase()
        val stages = stagesFor(normalizedTier)
        val safeStage = stage.coerceIn(0, stages.lastIndex)
        val unit = weightUnit

        if (normalizedTier == T3) {
            val best = amrapReps ?: 0
            return if (completedCleanly && best >= T3_AMRAP_TARGET) {
                val next = weightValue + increment(unit)
                GzclpStep(
                    stage = 0,
                    weightValue = next,
                    weightUnit = unit,
                    scheme = T3_SCHEME,
                    reset = false,
                    message = "AMRAP $best >= $T3_AMRAP_TARGET: add load to ${format(next)} $unit next time."
                )
            } else {
                GzclpStep(
                    stage = 0,
                    weightValue = weightValue,
                    weightUnit = unit,
                    scheme = T3_SCHEME,
                    reset = false,
                    message = "Stay at ${format(weightValue)} $unit until the last-set AMRAP hits $T3_AMRAP_TARGET (last: $best)."
                )
            }
        }

        if (completedCleanly) {
            val next = weightValue + increment(unit)
            return GzclpStep(
                stage = safeStage,
                weightValue = next,
                weightUnit = unit,
                scheme = stages[safeStage],
                reset = false,
                message = "${stages[safeStage].label} clean: next ${format(next)} $unit."
            )
        }

        return if (safeStage < stages.lastIndex) {
            val nextStage = safeStage + 1
            GzclpStep(
                stage = nextStage,
                weightValue = weightValue,
                weightUnit = unit,
                scheme = stages[nextStage],
                reset = false,
                message = "Missed ${stages[safeStage].label}: move to ${stages[nextStage].label} at ${format(weightValue)} $unit."
            )
        } else {
            val resetWeight = roundToHalf(weightValue * 0.85f)
            GzclpStep(
                stage = 0,
                weightValue = resetWeight,
                weightUnit = unit,
                scheme = stages[0],
                reset = true,
                message = "Missed ${stages.last().label}: reset to ${stages[0].label} at ${format(resetWeight)} $unit (85%)."
            )
        }
    }

    fun nextTemplateId(lastTemplateId: String?): String {
        val normalized = lastTemplateId?.trim()?.uppercase()
        val index = ROTATION.indexOf(normalized)
        if (index < 0) return ROTATION.first()
        return ROTATION[(index + 1) % ROTATION.size]
    }

    private fun roundToHalf(value: Float): Float = Math.round(value * 2f) / 2f

    private fun format(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString() else "%.1f".format(value)

    // ---- Default editable templates -------------------------------------------------

    fun defaultTemplates(): Pair<List<WorkoutTemplateEntity>, List<WorkoutTemplateExerciseEntity>> {
        val templates = listOf(
            WorkoutTemplateEntity(id = "A1", title = "A1 · Squat / Bench", orderIndex = 0),
            WorkoutTemplateEntity(id = "B1", title = "B1 · Deadlift / OHP", orderIndex = 1),
            WorkoutTemplateEntity(id = "A2", title = "A2 · Bench / Squat", orderIndex = 2),
            WorkoutTemplateEntity(id = "B2", title = "B2 · OHP / Deadlift", orderIndex = 3)
        )

        val squat = "Barbell Back Squat"
        val bench = "Neutral-Grip Dumbbell Bench Press"
        val deadlift = "Conventional Barbell Deadlift (Double-Overhand + Straps)"
        val ohp = "Seated Neutral-Grip Dumbbell Shoulder Press"

        val exercises = listOf(
            // A1
            exercise("A1", squat, T1, 5, 3, 3, 80f, 0),
            exercise("A1", bench, T2, 3, 10, null, 22f, 1),
            exercise("A1", "Neutral-Grip Cable Row", T3, 3, 15, 25, 45f, 2),
            exercise("A1", "Seated Leg Curl", T3, 3, 15, 25, 40f, 3),
            exercise("A1", "Rear Delt Fly / Face Pull", T3, 3, 15, 25, 20f, 4),

            // B1
            exercise("B1", deadlift, T1, 5, 3, 3, 95f, 0),
            exercise("B1", ohp, T2, 3, 10, null, 20f, 1),
            exercise("B1", "Chest-Supported Row Machine (Neutral Grip)", T3, 3, 15, 25, 50f, 2),
            exercise("B1", "V-Grip Lat Pulldown", T3, 3, 15, 25, 120f, 3, "lbs"),
            exercise("B1", "Dumbbell Hammer Curls (Superset)", T3, 3, 15, 25, 14f, 4),
            exercise("B1", "Triceps Rope Pushdowns (Superset)", T3, 3, 15, 25, 42.5f, 5),

            // A2
            exercise("A2", bench, T1, 5, 3, 3, 22f, 0),
            exercise("A2", squat, T2, 3, 10, null, 80f, 1),
            exercise("A2", "Neutral-Grip Cable Row", T3, 3, 15, 25, 45f, 2),
            exercise("A2", "Seated Leg Curl", T3, 3, 15, 25, 40f, 3),
            exercise("A2", "Rear Delt Fly / Face Pull", T3, 3, 15, 25, 20f, 4),

            // B2
            exercise("B2", ohp, T1, 5, 3, 3, 20f, 0),
            exercise("B2", deadlift, T2, 3, 10, null, 95f, 1),
            exercise("B2", "Chest-Supported Row Machine (Neutral Grip)", T3, 3, 15, 25, 50f, 2),
            exercise("B2", "V-Grip Lat Pulldown", T3, 3, 15, 25, 120f, 3, "lbs"),
            exercise("B2", "Dumbbell Hammer Curls (Superset)", T3, 3, 15, 25, 14f, 4),
            exercise("B2", "Triceps Rope Pushdowns (Superset)", T3, 3, 15, 25, 42.5f, 5)
        )

        return templates to exercises
    }

    private fun exercise(
        templateId: String,
        name: String,
        tier: String,
        sets: Int,
        reps: Int,
        amrap: Int?,
        weight: Float,
        order: Int,
        unit: String = "kg"
    ) = WorkoutTemplateExerciseEntity(
        templateId = templateId,
        exerciseName = name,
        tier = tier,
        sets = sets,
        reps = reps,
        amrapReps = amrap,
        weightValue = weight,
        weightUnit = unit,
        orderIndex = order
    )
}
