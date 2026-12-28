package com.martin.fitness.ui.supplements

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.martin.fitness.domain.SupplementSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.supplementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_supplement_preferences"
)

data class SlotReminderConfig(
    val slot: SupplementSlot,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
) {
    fun formatTime24h(): String = String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

data class SupplementReminderSettings(
    val slots: Map<SupplementSlot, SlotReminderConfig> = defaultSlots(),
    val followUpNudgeEnabled: Boolean = true
) {
    fun configFor(slot: SupplementSlot): SlotReminderConfig =
        slots[slot] ?: SlotReminderConfig(
            slot = slot,
            enabled = slot.defaultEnabled,
            hour = slot.defaultHour,
            minute = slot.defaultMinute
        )

    companion object {
        fun defaultSlots(): Map<SupplementSlot, SlotReminderConfig> =
            SupplementSlot.entries.associateWith { slot ->
                SlotReminderConfig(
                    slot = slot,
                    enabled = slot.defaultEnabled,
                    hour = slot.defaultHour,
                    minute = slot.defaultMinute
                )
            }
    }
}

class SupplementReminderPreferences(private val context: Context) {

    private fun enabledKey(slot: SupplementSlot) = booleanPreferencesKey("supp_slot_${slot.key}_enabled")
    private fun hourKey(slot: SupplementSlot) = intPreferencesKey("supp_slot_${slot.key}_hour")
    private fun minuteKey(slot: SupplementSlot) = intPreferencesKey("supp_slot_${slot.key}_minute")

    private val followUpNudgeKey = booleanPreferencesKey("supp_follow_up_nudge_enabled")
    private val initialSeedCompletedKey = booleanPreferencesKey("supp_initial_seed_completed")

    val settingsFlow: Flow<SupplementReminderSettings> = context.supplementDataStore.data.map { prefs ->
        val slots = SupplementSlot.entries.associateWith { slot ->
            SlotReminderConfig(
                slot = slot,
                enabled = prefs[enabledKey(slot)] ?: slot.defaultEnabled,
                hour = (prefs[hourKey(slot)] ?: slot.defaultHour).coerceIn(0, 23),
                minute = (prefs[minuteKey(slot)] ?: slot.defaultMinute).coerceIn(0, 59)
            )
        }
        SupplementReminderSettings(
            slots = slots,
            followUpNudgeEnabled = prefs[followUpNudgeKey] ?: true
        )
    }

    suspend fun isInitialSeedCompleted(): Boolean =
        context.supplementDataStore.data.first()[initialSeedCompletedKey] ?: false

    suspend fun markInitialSeedCompleted() {
        context.supplementDataStore.edit { prefs ->
            prefs[initialSeedCompletedKey] = true
        }
    }

    suspend fun updateSlotConfig(
        slot: SupplementSlot,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        context.supplementDataStore.edit { prefs ->
            prefs[enabledKey(slot)] = enabled
            prefs[hourKey(slot)] = hour.coerceIn(0, 23)
            prefs[minuteKey(slot)] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setSlotEnabled(slot: SupplementSlot, enabled: Boolean) {
        context.supplementDataStore.edit { prefs ->
            prefs[enabledKey(slot)] = enabled
        }
    }

    suspend fun setFollowUpNudgeEnabled(enabled: Boolean) {
        context.supplementDataStore.edit { prefs ->
            prefs[followUpNudgeKey] = enabled
        }
    }
}
