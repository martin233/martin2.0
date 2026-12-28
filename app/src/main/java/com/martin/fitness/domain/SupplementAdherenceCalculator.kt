package com.martin.fitness.domain

import com.martin.fitness.data.local.SupplementItemEntity
import java.time.LocalDate

enum class SupplementDueStatus {
    REQUIRED,
    OPTIONAL_REST_DAY,
    PAUSED_DELOAD,
    NOT_SCHEDULED_TODAY,
    DISABLED
}

data class SupplementDayAdherence(
    val date: LocalDate,
    val dayInitial: String,
    val takenRequiredCount: Int,
    val totalRequiredCount: Int,
    val isComplete: Boolean,
    val isToday: Boolean
)

data class SupplementDailySummary(
    val takenRequiredCount: Int,
    val totalRequiredCount: Int,
    val hasUntakenDue: Boolean,
    val isComplete: Boolean,
    val lowStockItems: List<SupplementItemEntity>
)

enum class SupplementTopBarDot {
    NONE,
    BLUE_DUE,
    AMBER_ALERT
}

/**
 * Pure Kotlin supplement scheduling, adherence, 7-day streak, refill, and reminder evaluator.
 */
object SupplementAdherenceCalculator {

    fun parseCustomDays(csv: String): Set<Int> =
        csv.split(",")
            .mapNotNull { it.trim().toIntOrNull()?.takeIf { d -> d in 1..7 } }
            .toSet()

    fun formatCustomDaysCsv(days: Set<Int>): String =
        days.filter { it in 1..7 }.sorted().joinToString(",")

    fun dueStatusOnDate(
        item: SupplementItemEntity,
        date: LocalDate,
        isTrainingDay: Boolean,
        isDeloadWeek: Boolean
    ): SupplementDueStatus {
        if (!item.isEnabled) return SupplementDueStatus.DISABLED
        if (item.pauseOnDeload && isDeloadWeek) return SupplementDueStatus.PAUSED_DELOAD

        return when (SupplementSchedule.fromKey(item.schedule)) {
            SupplementSchedule.DAILY -> SupplementDueStatus.REQUIRED
            SupplementSchedule.TRAINING_DAYS -> {
                if (isTrainingDay) SupplementDueStatus.REQUIRED else SupplementDueStatus.OPTIONAL_REST_DAY
            }
            SupplementSchedule.EVERY_OTHER_DAY -> {
                if (Math.floorMod(date.toEpochDay(), 2L) == 0L) {
                    SupplementDueStatus.REQUIRED
                } else {
                    SupplementDueStatus.NOT_SCHEDULED_TODAY
                }
            }
            SupplementSchedule.CUSTOM_DAYS -> {
                val allowed = parseCustomDays(item.customDaysCsv)
                if (date.dayOfWeek.value in allowed) {
                    SupplementDueStatus.REQUIRED
                } else {
                    SupplementDueStatus.NOT_SCHEDULED_TODAY
                }
            }
        }
    }

    fun isDueOnDate(
        item: SupplementItemEntity,
        date: LocalDate,
        isTrainingDay: Boolean,
        isDeloadWeek: Boolean
    ): Boolean = dueStatusOnDate(item, date, isTrainingDay, isDeloadWeek) == SupplementDueStatus.REQUIRED

    fun isLowStock(item: SupplementItemEntity): Boolean {
        if (!item.isEnabled) return false
        val remaining = item.servingsRemaining ?: return false
        return remaining <= item.lowStockThreshold.coerceAtLeast(0)
    }

    /**
     * Adjusts tracked inventory safely on check/uncheck:
     * - Checking off decrements by 1 (clamped >= 0)
     * - Unchecking restores +1 so accidental taps never skew inventory
     * - Returns null when stock tracking is off (`currentServings == null`)
     */
    fun adjustServingsOnToggle(currentServings: Int?, nowTaken: Boolean): Int? {
        if (currentServings == null) return null
        return if (nowTaken) {
            (currentServings - 1).coerceAtLeast(0)
        } else {
            (currentServings + 1).coerceAtLeast(0)
        }
    }

    fun computeDailySummary(
        items: List<SupplementItemEntity>,
        takenIdsForDate: Set<Long>,
        date: LocalDate,
        isTrainingDay: Boolean,
        isDeloadWeek: Boolean
    ): SupplementDailySummary {
        val required = items.filter { isDueOnDate(it, date, isTrainingDay, isDeloadWeek) }
        val takenRequired = required.count { it.id in takenIdsForDate }
        val totalRequired = required.size
        val lowStock = items.filter { isLowStock(it) }
        return SupplementDailySummary(
            takenRequiredCount = takenRequired,
            totalRequiredCount = totalRequired,
            hasUntakenDue = takenRequired < totalRequired,
            isComplete = totalRequired > 0 && takenRequired >= totalRequired,
            lowStockItems = lowStock
        )
    }

    /**
     * Computes top-bar ambient dot state:
     * - AMBER_ALERT if any enabled tracked supplement is low stock (or overdue untaken)
     * - BLUE_DUE if any due supplement today is still untaken
     * - NONE once today's due stack is 100% taken and stock is healthy
     */
    fun computeTopBarDot(
        summary: SupplementDailySummary,
        hasOverdueUntakenSlot: Boolean = false
    ): SupplementTopBarDot = when {
        summary.lowStockItems.isNotEmpty() || (summary.hasUntakenDue && hasOverdueUntakenSlot) ->
            SupplementTopBarDot.AMBER_ALERT
        summary.hasUntakenDue -> SupplementTopBarDot.BLUE_DUE
        else -> SupplementTopBarDot.NONE
    }

    /**
     * Builds the 7-day rolling adherence strip ending on [today].
     */
    fun computeSevenDayStrip(
        items: List<SupplementItemEntity>,
        takenIdsByDateIso: Map<String, Set<Long>>,
        today: LocalDate,
        trainingDaysOfWeek: Set<Int>,
        isDeloadWeek: Boolean
    ): List<SupplementDayAdherence> {
        return (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val isTraining = d.dayOfWeek.value in trainingDaysOfWeek
            val required = items.filter { isDueOnDate(it, d, isTraining, isDeloadWeek) }
            val takenIds = takenIdsByDateIso[d.toString()].orEmpty()
            val takenReq = required.count { it.id in takenIds }
            val complete = required.isNotEmpty() && takenReq >= required.size
            SupplementDayAdherence(
                date = d,
                dayInitial = dayInitialFor(d.dayOfWeek.value),
                takenRequiredCount = takenReq,
                totalRequiredCount = required.size,
                isComplete = complete,
                isToday = offset == 0
            )
        }
    }

    /**
     * Computes consecutive completed days ending at [today] (or [today - 1] if today is still in
     * progress so morning pills not yet taken never falsely reset an active streak to 0).
     */
    fun computeCurrentStreak(
        items: List<SupplementItemEntity>,
        takenIdsByDateIso: Map<String, Set<Long>>,
        today: LocalDate,
        trainingDaysOfWeek: Set<Int>,
        isDeloadWeek: Boolean,
        maxLookbackDays: Int = 60
    ): Int {
        fun isDayComplete(date: LocalDate): Boolean? {
            val isTraining = date.dayOfWeek.value in trainingDaysOfWeek
            val required = items.filter { isDueOnDate(it, date, isTraining, isDeloadWeek) }
            if (required.isEmpty()) return null // Neutral day (no required supplements)
            val taken = takenIdsByDateIso[date.toString()].orEmpty()
            return required.all { it.id in taken }
        }

        val todayStatus = isDayComplete(today)
        var streak = 0
        var cursor: LocalDate = if (todayStatus == true) {
            streak = 1
            today.minusDays(1)
        } else {
            // Today still in progress (false) or neutral (null): preserve streak up through yesterday
            today.minusDays(1)
        }

        var checked = 0
        while (checked < maxLookbackDays) {
            val status = isDayComplete(cursor)
            if (status == true) {
                streak += 1
            } else if (status == false) {
                break
            }
            // If status == null (0 required items on that day), bridge across without breaking streak
            cursor = cursor.minusDays(1)
            checked += 1
        }
        return streak
    }

    /**
     * Returns untaken due items for [slot] on [date]; an empty list means any reminder for that
     * slot should be silently skipped.
     */
    fun untakenDueItemsForSlot(
        items: List<SupplementItemEntity>,
        takenIdsForDate: Set<Long>,
        slot: SupplementSlot,
        date: LocalDate,
        isTrainingDay: Boolean,
        isDeloadWeek: Boolean
    ): List<SupplementItemEntity> =
        items.filter { item ->
            SupplementSlot.fromKey(item.slot) == slot &&
                isDueOnDate(item, date, isTrainingDay, isDeloadWeek) &&
                item.id !in takenIdsForDate
        }.sortedWith(compareBy<SupplementItemEntity>({ it.sortOrder }, { it.id }))

    fun shouldPostSlotReminder(
        items: List<SupplementItemEntity>,
        takenIdsForDate: Set<Long>,
        slot: SupplementSlot,
        date: LocalDate,
        isTrainingDay: Boolean,
        isDeloadWeek: Boolean
    ): Boolean = untakenDueItemsForSlot(
        items = items,
        takenIdsForDate = takenIdsForDate,
        slot = slot,
        date = date,
        isTrainingDay = isTrainingDay,
        isDeloadWeek = isDeloadWeek
    ).isNotEmpty()

    private fun dayInitialFor(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        else -> "S"
    }
}
