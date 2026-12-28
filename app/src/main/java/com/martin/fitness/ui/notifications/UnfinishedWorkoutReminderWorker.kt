package com.martin.fitness.ui.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import com.martin.fitness.ui.timer.RestTimerController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkoutReminderEntryPoint {
    fun fitnessRepository(): FitnessRepository
    fun notificationPreferences(): NotificationPreferences
    fun restTimerController(): RestTimerController
    fun reminderScheduler(): UnfinishedWorkoutReminderScheduler
}

class UnfinishedWorkoutReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkoutReminderEntryPoint::class.java
        )
        val repository = entryPoint.fitnessRepository()
        val preferences = entryPoint.notificationPreferences()
        val restTimerController = entryPoint.restTimerController()
        val scheduler = entryPoint.reminderScheduler()

        val settings = preferences.notificationSettingsFlow.first()
        if (!settings.unfinishedWorkoutReminderEnabled) {
            return Result.success()
        }

        val active = repository.findActiveWorkoutReminderContext() ?: return Result.success()
        val nowMs = System.currentTimeMillis()
        val restState = restTimerController.state.value
        // Only suppress for an actively ticking rest timer so a forgotten paused timer never blocks reminders
        val isRestTimerActivelyTicking = restState.isActive && !restState.isPaused && !restState.finishedAlert

        val shouldTrigger = UnfinishedWorkoutReminderCalculator.shouldTriggerReminder(
            sessionStartedAtMs = active.session.startedAtEpochMs,
            sessionCompletedAtMs = active.session.completedAtEpochMs,
            lastSetLoggedEpochMs = settings.lastSetLoggedEpochMs,
            reminderAnchorEpochMs = settings.reminderAnchorEpochMs,
            nowMs = nowMs,
            timeoutMinutes = settings.unfinishedWorkoutTimeoutMinutes,
            isRestTimerActivelyTicking = isRestTimerActivelyTicking,
            enabled = settings.unfinishedWorkoutReminderEnabled
        )

        if (!shouldTrigger) {
            return Result.success()
        }

        val suggestedDurationMin = UnfinishedWorkoutReminderCalculator.suggestedDurationMinutes(
            sessionStartedAtMs = active.startedAtEpochMs,
            lastSetLoggedEpochMs = settings.lastSetLoggedEpochMs,
            nowMs = nowMs
        )
        val minutesSinceLastSet = UnfinishedWorkoutReminderCalculator.minutesSinceLastSet(
            sessionStartedAtMs = active.startedAtEpochMs,
            lastSetLoggedEpochMs = settings.lastSetLoggedEpochMs,
            nowMs = nowMs
        )

        scheduler.postReminderNotification(
            dayTitle = active.dayTitle,
            weekNumber = active.session.weekNumber,
            dayOfWeek = active.session.dayOfWeek,
            completedWorkingSets = active.completedWorkingSets,
            totalWorkingSets = active.totalWorkingSets,
            minutesSinceLastSet = minutesSinceLastSet,
            suggestedDurationMinutes = suggestedDurationMin,
            timeoutMinutes = settings.unfinishedWorkoutTimeoutMinutes,
            showLockscreenDetails = settings.showLockscreenDetails
        )

        return Result.success()
    }
}
