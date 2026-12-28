package com.martin.fitness.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.domain.CsvExporter
import com.martin.fitness.domain.CsvSetExportRow
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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
                schemaVersion = 5,
                exportedAtMillis = System.currentTimeMillis(),
                themeSettings = themePreferences.themeSettingsFlow.first(),
                mesocycles = database.mesocycleDao().getAll(),
                exercisePlans = database.exercisePlanDao().getAll(),
                workoutSetLogs = database.workoutSetLogDao().getAll(),
                cardioPlyoLogs = database.cardioPlyoLogDao().getAll(),
                bodyRecoveryLogs = database.bodyRecoveryLogDao().getAll(),
                postLegFlushLogs = database.postLegFlushLogDao().getAll(),
                sessionExerciseSwaps = database.sessionExerciseSwapDao().getAll(),
                workoutSessions = database.workoutSessionDao().getAll(),
                bodyweightLogs = database.bodyweightLogDao().getAll(),
                supplementItems = database.supplementItemDao().getAll(),
                supplementLogs = database.supplementLogDao().getAll()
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
                database.supplementLogDao().deleteAll()
                database.supplementItemDao().deleteAll()
                database.bodyweightLogDao().deleteAll()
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
                database.bodyweightLogDao().insertAll(snapshot.bodyweightLogs)
                if (snapshot.supplementItems.isNotEmpty()) {
                    database.supplementItemDao().insertAll(snapshot.supplementItems)
                }
                if (snapshot.supplementLogs.isNotEmpty()) {
                    database.supplementLogDao().insertAll(snapshot.supplementLogs)
                }
            }

            themePreferences.applySettings(snapshot.themeSettings)
            "Imported ${snapshot.workoutSetLogs.size} sets & ${snapshot.exercisePlans.size} exercises."
        }
    }

    suspend fun exportCsvToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val activeMeso = database.mesocycleDao().getActiveMesocycle()
                ?: error("No active mesocycle found.")
            val exercisesById = database.exercisePlanDao().getAll().associateBy { it.id }
            val swapsByKey = database.sessionExerciseSwapDao().getAll()
                .filter { it.mesocycleId == activeMeso.id }
                .associateBy { Triple(it.weekNumber, it.dayOfWeek, it.exercisePlanId) }

            val logs = database.workoutSetLogDao().getAll()
                .filter { it.mesocycleId == activeMeso.id }
                .sortedWith(
                    compareBy<com.martin.fitness.data.local.WorkoutSetLogEntity>(
                        { it.weekNumber },
                        { it.dayOfWeek },
                        { it.exerciseId },
                        { !it.isWarmup },
                        { if (it.isWarmup) -it.setNumber else it.setNumber }
                    )
                )

            val zone = ZoneId.systemDefault()
            val rows = logs.map { log ->
                val plan = exercisesById[log.exerciseId]
                val plannedName = plan?.name ?: "Exercise #${log.exerciseId}"
                val swap = swapsByKey[Triple(log.weekNumber, log.dayOfWeek, log.exerciseId)]
                val dayMeta = DefaultProgramSeed.dayMeta(log.dayOfWeek)
                val dateIso = log.completedAtMillis?.let { millis ->
                    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
                } ?: LocalDate.ofEpochDay(
                    activeMeso.startDateEpochDay + ((log.weekNumber - 1) * 7L) + (log.dayOfWeek - 1).toLong()
                ).toString()

                CsvSetExportRow(
                    dateIso = dateIso,
                    mesocycleName = activeMeso.name,
                    weekNumber = log.weekNumber,
                    dayLabel = "${dayMeta.shortLabel} ${dayMeta.splitTitle}",
                    exerciseName = swap?.swappedExerciseName ?: plannedName,
                    plannedExerciseName = plannedName,
                    swapped = swap != null,
                    isWarmup = log.isWarmup,
                    setNumber = log.setNumber,
                    weightKg = log.weightKg,
                    reps = log.reps,
                    rir = log.rir,
                    setupNote = plan?.machineNote.orEmpty()
                )
            }

            val csvContent = CsvExporter.export(rows)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(csvContent.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open CSV destination file")
            "Exported ${rows.size} logged set(s) to CSV."
        }
    }
}
