package com.martin.fitness.ui.timer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.restTimerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_rest_timer_state"
)

data class RestTimerSnapshot(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val endWallClockMs: Long = 0L,
    val pausedRemainingMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String = "",
    val nextSetLabel: String = "",
    val nextSetTargetText: String = "",
    val dayTitle: String = ""
)

interface RestTimerPersistence {
    suspend fun loadSnapshot(): RestTimerSnapshot?
    suspend fun saveSnapshot(snapshot: RestTimerSnapshot)
    suspend fun clearSnapshot()
}

sealed interface RestTimerRehydrationResult {
    data object NoneOrExpired : RestTimerRehydrationResult
    data class Running(
        val remainingMs: Long,
        val remainingSeconds: Int,
        val totalDurationMs: Long,
        val totalSeconds: Int,
        val endElapsedRealtimeMs: Long,
        val fixedEndWallClockMs: Long,
        val snapshot: RestTimerSnapshot
    ) : RestTimerRehydrationResult

    data class Paused(
        val pausedRemainingMs: Long,
        val remainingSeconds: Int,
        val totalDurationMs: Long,
        val totalSeconds: Int,
        val snapshot: RestTimerSnapshot
    ) : RestTimerRehydrationResult
}

object RestTimerSnapshotMath {

    /**
     * Pure, deterministic rehydration calculation for a persisted [RestTimerSnapshot].
     * Returns [RestTimerRehydrationResult.NoneOrExpired] when the snapshot is inactive or already
     * expired (`endWallClockMs <= nowWallClockMs`) so stale timers are silently cleared rather than
     * firing delayed phantom vibrations after process restart.
     */
    fun resolveRehydration(
        snapshot: RestTimerSnapshot?,
        nowWallClockMs: Long,
        nowElapsedRealtimeMs: Long
    ): RestTimerRehydrationResult {
        if (snapshot == null || !snapshot.isActive) {
            return RestTimerRehydrationResult.NoneOrExpired
        }
        if (snapshot.isPaused) {
            val remMs = snapshot.pausedRemainingMs.coerceAtLeast(0L)
            if (remMs <= 0L) return RestTimerRehydrationResult.NoneOrExpired
            val totalMs = maxOf(snapshot.totalDurationMs, remMs)
            val remSec = RestTimerClockMath.remainingSecondsFromEnd(remMs, 0L)
            val totalSec = RestTimerClockMath.remainingSecondsFromEnd(totalMs, 0L).coerceAtLeast(remSec)
            return RestTimerRehydrationResult.Paused(
                pausedRemainingMs = remMs,
                remainingSeconds = remSec,
                totalDurationMs = totalMs,
                totalSeconds = totalSec,
                snapshot = snapshot
            )
        }
        val remainingMs = snapshot.endWallClockMs - nowWallClockMs
        if (remainingMs <= 0L) {
            return RestTimerRehydrationResult.NoneOrExpired
        }
        val totalMs = maxOf(snapshot.totalDurationMs, remainingMs)
        val remSec = RestTimerClockMath.remainingSecondsFromEnd(remainingMs, 0L)
        val totalSec = RestTimerClockMath.remainingSecondsFromEnd(totalMs, 0L).coerceAtLeast(remSec)
        return RestTimerRehydrationResult.Running(
            remainingMs = remainingMs,
            remainingSeconds = remSec,
            totalDurationMs = totalMs,
            totalSeconds = totalSec,
            endElapsedRealtimeMs = nowElapsedRealtimeMs + remainingMs,
            fixedEndWallClockMs = snapshot.endWallClockMs,
            snapshot = snapshot
        )
    }
}

class RestTimerPreferences(private val context: Context) : RestTimerPersistence {

    private object Keys {
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val IS_PAUSED = booleanPreferencesKey("is_paused")
        val END_WALL_CLOCK_MS = longPreferencesKey("end_wall_clock_ms")
        val PAUSED_REMAINING_MS = longPreferencesKey("paused_remaining_ms")
        val TOTAL_DURATION_MS = longPreferencesKey("total_duration_ms")
        val EXERCISE_ID = longPreferencesKey("exercise_id")
        val HAS_EXERCISE_ID = booleanPreferencesKey("has_exercise_id")
        val EXERCISE_NAME = stringPreferencesKey("exercise_name")
        val NEXT_SET_LABEL = stringPreferencesKey("next_set_label")
        val NEXT_SET_TARGET_TEXT = stringPreferencesKey("next_set_target_text")
        val DAY_TITLE = stringPreferencesKey("day_title")
    }

    override suspend fun loadSnapshot(): RestTimerSnapshot? {
        val prefs = context.restTimerDataStore.data.first()
        val active = prefs[Keys.IS_ACTIVE] ?: false
        if (!active) return null
        val hasExerciseId = prefs[Keys.HAS_EXERCISE_ID] ?: false
        return RestTimerSnapshot(
            isActive = true,
            isPaused = prefs[Keys.IS_PAUSED] ?: false,
            endWallClockMs = prefs[Keys.END_WALL_CLOCK_MS] ?: 0L,
            pausedRemainingMs = prefs[Keys.PAUSED_REMAINING_MS] ?: 0L,
            totalDurationMs = prefs[Keys.TOTAL_DURATION_MS] ?: 0L,
            exerciseId = if (hasExerciseId) prefs[Keys.EXERCISE_ID] else null,
            exerciseName = prefs[Keys.EXERCISE_NAME].orEmpty(),
            nextSetLabel = prefs[Keys.NEXT_SET_LABEL].orEmpty(),
            nextSetTargetText = prefs[Keys.NEXT_SET_TARGET_TEXT].orEmpty(),
            dayTitle = prefs[Keys.DAY_TITLE].orEmpty()
        )
    }

    override suspend fun saveSnapshot(snapshot: RestTimerSnapshot) {
        context.restTimerDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVE] = snapshot.isActive
            prefs[Keys.IS_PAUSED] = snapshot.isPaused
            prefs[Keys.END_WALL_CLOCK_MS] = snapshot.endWallClockMs
            prefs[Keys.PAUSED_REMAINING_MS] = snapshot.pausedRemainingMs
            prefs[Keys.TOTAL_DURATION_MS] = snapshot.totalDurationMs
            if (snapshot.exerciseId != null) {
                prefs[Keys.HAS_EXERCISE_ID] = true
                prefs[Keys.EXERCISE_ID] = snapshot.exerciseId
            } else {
                prefs[Keys.HAS_EXERCISE_ID] = false
                prefs.remove(Keys.EXERCISE_ID)
            }
            prefs[Keys.EXERCISE_NAME] = snapshot.exerciseName
            prefs[Keys.NEXT_SET_LABEL] = snapshot.nextSetLabel
            prefs[Keys.NEXT_SET_TARGET_TEXT] = snapshot.nextSetTargetText
            prefs[Keys.DAY_TITLE] = snapshot.dayTitle
        }
    }

    override suspend fun clearSnapshot() {
        context.restTimerDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
