package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.ChallengeStateEntity
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.model.FodmapStatusTag

data class FodmapCapItem(
    val key: String,
    val label: String,
    val current: Float,
    val limit: Float,
    val unit: String,
    val status: FodmapRisk,
    val hint: String
)

data class GuardrailSummary(
    val caps: List<FodmapCapItem>,
    val hasWarnings: Boolean,
    val avoidItemsLogged: List<String>,
    val challengeResetWarning: String?
)

object FodmapCapGuardrailEngine {

    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

    fun evaluate(
        meals: List<DayPlanMealEntity>,
        challengeState: ChallengeStateEntity? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): GuardrailSummary {
        var oatsGrams = 0f
        var pbGrams = 0f
        var maxBananaServingGrams = 0f
        var eggsCount = 0f
        var cannedFishCans = 0f

        val avoidItems = mutableListOf<String>()
        var unverifiedDairyOrHighFodmapLogged = false

        for (meal in meals) {
            val norm = meal.foodName.lowercase()
            val tag = FodmapStatusTag.fromString(meal.fodmapStatusTag)
            val isAvoid = meal.risk == FodmapRisk.RED ||
                tag == FodmapStatusTag.HIGH_FODMAP_AVOID ||
                containsAny(norm, "gullon", "bimo", "ben laban", "garlic", "ail", "onion", "oignon", "dates", "datte", "wheat", "ble", "bbq sauce", "cream sauce")

            if (isAvoid) {
                avoidItems.add(meal.foodName)
                unverifiedDairyOrHighFodmapLogged = true
            }

            if (containsAny(norm, "unverified dairy", "milk powder", "lait en poudre", "raibi", "ice cream", "cream")) {
                unverifiedDairyOrHighFodmapLogged = true
            }

            if (containsAny(norm, "oat", "avoine")) {
                oatsGrams += meal.grams.toFloat()
            }
            if (containsAny(norm, "peanut butter", "nutberry", "beurre de cacahuete")) {
                pbGrams += meal.grams.toFloat()
            }
            if (containsAny(norm, "banana", "banane")) {
                if (meal.grams.toFloat() > maxBananaServingGrams) {
                    maxBananaServingGrams = meal.grams.toFloat()
                }
            }
            if (containsAny(norm, "egg", "oeuf")) {
                val estimatedEggs = if (meal.grams in 1..8) {
                    meal.grams.toFloat()
                } else {
                    (meal.grams / 55f).coerceAtLeast(1f)
                }
                eggsCount += estimatedEggs
            }
            if (containsAny(norm, "tuna", "thon", "sardine", "canned fish", "maquereau")) {
                val cans = (meal.grams / 120f).coerceAtLeast(1f)
                cannedFishCans += cans
            }
        }

        val caps = listOf(
            buildCap("oats", "Plain Rolled Oats (dry)", oatsGrams, 30f, "g/day"),
            buildCap("pb", "Peanut Butter (Nutberry)", pbGrams, 32f, "g/day"),
            buildCap("banana", "Firm Yellow-Green Banana", maxBananaServingGrams, 100f, "g/serving"),
            buildCap("eggs", "Whole Eggs", eggsCount, 4f, "eggs/day"),
            buildCap("fish", "Canned Fish (Tuna/Sardines)", cannedFishCans, 1f, "can/day")
        )

        val hasWarnings = caps.any { it.status != FodmapRisk.GREEN } || avoidItems.isNotEmpty()

        val challengeActiveWindow = challengeState != null &&
            challengeState.isActive &&
            challengeState.lastDoseAtMillis > 0L &&
            (nowMillis - challengeState.lastDoseAtMillis) <= TWENTY_FOUR_HOURS_MS

        val challengeResetWarning = if (challengeActiveWindow && unverifiedDairyOrHighFodmapLogged) {
            "Reset / Postpone Test: High-FODMAP or unverified dairy exposure detected during your active 24h ${challengeState?.challengeName} window (${avoidItems.joinToString()})."
        } else {
            challengeState?.resetWarningMessage
        }

        return GuardrailSummary(
            caps = caps,
            hasWarnings = hasWarnings,
            avoidItemsLogged = avoidItems.distinct(),
            challengeResetWarning = challengeResetWarning
        )
    }

    private fun buildCap(
        key: String,
        label: String,
        current: Float,
        limit: Float,
        unit: String
    ): FodmapCapItem {
        val ratio = if (limit > 0f) current / limit else 0f
        val status = when {
            current > limit -> FodmapRisk.RED
            ratio >= 0.8f -> FodmapRisk.AMBER
            else -> FodmapRisk.GREEN
        }
        val hint = when (status) {
            FodmapRisk.RED -> "Exceeded cap (${formatVal(current)} / ${formatVal(limit)} $unit)"
            FodmapRisk.AMBER -> "Approaching cap (${formatVal(current)} / ${formatVal(limit)} $unit)"
            FodmapRisk.GREEN -> "${formatVal(current)} / ${formatVal(limit)} $unit"
        }
        return FodmapCapItem(key, label, current, limit, unit, status, hint)
    }

    private fun formatVal(v: Float): String {
        return if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
