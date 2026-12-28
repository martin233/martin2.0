package com.martin.fitness.data.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.updateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_update_preferences"
)

data class UpdateSettings(
    val githubToken: String = "",
    val lastSilentCheckMillis: Long = 0L
)

class UpdatePreferences(private val context: Context) {

    private object Keys {
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val LAST_SILENT_CHECK_MILLIS = longPreferencesKey("last_silent_check_millis")
    }

    val settingsFlow: Flow<UpdateSettings> = context.updateDataStore.data.map { prefs ->
        UpdateSettings(
            githubToken = prefs[Keys.GITHUB_TOKEN].orEmpty(),
            lastSilentCheckMillis = prefs[Keys.LAST_SILENT_CHECK_MILLIS] ?: 0L
        )
    }

    suspend fun setGithubToken(token: String) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.GITHUB_TOKEN] = token.trim()
        }
    }

    suspend fun setLastSilentCheckMillis(epochMillis: Long) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.LAST_SILENT_CHECK_MILLIS] = epochMillis
        }
    }
}
