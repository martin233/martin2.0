package com.martin.fitness

import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementDueStatus
import com.martin.fitness.domain.SupplementSchedule
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.SupplementTopBarDot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SupplementAdherenceCalculatorTest {

    private val trainingDays = setOf(1, 2, 3, 5, 6) // Mon/Tue/Wed/Fri/Sat (Thu=4, Sun=7 rest)

    private fun item(
        id: Long,
        name: String,
        slot: SupplementSlot = SupplementSlot.MORNING,
        schedule: SupplementSchedule = SupplementSchedule.DAILY,
        customDaysCsv: String = "",
        pauseOnDeload: Boolean = false,
        servingsRemaining: Int? = null,
        lowStockThreshold: Int = 7,
        isEnabled: Boolean = true
    ) = SupplementItemEntity(
        id = id,
        name = name,
        dosage = "1 cap",
        slot = slot.key,
        schedule = schedule.key,
        customDaysCsv = customDaysCsv,
        pauseOnDeload = pauseOnDeload,
        servingsRemaining = servingsRemaining,
        lowStockThreshold = lowStockThreshold,
        isEnabled = isEnabled
    )

    @Test
    fun dailyFiltering_handlesRestDays_deload_everyOtherDay_customDays_andDisabled() {
        val monday = LocalDate.of(2026, 12, 28) // Monday (dayOfWeek = 1)
        val thursday = LocalDate.of(2026, 12, 31) // Thursday (dayOfWeek = 4, rest day)

        val daily = item(1, "Creatine", schedule = SupplementSchedule.DAILY)
        val preWorkout = item(2, "Pre-Workout", slot = SupplementSlot.PRE_WORKOUT, schedule = SupplementSchedule.TRAINING_DAYS, pauseOnDeload = true)
        val eod = item(3, "Zinc", schedule = SupplementSchedule.EVERY_OTHER_DAY)
        val customMwf = item(4, "Electrolytes", schedule = SupplementSchedule.CUSTOM_DAYS, customDaysCsv = "1,3,5")
        val paused = item(5, "Disabled Item", isEnabled = false)

        // Monday (Training Day, non-deload)
        assertTrue(SupplementAdherenceCalculator.isDueOnDate(daily, monday, isTrainingDay = true, isDeloadWeek = false))
        assertTrue(SupplementAdherenceCalculator.isDueOnDate(preWorkout, monday, isTrainingDay = true, isDeloadWeek = false))
        assertTrue(SupplementAdherenceCalculator.isDueOnDate(customMwf, monday, isTrainingDay = true, isDeloadWeek = false))
        assertFalse(SupplementAdherenceCalculator.isDueOnDate(paused, monday, isTrainingDay = true, isDeloadWeek = false))

        // Thursday (Rest Day): TRAINING_DAYS excluded & marked OPTIONAL_REST_DAY; Mon/Wed/Fri excluded
        assertEquals(
            SupplementDueStatus.OPTIONAL_REST_DAY,
            SupplementAdherenceCalculator.dueStatusOnDate(preWorkout, thursday, isTrainingDay = false, isDeloadWeek = false)
        )
        assertFalse(SupplementAdherenceCalculator.isDueOnDate(preWorkout, thursday, isTrainingDay = false, isDeloadWeek = false))
        assertFalse(SupplementAdherenceCalculator.isDueOnDate(customMwf, thursday, isTrainingDay = false, isDeloadWeek = false))

        // Deload week: pauseOnDeload excluded even on training day
        assertEquals(
            SupplementDueStatus.PAUSED_DELOAD,
            SupplementAdherenceCalculator.dueStatusOnDate(preWorkout, monday, isTrainingDay = true, isDeloadWeek = true)
        )
        assertFalse(SupplementAdherenceCalculator.isDueOnDate(preWorkout, monday, isTrainingDay = true, isDeloadWeek = true))

        // Every Other Day alternates across consecutive days
        val eodMon = SupplementAdherenceCalculator.isDueOnDate(eod, monday, isTrainingDay = true, isDeloadWeek = false)
        val eodTue = SupplementAdherenceCalculator.isDueOnDate(eod, monday.plusDays(1), isTrainingDay = true, isDeloadWeek = false)
        assertTrue(eodMon != eodTue)
    }

    @Test
    fun sevenDayStrip_yesterdayBackfill_andStreakPreservedWhileTodayInProgress() {
        val today = LocalDate.of(2026, 12, 28) // Monday
        val creatine = item(1, "Creatine", schedule = SupplementSchedule.DAILY)
        val stack = listOf(creatine)

        // Completed for the past 3 days (Fri, Sat, Sun), today (Mon) not taken yet
        val logs = mapOf(
            today.minusDays(1).toString() to setOf(1L),
            today.minusDays(2).toString() to setOf(1L),
            today.minusDays(3).toString() to setOf(1L)
        )

        // Morning pills not taken yet -> streak is still 3 (does NOT falsely reset to 0!)
        assertEquals(
            3,
            SupplementAdherenceCalculator.computeCurrentStreak(
                items = stack,
                takenIdsByDateIso = logs,
                today = today,
                trainingDaysOfWeek = trainingDays,
                isDeloadWeek = false
            )
        )

        // Once today is taken -> streak increments to 4
        val withToday = logs + (today.toString() to setOf(1L))
        assertEquals(
            4,
            SupplementAdherenceCalculator.computeCurrentStreak(
                items = stack,
                takenIdsByDateIso = withToday,
                today = today,
                trainingDaysOfWeek = trainingDays,
                isDeloadWeek = false
            )
        )

        // 7-day strip always has 7 entries ending on today
        val strip = SupplementAdherenceCalculator.computeSevenDayStrip(
            items = stack,
            takenIdsByDateIso = withToday,
            today = today,
            trainingDaysOfWeek = trainingDays,
            isDeloadWeek = false
        )
        assertEquals(7, strip.size)
        assertTrue(strip.last().isToday)
        assertTrue(strip.last().isComplete)
        assertFalse(strip.first().isComplete)
    }

    @Test
    fun lowStockDetection_andCheckUncheckServingsMath() {
        val low = item(1, "Creatine", servingsRemaining = 5, lowStockThreshold = 7)
        val ok = item(2, "Omega-3", servingsRemaining = 24, lowStockThreshold = 7)
        val untracked = item(3, "Ashwagandha", servingsRemaining = null, lowStockThreshold = 7)
        val disabledLow = item(4, "Old Pre", servingsRemaining = 2, lowStockThreshold = 7, isEnabled = false)

        assertTrue(SupplementAdherenceCalculator.isLowStock(low))
        assertFalse(SupplementAdherenceCalculator.isLowStock(ok))
        assertFalse(SupplementAdherenceCalculator.isLowStock(untracked))
        assertFalse(SupplementAdherenceCalculator.isLowStock(disabledLow))

        // Decrement / increment safety (clamped >= 0, preserves null)
        assertEquals(4, SupplementAdherenceCalculator.adjustServingsOnToggle(5, nowTaken = true))
        assertEquals(0, SupplementAdherenceCalculator.adjustServingsOnToggle(0, nowTaken = true))
        assertEquals(6, SupplementAdherenceCalculator.adjustServingsOnToggle(5, nowTaken = false))
        assertNull(SupplementAdherenceCalculator.adjustServingsOnToggle(null, nowTaken = true))

        // Top-bar dot turns AMBER when low stock exists even if taken, BLUE when due, NONE when complete & healthy
        val today = LocalDate.of(2026, 12, 28)
        val lowSummary = SupplementAdherenceCalculator.computeDailySummary(
            items = listOf(low),
            takenIdsForDate = setOf(1L),
            date = today,
            isTrainingDay = true,
            isDeloadWeek = false
        )
        assertEquals(SupplementTopBarDot.AMBER_ALERT, SupplementAdherenceCalculator.computeTopBarDot(lowSummary))

        val healthyDue = SupplementAdherenceCalculator.computeDailySummary(
            items = listOf(ok),
            takenIdsForDate = emptySet(),
            date = today,
            isTrainingDay = true,
            isDeloadWeek = false
        )
        assertEquals(SupplementTopBarDot.BLUE_DUE, SupplementAdherenceCalculator.computeTopBarDot(healthyDue))

        val healthyDone = SupplementAdherenceCalculator.computeDailySummary(
            items = listOf(ok),
            takenIdsForDate = setOf(2L),
            date = today,
            isTrainingDay = true,
            isDeloadWeek = false
        )
        assertEquals(SupplementTopBarDot.NONE, SupplementAdherenceCalculator.computeTopBarDot(healthyDone))
    }

    @Test
    fun notificationSkipLogic_skipsWhenSlotAlreadyTakenOrRestDayOnly() {
        val monday = LocalDate.of(2026, 12, 28)
        val thursday = LocalDate.of(2026, 12, 31)
        val creatine = item(1, "Creatine", slot = SupplementSlot.MORNING, schedule = SupplementSchedule.DAILY)
        val shake = item(2, "Protein Shake", slot = SupplementSlot.POST_WORKOUT, schedule = SupplementSchedule.TRAINING_DAYS)
        val items = listOf(creatine, shake)

        // Morning untaken -> posts
        assertTrue(
            SupplementAdherenceCalculator.shouldPostSlotReminder(
                items = items,
                takenIdsForDate = emptySet(),
                slot = SupplementSlot.MORNING,
                date = monday,
                isTrainingDay = true,
                isDeloadWeek = false
            )
        )
        // Morning already taken -> silently skips
        assertFalse(
            SupplementAdherenceCalculator.shouldPostSlotReminder(
                items = items,
                takenIdsForDate = setOf(1L),
                slot = SupplementSlot.MORNING,
                date = monday,
                isTrainingDay = true,
                isDeloadWeek = false
            )
        )
        // Post-workout on Rest Day -> silently skips
        assertFalse(
            SupplementAdherenceCalculator.shouldPostSlotReminder(
                items = items,
                takenIdsForDate = emptySet(),
                slot = SupplementSlot.POST_WORKOUT,
                date = thursday,
                isTrainingDay = false,
                isDeloadWeek = false
            )
        )
    }
}
