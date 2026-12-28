package com.martin.fitness.domain

import com.martin.fitness.data.local.SupplementItemEntity

enum class SupplementSlot(
    val key: String,
    val displayName: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val defaultEnabled: Boolean,
    val sortIndex: Int
) {
    MORNING("MORNING", "Morning", 7, 0, true, 0),
    LUNCH("LUNCH", "Lunch", 12, 30, true, 1),
    PRE_WORKOUT("PRE_WORKOUT", "Pre-Workout", 16, 0, false, 2),
    POST_WORKOUT("POST_WORKOUT", "Post-Workout", 18, 0, true, 3),
    EVENING("EVENING", "Evening", 19, 30, false, 4),
    NIGHT("NIGHT", "Night", 22, 0, true, 5);

    companion object {
        fun fromKey(key: String): SupplementSlot =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MORNING
    }
}

enum class SupplementSchedule(
    val key: String,
    val displayName: String,
    val shortBadge: String
) {
    DAILY("DAILY", "Daily", "Daily"),
    TRAINING_DAYS("TRAINING_DAYS", "Training Days", "Training days"),
    EVERY_OTHER_DAY("EVERY_OTHER_DAY", "Every Other Day", "Every other day"),
    CUSTOM_DAYS("CUSTOM_DAYS", "Custom Days", "Custom days");

    companion object {
        fun fromKey(key: String): SupplementSchedule =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DAILY
    }
}

enum class SupplementContextTag(
    val key: String,
    val displayName: String
) {
    NONE("", "None"),
    WITH_FOOD("WITH_FOOD", "With food"),
    EMPTY_STOMACH("EMPTY_STOMACH", "Empty stomach"),
    HALF_DOSE_LATE("HALF_DOSE_LATE", "Half dose late");

    companion object {
        fun fromKey(key: String): SupplementContextTag =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NONE
    }
}

object DefaultSupplementSeed {
    fun starterStack(): List<SupplementItemEntity> = listOf(
        SupplementItemEntity(
            name = "Creatine Monohydrate",
            dosage = "5 g",
            slot = SupplementSlot.MORNING.key,
            schedule = SupplementSchedule.DAILY.key,
            contextTag = SupplementContextTag.NONE.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 1
        ),
        SupplementItemEntity(
            name = "Multivitamin",
            dosage = "2 caps",
            slot = SupplementSlot.MORNING.key,
            schedule = SupplementSchedule.DAILY.key,
            contextTag = SupplementContextTag.NONE.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 2
        ),
        SupplementItemEntity(
            name = "Omega-3",
            dosage = "2 softgels",
            slot = SupplementSlot.LUNCH.key,
            schedule = SupplementSchedule.DAILY.key,
            contextTag = SupplementContextTag.WITH_FOOD.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 1
        ),
        SupplementItemEntity(
            name = "Vitamin D3 + K2",
            dosage = "1 cap",
            slot = SupplementSlot.LUNCH.key,
            schedule = SupplementSchedule.DAILY.key,
            contextTag = SupplementContextTag.WITH_FOOD.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 2
        ),
        SupplementItemEntity(
            name = "Pre-Workout",
            dosage = "1 scoop",
            slot = SupplementSlot.PRE_WORKOUT.key,
            schedule = SupplementSchedule.TRAINING_DAYS.key,
            contextTag = SupplementContextTag.HALF_DOSE_LATE.key,
            pauseOnDeload = true,
            notes = "Half scoop or stim-free late afternoon",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 1
        ),
        SupplementItemEntity(
            name = "Protein Shake",
            dosage = "1 scoop",
            slot = SupplementSlot.POST_WORKOUT.key,
            schedule = SupplementSchedule.TRAINING_DAYS.key,
            contextTag = SupplementContextTag.NONE.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 1
        ),
        SupplementItemEntity(
            name = "Ashwagandha KSM-66",
            dosage = "1 cap",
            slot = SupplementSlot.NIGHT.key,
            schedule = SupplementSchedule.DAILY.key,
            contextTag = SupplementContextTag.NONE.key,
            pauseOnDeload = false,
            notes = "",
            servingsRemaining = null,
            lowStockThreshold = 7,
            isEnabled = true,
            sortOrder = 1
        )
    )
}
