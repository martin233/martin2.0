package com.martin.fitness.data.backup.drive

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.driveBackupDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_drive_backup_preferences"
)

/**
 * Non-sensitive Google Drive backup metadata persisted in DataStore.
 * OAuth access tokens are NEVER stored in DataStore or Room.
 */
data class DriveBackupSettings(
    val driveConnected: Boolean = false,
    val driveAccountEmail: String = "",
    val autoBackupOnWifiEnabled: Boolean = false,
    val needsReconnect: Boolean = false,
    val lastCloudBackupEpochMs: Long = 0L,
    val lastCloudBackupStatus: String = ""
)

class DriveBackupPreferences(private val context: Context) {

    private object Keys {
        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val AUTO_BACKUP_WIFI = booleanPreferencesKey("auto_backup_on_wifi_enabled")
        val NEEDS_RECONNECT = booleanPreferencesKey("needs_reconnect")
        val LAST_CLOUD_BACKUP_EPOCH_MS = longPreferencesKey("last_cloud_backup_epoch_ms")
        val LAST_CLOUD_BACKUP_STATUS = stringPreferencesKey("last_cloud_backup_status")
    }

    val settingsFlow: Flow<DriveBackupSettings> = context.driveBackupDataStore.data.map { prefs ->
        DriveBackupSettings(
            driveConnected = prefs[Keys.DRIVE_CONNECTED] ?: false,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL].orEmpty(),
            autoBackupOnWifiEnabled = prefs[Keys.AUTO_BACKUP_WIFI] ?: false,
            needsReconnect = prefs[Keys.NEEDS_RECONNECT] ?: false,
            lastCloudBackupEpochMs = prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] ?: 0L,
            lastCloudBackupStatus = prefs[Keys.LAST_CLOUD_BACKUP_STATUS].orEmpty()
        )
    }

    suspend fun currentSettings(): DriveBackupSettings = settingsFlow.first()

    suspend fun markConnected(accountEmail: String? = null, clearEmailIfNull: Boolean = false) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = true
            prefs[Keys.NEEDS_RECONNECT] = false
            val cleaned = accountEmail?.trim().orEmpty()
            if (cleaned.isNotEmpty()) {
                prefs[Keys.DRIVE_ACCOUNT_EMAIL] = cleaned
            } else if (clearEmailIfNull) {
                prefs[Keys.DRIVE_ACCOUNT_EMAIL] = ""
            }
            if (prefs[Keys.LAST_CLOUD_BACKUP_STATUS] == STATUS_RECONNECT_REQUIRED) {
                prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = ""
            }
        }
    }

    suspend fun updateAccountEmail(accountEmail: String?) {
        val cleaned = accountEmail?.trim().orEmpty()
        if (cleaned.isEmpty()) return
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_ACCOUNT_EMAIL] = cleaned
        }
    }

    suspend fun setAutoBackupOnWifiEnabled(enabled: Boolean) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_WIFI] = enabled
        }
    }

    suspend fun recordBackupSuccess(epochMs: Long, status: String) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = true
            prefs[Keys.NEEDS_RECONNECT] = false
            prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] = epochMs
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    suspend fun recordReconnectRequired(status: String = STATUS_RECONNECT_REQUIRED) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.NEEDS_RECONNECT] = true
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    suspend fun recordBackupStatus(status: String) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    suspend fun markDisconnected() {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = false
            prefs[Keys.DRIVE_ACCOUNT_EMAIL] = ""
            prefs[Keys.AUTO_BACKUP_WIFI] = false
            prefs[Keys.NEEDS_RECONNECT] = false
            prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] = 0L
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = ""
        }
    }

    companion object {
        const val STATUS_RECONNECT_REQUIRED = "Reconnect Google Drive"
    }
}
