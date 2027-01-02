package com.martin.fitness.ui.screens.today

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.warmupChecklistDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_warmup_checklist"
)

/**
 * Lightweight DataStore persistence for day-specific pre-workout warm-up check-offs.
 * Scoped per (mesocycleId, weekNumber, dayOfWeek) so check-offs survive app restarts
 * and reset cleanly each new week without requiring any Room schema change.
 */
@Singleton
class WarmupChecklistPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun keyFor(mesocycleId: Long, weekNumber: Int, dayOfWeek: Int) =
        stringSetPreferencesKey("m${mesocycleId}_w${weekNumber}_d${dayOfWeek}")

    fun observeCheckedIds(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ): Flow<Set<String>> {
        val key = keyFor(mesocycleId, weekNumber, dayOfWeek)
        return context.warmupChecklistDataStore.data.map { prefs ->
            prefs[key] ?: emptySet()
        }
    }

    suspend fun toggleDrill(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        drillId: String
    ) {
        val key = keyFor(mesocycleId, weekNumber, dayOfWeek)
        context.warmupChecklistDataStore.edit { prefs ->
            val current = prefs[key] ?: emptySet()
            val updated = if (drillId in current) current - drillId else current + drillId
            if (updated.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = updated
            }
        }
    }

    suspend fun clearForSession(
        mesocycleId: Long,
        weekNumber: Int,
        dayOfWeek: Int
    ) {
        val key = keyFor(mesocycleId, weekNumber, dayOfWeek)
        context.warmupChecklistDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }

    suspend fun clearAll() {
        context.warmupChecklistDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
