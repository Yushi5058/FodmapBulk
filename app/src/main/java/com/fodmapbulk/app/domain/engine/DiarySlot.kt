package com.fodmapbulk.app.domain.engine

/**
 * Canonical diary slots. Legacy meal names are mapped onto these four slots so
 * older rows keep working without a destructive rewrite.
 */
enum class DiarySlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks");

    companion object {
        val ORDERED: List<DiarySlot> = listOf(BREAKFAST, LUNCH, DINNER, SNACKS)

        fun fromLegacy(raw: String?): DiarySlot {
            val value = raw?.trim().orEmpty()
            return when {
                value.contains("breakfast", ignoreCase = true) -> BREAKFAST
                value.contains("lunch", ignoreCase = true) ||
                    value.contains("mid-day", ignoreCase = true) ||
                    value.contains("midday", ignoreCase = true) -> LUNCH
                value.contains("dinner", ignoreCase = true) ||
                    value.contains("evening", ignoreCase = true) -> DINNER
                else -> SNACKS
            }
        }

        fun normalize(raw: String?): String = fromLegacy(raw).label
    }
}
