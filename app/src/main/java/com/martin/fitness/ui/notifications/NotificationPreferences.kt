package com.martin.fitness.ui.notifications

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_notification_preferences"
)

data class NotificationSettings(
    val liveWorkoutPillEnabled: Boolean = true,
    val liveRestTimerPillEnabled: Boolean = true,
    val showLockscreenDetails: Boolean = true
)

class NotificationPreferences(private val context: Context) {

    private object Keys {
        val LIVE_WORKOUT_PILL = booleanPreferencesKey("live_workout_pill_enabled")
        val LIVE_REST_TIMER_PILL = booleanPreferencesKey("live_rest_timer_pill_enabled")
        val SHOW_LOCKSCREEN_DETAILS = booleanPreferencesKey("show_lockscreen_details")
    }

    val notificationSettingsFlow: Flow<NotificationSettings> = context.notificationDataStore.data.map { prefs ->
        NotificationSettings(
            liveWorkoutPillEnabled = prefs[Keys.LIVE_WORKOUT_PILL] ?: true,
            liveRestTimerPillEnabled = prefs[Keys.LIVE_REST_TIMER_PILL] ?: true,
            showLockscreenDetails = prefs[Keys.SHOW_LOCKSCREEN_DETAILS] ?: true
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
}
