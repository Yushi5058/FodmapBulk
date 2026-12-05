package com.fodmapbulk.app.domain.model

enum class FodmapStatusTag(val label: String) {
    PHASE_1_GREEN("Phase 1 Green"),
    CAPPED_GREEN("Capped Green"),
    LACTOSE_CHALLENGE("Lactose Challenge"),
    HIGH_FODMAP_AVOID("High-FODMAP / Avoid");

    companion object {
        fun fromString(raw: String?): FodmapStatusTag {
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: PHASE_1_GREEN
        }
    }
}
