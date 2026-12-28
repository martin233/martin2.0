package com.martin.fitness.ui.notifications

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_notification_preferences"
)

data class NotificationSettings(
    val liveWorkoutPillEnabled: Boolean = true,
    val liveRestTimerPillEnabled: Boolean = true,
    val showLockscreenDetails: Boolean = true,
    val unfinishedWorkoutReminderEnabled: Boolean = true,
    val unfinishedWorkoutTimeoutMinutes: Int = UnfinishedWorkoutReminderCalculator.DEFAULT_TIMEOUT_MINUTES,
    val lastSetLoggedEpochMs: Long = 0L,
    val reminderAnchorEpochMs: Long = 0L
)

class NotificationPreferences(private val context: Context) {

    private object Keys {
        val LIVE_WORKOUT_PILL = booleanPreferencesKey("live_workout_pill_enabled")
        val LIVE_REST_TIMER_PILL = booleanPreferencesKey("live_rest_timer_pill_enabled")
        val SHOW_LOCKSCREEN_DETAILS = booleanPreferencesKey("show_lockscreen_details")
        val UNFINISHED_REMINDER_ENABLED = booleanPreferencesKey("unfinished_workout_reminder_enabled")
        val UNFINISHED_REMINDER_TIMEOUT_MIN = intPreferencesKey("unfinished_workout_timeout_minutes")
        val LAST_SET_LOGGED_EPOCH_MS = longPreferencesKey("last_set_logged_epoch_ms")
        val REMINDER_ANCHOR_EPOCH_MS = longPreferencesKey("reminder_anchor_epoch_ms")
    }

    val notificationSettingsFlow: Flow<NotificationSettings> = context.notificationDataStore.data.map { prefs ->
        val rawTimeout = prefs[Keys.UNFINISHED_REMINDER_TIMEOUT_MIN]
            ?: UnfinishedWorkoutReminderCalculator.DEFAULT_TIMEOUT_MINUTES
        val validTimeout = if (rawTimeout in UnfinishedWorkoutReminderCalculator.TIMEOUT_OPTIONS_MINUTES) {
            rawTimeout
        } else {
            UnfinishedWorkoutReminderCalculator.DEFAULT_TIMEOUT_MINUTES
        }
        NotificationSettings(
            liveWorkoutPillEnabled = prefs[Keys.LIVE_WORKOUT_PILL] ?: true,
            liveRestTimerPillEnabled = prefs[Keys.LIVE_REST_TIMER_PILL] ?: true,
            showLockscreenDetails = prefs[Keys.SHOW_LOCKSCREEN_DETAILS] ?: true,
            unfinishedWorkoutReminderEnabled = prefs[Keys.UNFINISHED_REMINDER_ENABLED] ?: true,
            unfinishedWorkoutTimeoutMinutes = validTimeout,
            lastSetLoggedEpochMs = prefs[Keys.LAST_SET_LOGGED_EPOCH_MS] ?: 0L,
            reminderAnchorEpochMs = prefs[Keys.REMINDER_ANCHOR_EPOCH_MS] ?: 0L
        )
    }

    suspend fun setLiveWorkoutPillEnabled(enabled: Boolean) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.LIVE_WORKOUT_PILL] = enabled
        }
    }

    suspend fun setLiveRestTimerPillEnabled(enabled: Boolean) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.LIVE_REST_TIMER_PILL] = enabled
        }
    }

    suspend fun setShowLockscreenDetails(enabled: Boolean) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.SHOW_LOCKSCREEN_DETAILS] = enabled
        }
    }

    suspend fun setUnfinishedWorkoutReminderEnabled(enabled: Boolean) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.UNFINISHED_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setUnfinishedWorkoutTimeoutMinutes(minutes: Int) {
        val safe = if (minutes in UnfinishedWorkoutReminderCalculator.TIMEOUT_OPTIONS_MINUTES) {
            minutes
        } else {
            UnfinishedWorkoutReminderCalculator.DEFAULT_TIMEOUT_MINUTES
        }
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.UNFINISHED_REMINDER_TIMEOUT_MIN] = safe
        }
    }

    /**
     * Records a logged set (working or warm-up), updating BOTH [lastSetLoggedEpochMs]
     * (used to suggest realistic finish duration) and [reminderAnchorEpochMs] (used to schedule reminders).
     */
    suspend fun recordSetLoggedActivity(epochMs: Long = System.currentTimeMillis()) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.LAST_SET_LOGGED_EPOCH_MS] = epochMs
            prefs[Keys.REMINDER_ANCHOR_EPOCH_MS] = epochMs
        }
    }

    /**
     * Records non-set activity (workout start/resume, rest timer start/complete, or "Still Training" snooze),
     * advancing [reminderAnchorEpochMs] WITHOUT inflating [lastSetLoggedEpochMs].
     */
    suspend fun recordReminderAnchor(epochMs: Long = System.currentTimeMillis()) {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ANCHOR_EPOCH_MS] = epochMs
        }
    }

    suspend fun clearWorkoutActivity() {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.LAST_SET_LOGGED_EPOCH_MS] = 0L
            prefs[Keys.REMINDER_ANCHOR_EPOCH_MS] = 0L
        }
    }
}
