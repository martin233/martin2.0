package com.martin.fitness.domain

enum class SlotNotificationAction {
    START_WORKOUT,
    OPEN_WORKOUT,
    FINISH_WORKOUT,
    TAKE_ALL,
    SNOOZE_30M,
    DISMISS
}

/**
 * Pure Kotlin policy resolving ordered notification action buttons (strictly capped at Android's
 * 3-action limit) for supplement/workout time-slot notifications based on live Room session phase.
 */
object WorkoutNotificationActionPolicy {

    const val MAX_ANDROID_NOTIFICATION_ACTIONS = 3

    fun resolveActions(
        slot: SupplementSlot,
        workoutPhase: WorkoutSessionPhase
    ): List<SlotNotificationAction> {
        val actions = when (slot) {
            SupplementSlot.PRE_WORKOUT -> when (workoutPhase) {
                WorkoutSessionPhase.ACTIVE -> listOf(
                    SlotNotificationAction.OPEN_WORKOUT,
                    SlotNotificationAction.TAKE_ALL,
                    SlotNotificationAction.SNOOZE_30M
                )
                WorkoutSessionPhase.IDLE,
                WorkoutSessionPhase.COMPLETED -> listOf(
                    SlotNotificationAction.START_WORKOUT,
                    SlotNotificationAction.TAKE_ALL,
                    SlotNotificationAction.SNOOZE_30M
                )
            }

            SupplementSlot.POST_WORKOUT -> when (workoutPhase) {
                WorkoutSessionPhase.ACTIVE -> listOf(
                    SlotNotificationAction.FINISH_WORKOUT,
                    SlotNotificationAction.TAKE_ALL,
                    SlotNotificationAction.DISMISS
                )
                WorkoutSessionPhase.IDLE,
                WorkoutSessionPhase.COMPLETED -> listOf(
                    SlotNotificationAction.TAKE_ALL,
                    SlotNotificationAction.SNOOZE_30M
                )
            }

            else -> listOf(
                SlotNotificationAction.TAKE_ALL,
                SlotNotificationAction.SNOOZE_30M
            )
        }
        return actions.take(MAX_ANDROID_NOTIFICATION_ACTIONS)
    }
}
