package com.martin.fitness.data.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    val lastSilentCheckMillis: Long = 0L,
    val autoCheckUpdatesEnabled: Boolean = true,
    val autoDownloadOnWifi: Boolean = true,
    val silentInstallEnabled: Boolean = true,
    val lastNotifiedVersionTag: String = ""
)

class UpdatePreferences(private val context: Context) {

    private object Keys {
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val LAST_SILENT_CHECK_MILLIS = longPreferencesKey("last_silent_check_millis")
        val AUTO_CHECK_UPDATES_ENABLED = booleanPreferencesKey("auto_check_updates_enabled")
        val AUTO_DOWNLOAD_ON_WIFI = booleanPreferencesKey("auto_download_on_wifi")
        val SILENT_INSTALL_ENABLED = booleanPreferencesKey("silent_install_enabled")
        val LAST_NOTIFIED_VERSION_TAG = stringPreferencesKey("last_notified_version_tag")
    }

    val settingsFlow: Flow<UpdateSettings> = context.updateDataStore.data.map { prefs ->
        val legacyAutoWifi = prefs[Keys.AUTO_DOWNLOAD_ON_WIFI] ?: true
        UpdateSettings(
            githubToken = prefs[Keys.GITHUB_TOKEN].orEmpty(),
            lastSilentCheckMillis = prefs[Keys.LAST_SILENT_CHECK_MILLIS] ?: 0L,
            autoCheckUpdatesEnabled = prefs[Keys.AUTO_CHECK_UPDATES_ENABLED] ?: legacyAutoWifi,
            autoDownloadOnWifi = legacyAutoWifi,
            silentInstallEnabled = prefs[Keys.SILENT_INSTALL_ENABLED] ?: true,
            lastNotifiedVersionTag = prefs[Keys.LAST_NOTIFIED_VERSION_TAG].orEmpty()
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

    suspend fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES_ENABLED] = enabled
            prefs[Keys.AUTO_DOWNLOAD_ON_WIFI] = enabled
        }
    }

    suspend fun setAutoDownloadOnWifi(enabled: Boolean) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.AUTO_DOWNLOAD_ON_WIFI] = enabled
            prefs[Keys.AUTO_CHECK_UPDATES_ENABLED] = enabled
        }
    }

    suspend fun setSilentInstallEnabled(enabled: Boolean) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.SILENT_INSTALL_ENABLED] = enabled
        }
    }

    suspend fun setLastNotifiedVersionTag(tag: String) {
        context.updateDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_VERSION_TAG] = tag.trim()
        }
    }
}
