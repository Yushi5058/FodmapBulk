package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.ReintroTrialEntity

enum class ReintroVerdict(val storageValue: String, val label: String) {
    PENDING("PENDING", "Pending"),
    PASS("PASS", "Pass"),
    FAIL("FAIL", "Fail"),
    INCONCLUSIVE("INCONCLUSIVE", "Inconclusive");

    companion object {
        fun fromStorage(value: String?): ReintroVerdict =
            entries.firstOrNull { it.storageValue == value?.uppercase() } ?: PENDING
    }
}

data class ReintroDay(
    val day: Int,
    val doseGrams: Int,
    val score: Int?
)

data class ReintroProgress(
    val trialId: Long,
    val triggerName: String,
    val fodmapGroup: String,
    val days: List<ReintroDay>,
    val verdict: ReintroVerdict,
    val nextDay: Int?,
    val completedDays: Int
)

/**
 * Pure reintroduction rules.
 *
 * Each of the three doses is scored 0-10 the following day:
 *   0-3  tolerated          -> contributes to PASS
 *   4-6  mild reaction      -> INCONCLUSIVE, retest before deciding
 *   7-10 clear reaction     -> FAIL immediately
 *
 * A trial is only PASS/FAIL once all three days are scored.
 */
object ReintroProgram {

    const val MIN_SCORE = 0
    const val MAX_SCORE = 10
    const val TOLERATED_MAX = 3
    const val REACTION_MIN = 7

    val DEFAULT_DOSES = listOf(5, 15, 40)

    val GROUPS = listOf(
        "Fructans",
        "GOS",
        "Lactose",
        "Fructose",
        "Polyols (Sorbitol)",
        "Polyols (Mannitol)",
        "Other"
    )

    fun verdictFor(day1: Int?, day2: Int?, day3: Int?): ReintroVerdict {
        val scores = listOf(day1, day2, day3)
        if (scores.any { score -> score != null && score >= REACTION_MIN }) return ReintroVerdict.FAIL
        if (scores.any { it == null }) return ReintroVerdict.PENDING
        return if (scores.filterNotNull().all { it <= TOLERATED_MAX }) {
            ReintroVerdict.PASS
        } else {
            ReintroVerdict.INCONCLUSIVE
        }
    }

    fun nextUnscoredDay(day1: Int?, day2: Int?, day3: Int?): Int? {
        if (day1 == null) return 1
        if (day2 == null) return 2
        if (day3 == null) return 3
        return null
    }

    fun dayDose(trial: ReintroTrialEntity, day: Int): Int = when (day) {
        1 -> trial.day1DoseGrams
        2 -> trial.day2DoseGrams
        else -> trial.day3DoseGrams
    }

    fun dayScore(trial: ReintroTrialEntity, day: Int): Int? = when (day) {
        1 -> trial.day1Score
        2 -> trial.day2Score
        else -> trial.day3Score
    }

    fun withScore(trial: ReintroTrialEntity, day: Int, score: Int?): ReintroTrialEntity {
        val clamped = score?.coerceIn(MIN_SCORE, MAX_SCORE)
        val updated = when (day) {
            1 -> trial.copy(day1Score = clamped)
            2 -> trial.copy(day2Score = clamped)
            else -> trial.copy(day3Score = clamped)
        }
        val verdict = verdictFor(updated.day1Score, updated.day2Score, updated.day3Score)
        return updated.copy(
            verdict = verdict.storageValue,
            completedAt = if (verdict == ReintroVerdict.PENDING) null else System.currentTimeMillis()
        )
    }

    fun progress(trial: ReintroTrialEntity): ReintroProgress {
        val scores = listOf(trial.day1Score, trial.day2Score, trial.day3Score)
        return ReintroProgress(
            trialId = trial.id,
            triggerName = trial.triggerName,
            fodmapGroup = trial.fodmapGroup,
            days = listOf(
                ReintroDay(1, trial.day1DoseGrams, trial.day1Score),
                ReintroDay(2, trial.day2DoseGrams, trial.day2Score),
                ReintroDay(3, trial.day3DoseGrams, trial.day3Score)
            ),
            verdict = ReintroVerdict.fromStorage(trial.verdict),
            nextDay = nextUnscoredDay(trial.day1Score, trial.day2Score, trial.day3Score),
            completedDays = scores.count { it != null }
        )
    }

    /** Suggests the next dose step from the previous day's portion. */
    fun suggestNextDose(previousDoseGrams: Int): Int =
        (previousDoseGrams * 2).coerceIn(1, 500)

    fun validateDoses(day1: Int, day2: Int, day3: Int): String? = when {
        day1 <= 0 || day2 <= 0 || day3 <= 0 -> "Doses must be greater than zero."
        day2 < day1 || day3 < day2 -> "Doses should increase from day 1 to day 3."
        day3 > 500 -> "Day 3 dose looks unrealistic; keep it under 500 g."
        else -> null
    }
}
