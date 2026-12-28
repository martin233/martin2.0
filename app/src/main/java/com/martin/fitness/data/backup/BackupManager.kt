package com.martin.fitness.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val context: Context,
    private val database: MartinDatabase,
    private val themePreferences: ThemePreferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = MartinBackupSnapshot(
                schemaVersion = 3,
                exportedAtMillis = System.currentTimeMillis(),
                themeSettings = themePreferences.themeSettingsFlow.first(),
                mesocycles = database.mesocycleDao().getAll(),
                exercisePlans = database.exercisePlanDao().getAll(),
                workoutSetLogs = database.workoutSetLogDao().getAll(),
                cardioPlyoLogs = database.cardioPlyoLogDao().getAll(),
                bodyRecoveryLogs = database.bodyRecoveryLogDao().getAll(),
                postLegFlushLogs = database.postLegFlushLogDao().getAll(),
                sessionExerciseSwaps = database.sessionExerciseSwapDao().getAll(),
                workoutSessions = database.workoutSessionDao().getAll()
            )
            val encoded = json.encodeToString(snapshot)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(encoded.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file")
            "Exported ${snapshot.workoutSetLogs.size} sets & ${snapshot.cardioPlyoLogs.size} cardio/plyo entries."
        }
    }

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected backup file")

            val snapshot = json.decodeFromString<MartinBackupSnapshot>(raw)
            require(snapshot.mesocycles.isNotEmpty() && snapshot.exercisePlans.isNotEmpty()) {
                "Backup file is missing mesocycle or program plan data."
            }

            database.withTransaction {
                database.workoutSessionDao().deleteAll()
                database.sessionExerciseSwapDao().deleteAll()
                database.postLegFlushLogDao().deleteAll()
                database.bodyRecoveryLogDao().deleteAll()
                database.cardioPlyoLogDao().deleteAll()
                database.workoutSetLogDao().deleteAll()
                database.exercisePlanDao().deleteAll()
                database.mesocycleDao().deleteAll()

                database.mesocycleDao().insertAll(snapshot.mesocycles)
                database.exercisePlanDao().insertAll(snapshot.exercisePlans)
                database.workoutSetLogDao().insertAll(snapshot.workoutSetLogs)
                database.cardioPlyoLogDao().insertAllReplace(snapshot.cardioPlyoLogs)
                database.bodyRecoveryLogDao().insertAllReplace(snapshot.bodyRecoveryLogs)
                database.postLegFlushLogDao().insertAll(snapshot.postLegFlushLogs)
                database.sessionExerciseSwapDao().insertAll(snapshot.sessionExerciseSwaps)
                database.workoutSessionDao().insertAll(snapshot.workoutSessions)
            }

            themePreferences.applySettings(snapshot.themeSettings)
            "Imported ${snapshot.workoutSetLogs.size} sets & ${snapshot.exercisePlans.size} exercises."
        }
    }
}
