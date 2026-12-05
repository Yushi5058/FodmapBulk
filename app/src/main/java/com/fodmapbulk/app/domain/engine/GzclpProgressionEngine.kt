package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.WorkoutSetEntity

data class GzclpProgressionAdvice(
    val nextScheme: String,
    val suggestedWeight: Float,
    val weightUnit: String,
    val message: String
)

object GzclpProgressionEngine {

    fun evaluateSet(set: WorkoutSetEntity): GzclpProgressionAdvice {
        val unit = set.weightUnit
        return when (set.tier.uppercase()) {
            "T1" -> evaluateT1(set.sets, set.reps, set.weightValue, unit, set.completedCleanly)
            "T2" -> evaluateT2(set.sets, set.reps, set.weightValue, unit, set.completedCleanly)
            else -> evaluateT3(set.amrapReps ?: set.reps, set.weightValue, unit)
        }
    }

    private fun evaluateT1(
        sets: Int,
        reps: Int,
        weight: Float,
        unit: String,
        completedCleanly: Boolean
    ): GzclpProgressionAdvice {
        if (completedCleanly) {
            val inc = if (unit.equals("lbs", ignoreCase = true)) 5f else 2.5f
            val scheme = "${sets}x${reps}+"
            return GzclpProgressionAdvice(
                nextScheme = scheme,
                suggestedWeight = weight + inc,
                weightUnit = unit,
                message = "Clean $scheme: +2.5–5 kg next session (${weight + inc} $unit)."
            )
        }
        val nextScheme = when {
            sets == 5 && reps == 3 -> "6x2+"
            sets == 6 && reps == 2 -> "10x1+"
            else -> "5x3+ (Reset @ 85%)"
        }
        val nextWeight = if (nextScheme.startsWith("5x3+")) (weight * 0.85f) else weight
        return GzclpProgressionAdvice(
            nextScheme = nextScheme,
            suggestedWeight = nextWeight,
            weightUnit = unit,
            message = "Missed T1 reps -> transition to $nextScheme at ${"%.1f".format(nextWeight)} $unit."
        )
    }

    private fun evaluateT2(
        sets: Int,
        reps: Int,
        weight: Float,
        unit: String,
        completedCleanly: Boolean
    ): GzclpProgressionAdvice {
        if (completedCleanly) {
            val inc = if (unit.equals("lbs", ignoreCase = true)) 5f else 2.5f
            val scheme = "${sets}x${reps}"
            return GzclpProgressionAdvice(
                nextScheme = scheme,
                suggestedWeight = weight + inc,
                weightUnit = unit,
                message = "Clean $scheme: +2.5 kg next session (${weight + inc} $unit)."
            )
        }
        val nextScheme = when {
            sets == 3 && reps == 10 -> "3x8"
            sets == 3 && reps == 8 -> "3x6"
            else -> "3x10 (Reset)"
        }
        return GzclpProgressionAdvice(
            nextScheme = nextScheme,
            suggestedWeight = weight,
            weightUnit = unit,
            message = "Missed T2 reps -> transition to $nextScheme at $weight $unit."
        )
    }

    private fun evaluateT3(
        amrapReps: Int,
        weight: Float,
        unit: String
    ): GzclpProgressionAdvice {
        return if (amrapReps >= 25) {
            val inc = if (unit.equals("lbs", ignoreCase = true)) 5f else 2.5f
            GzclpProgressionAdvice(
                nextScheme = "3x15+",
                suggestedWeight = weight + inc,
                weightUnit = unit,
                message = "Set 3 AMRAP $amrapReps >= 25! Increase load to ${weight + inc} $unit."
            )
        } else {
            GzclpProgressionAdvice(
                nextScheme = "3x15+",
                suggestedWeight = weight,
                weightUnit = unit,
                message = "Keep $weight $unit until Set 3 AMRAP reaches >= 25 reps (last: $amrapReps)."
            )
        }
    }

    fun deadliftOhpTemplate(): List<WorkoutSetEntity> = listOf(
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Conventional Barbell Deadlift (Double-Overhand + Straps)",
            tier = "T1",
            sets = 5,
            reps = 3,
            amrapReps = 3,
            weightValue = 95f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "+2.5–5 kg next session",
            orderIndex = 0
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Seated Neutral-Grip Dumbbell Shoulder Press",
            tier = "T2",
            sets = 3,
            reps = 10,
            weightValue = 20f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "+2.5 kg next session",
            orderIndex = 1
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Chest-Supported Row Machine (Neutral Grip)",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 18,
            weightValue = 50f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 2
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "V-Grip Lat Pulldown",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 18,
            weightValue = 120f,
            weightUnit = "lbs",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 3
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Dumbbell Hammer Curls (Superset)",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 16,
            weightValue = 14f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Neutral grip — wrist-safe",
            orderIndex = 4
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Triceps Rope Pushdowns (Superset)",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 18,
            weightValue = 42.5f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 5
        )
    )

    fun squatBenchTemplate(): List<WorkoutSetEntity> = listOf(
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Barbell Back Squat",
            tier = "T1",
            sets = 5,
            reps = 3,
            amrapReps = 3,
            weightValue = 80f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "+2.5–5 kg next session",
            orderIndex = 0
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Neutral-Grip Dumbbell Bench Press",
            tier = "T2",
            sets = 3,
            reps = 10,
            weightValue = 22f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "+2.5 kg next session",
            orderIndex = 1
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Neutral-Grip Cable Row",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 16,
            weightValue = 45f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 2
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Seated Leg Curl",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 18,
            weightValue = 40f,
            weightUnit = "kg",
            rpe = 8.0f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 3
        ),
        WorkoutSetEntity(
            sessionId = 0,
            exerciseName = "Rear Delt Fly / Face Pull",
            tier = "T3",
            sets = 3,
            reps = 15,
            amrapReps = 20,
            weightValue = 20f,
            weightUnit = "kg",
            rpe = 7.5f,
            completedCleanly = true,
            progressionHint = "Target >= 25 AMRAP reps",
            orderIndex = 4
        )
    )
}
