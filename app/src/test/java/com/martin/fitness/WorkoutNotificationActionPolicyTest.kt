package com.martin.fitness

import com.martin.fitness.domain.SlotNotificationAction
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.domain.WorkoutNotificationActionPolicy
import com.martin.fitness.domain.WorkoutSessionPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutNotificationActionPolicyTest {

    @Test
    fun preWorkout_whenNoWorkoutActive_showsStartWorkoutTakeAllSnooze() {
        val idle = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.PRE_WORKOUT,
            workoutPhase = WorkoutSessionPhase.IDLE
        )
        assertEquals(
            listOf(
                SlotNotificationAction.START_WORKOUT,
                SlotNotificationAction.TAKE_ALL,
                SlotNotificationAction.SNOOZE_30M
            ),
            idle
        )

        val completed = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.PRE_WORKOUT,
            workoutPhase = WorkoutSessionPhase.COMPLETED
        )
        assertEquals(idle, completed)
    }

    @Test
    fun preWorkout_whenWorkoutActive_replacesStartWorkoutWithOpen() {
        val active = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.PRE_WORKOUT,
            workoutPhase = WorkoutSessionPhase.ACTIVE
        )
        assertEquals(
            listOf(
                SlotNotificationAction.OPEN_WORKOUT,
                SlotNotificationAction.TAKE_ALL,
                SlotNotificationAction.SNOOZE_30M
            ),
            active
        )
        assertFalse(active.contains(SlotNotificationAction.START_WORKOUT))
    }

    @Test
    fun postWorkout_whenWorkoutActive_showsFinishWorkoutTakeAllDismiss() {
        val active = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.POST_WORKOUT,
            workoutPhase = WorkoutSessionPhase.ACTIVE
        )
        assertEquals(
            listOf(
                SlotNotificationAction.FINISH_WORKOUT,
                SlotNotificationAction.TAKE_ALL,
                SlotNotificationAction.DISMISS
            ),
            active
        )
    }

    @Test
    fun postWorkout_whenCompletedOrNotStarted_omitsFinishWorkout() {
        val completed = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.POST_WORKOUT,
            workoutPhase = WorkoutSessionPhase.COMPLETED
        )
        assertEquals(
            listOf(
                SlotNotificationAction.TAKE_ALL,
                SlotNotificationAction.SNOOZE_30M
            ),
            completed
        )
        assertFalse(completed.contains(SlotNotificationAction.FINISH_WORKOUT))

        val idle = WorkoutNotificationActionPolicy.resolveActions(
            slot = SupplementSlot.POST_WORKOUT,
            workoutPhase = WorkoutSessionPhase.IDLE
        )
        assertEquals(completed, idle)
    }

    @Test
    fun nonWorkoutSlots_keepDefaultStackActionsAcrossAllPhases() {
        val nonWorkoutSlots = SupplementSlot.entries.filter {
            it != SupplementSlot.PRE_WORKOUT && it != SupplementSlot.POST_WORKOUT
        }
        nonWorkoutSlots.forEach { slot ->
            WorkoutSessionPhase.entries.forEach { phase ->
                assertEquals(
                    listOf(SlotNotificationAction.TAKE_ALL, SlotNotificationAction.SNOOZE_30M),
                    WorkoutNotificationActionPolicy.resolveActions(slot, phase)
                )
            }
        }
    }

    @Test
    fun allSlotAndPhaseCombinations_neverExceedAndroidThreeActionLimit() {
        SupplementSlot.entries.forEach { slot ->
            WorkoutSessionPhase.entries.forEach { phase ->
                val actions = WorkoutNotificationActionPolicy.resolveActions(slot, phase)
                assertTrue(
                    "Slot $slot in phase $phase exceeded 3 actions: $actions",
                    actions.size <= WorkoutNotificationActionPolicy.MAX_ANDROID_NOTIFICATION_ACTIONS
                )
                assertEquals(
                    "Duplicate actions in $slot/$phase: $actions",
                    actions.size,
                    actions.distinct().size
                )
            }
        }
    }
}
