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

interface DriveBackupMetadataStore {
    val settingsFlow: Flow<DriveBackupSettings>
    suspend fun currentSettings(): DriveBackupSettings
    suspend fun markConnected(accountEmail: String? = null, clearEmailIfNull: Boolean = false)
    suspend fun updateAccountEmail(accountEmail: String?)
    suspend fun setAutoBackupOnWifiEnabled(enabled: Boolean)
    suspend fun recordBackupSuccess(epochMs: Long, status: String)
    suspend fun syncRemoteBackupMetadata(newestEpochMs: Long?)
    suspend fun recordReconnectRequired(status: String = DriveBackupPreferences.STATUS_RECONNECT_REQUIRED)
    suspend fun recordBackupStatus(status: String)
    suspend fun markDisconnected()
}

class DriveBackupPreferences(private val context: Context) : DriveBackupMetadataStore {

    private object Keys {
        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val AUTO_BACKUP_WIFI = booleanPreferencesKey("auto_backup_on_wifi_enabled")
        val NEEDS_RECONNECT = booleanPreferencesKey("needs_reconnect")
        val LAST_CLOUD_BACKUP_EPOCH_MS = longPreferencesKey("last_cloud_backup_epoch_ms")
        val LAST_CLOUD_BACKUP_STATUS = stringPreferencesKey("last_cloud_backup_status")
    }

    override val settingsFlow: Flow<DriveBackupSettings> = context.driveBackupDataStore.data.map { prefs ->
        DriveBackupSettings(
            driveConnected = prefs[Keys.DRIVE_CONNECTED] ?: false,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL].orEmpty(),
            autoBackupOnWifiEnabled = prefs[Keys.AUTO_BACKUP_WIFI] ?: false,
            needsReconnect = prefs[Keys.NEEDS_RECONNECT] ?: false,
            lastCloudBackupEpochMs = prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] ?: 0L,
            lastCloudBackupStatus = prefs[Keys.LAST_CLOUD_BACKUP_STATUS].orEmpty()
        )
    }

    override suspend fun currentSettings(): DriveBackupSettings = settingsFlow.first()

    override suspend fun markConnected(accountEmail: String?, clearEmailIfNull: Boolean) {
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

    override suspend fun updateAccountEmail(accountEmail: String?) {
        val cleaned = accountEmail?.trim().orEmpty()
        if (cleaned.isEmpty()) return
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_ACCOUNT_EMAIL] = cleaned
        }
    }

    override suspend fun setAutoBackupOnWifiEnabled(enabled: Boolean) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_WIFI] = enabled
        }
    }

    override suspend fun recordBackupSuccess(epochMs: Long, status: String) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = true
            prefs[Keys.NEEDS_RECONNECT] = false
            prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] = epochMs
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    override suspend fun syncRemoteBackupMetadata(newestEpochMs: Long?) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.NEEDS_RECONNECT] = false
            prefs[Keys.LAST_CLOUD_BACKUP_EPOCH_MS] = newestEpochMs?.takeIf { it > 0L } ?: 0L
            if (prefs[Keys.LAST_CLOUD_BACKUP_STATUS] == STATUS_RECONNECT_REQUIRED) {
                prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = ""
            }
        }
    }

    override suspend fun recordReconnectRequired(status: String) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.NEEDS_RECONNECT] = true
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    override suspend fun recordBackupStatus(status: String) {
        context.driveBackupDataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_BACKUP_STATUS] = status
        }
    }

    override suspend fun markDisconnected() {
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
