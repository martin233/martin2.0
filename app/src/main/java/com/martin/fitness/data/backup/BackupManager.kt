package com.martin.fitness.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.domain.CsvExporter
import com.martin.fitness.domain.CsvSetExportRow
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.screens.today.WarmupChecklistPreferences
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.widget.MartinWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ExportedBackupJson(
    val json: String,
    val setLogsCount: Int,
    val cardioLogsCount: Int,
    val exercisesCount: Int
)

class BackupManager(
    private val context: Context,
    private val database: MartinDatabase,
    private val themePreferences: ThemePreferences,
    private val restTimerController: RestTimerController? = null,
    private val reminderScheduler: UnfinishedWorkoutReminderScheduler? = null,
    private val supplementAlarmScheduler: SupplementAlarmScheduler? = null,
    private val warmupChecklistPreferences: WarmupChecklistPreferences? = null
) {

    suspend fun exportToJsonString(prettyPrint: Boolean = true): Result<ExportedBackupJson> =
        withContext(Dispatchers.IO) {
            try {
                // Capture all 11 Room tables inside a single transaction so background WorkManager
                // exports never produce a torn cross-table snapshot.
                val snapshot = database.withTransaction {
                    MartinBackupSnapshot(
                        schemaVersion = CURRENT_SCHEMA_VERSION,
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
                }
                val codec = if (prettyPrint) prettyBackupJson else compactBackupJson
                val encoded = codec.encodeToString(snapshot)
                Result.success(
                    ExportedBackupJson(
                        json = encoded,
                        setLogsCount = snapshot.workoutSetLogs.size,
                        cardioLogsCount = snapshot.cardioPlyoLogs.size,
                        exercisesCount = snapshot.exercisePlans.size
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        exportToJsonString().mapCatching { payload ->
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(payload.json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file")
            "Exported ${payload.setLogsCount} sets & ${payload.cardioLogsCount} cardio/plyo entries."
        }
    }

    /**
     * Validates the entire JSON payload strictly in memory BEFORE modifying Room or DataStore,
     * then executes the existing atomic Room v7 restore transaction and refreshes Glance widgets.
     */
    suspend fun importFromJsonString(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        validateBackupJson(rawJson).mapCatching { snapshot ->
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
            runPostRestoreRuntimeCleanup()
            "Restored ${snapshot.workoutSetLogs.size} sets & ${snapshot.exercisePlans.size} exercises."
        }
    }

    /**
     * Shared post-restore / mesocycle-reset cleanup hook:
     * - Dismisses any active rest countdown, Doze alarm, persisted rest snapshot, and Live Pill
     * - Cancels & resyncs unfinished workout inactivity reminders and supplement slot alarms
     * - Clears stale warm-up drill check-offs
     * - Immediately refreshes all Glance home-screen widgets
     */
    suspend fun runPostRestoreRuntimeCleanup() {
        withContext(Dispatchers.Main.immediate) {
            restTimerController?.resetForRestoreOrMesocycleChange()
        }
        withContext(Dispatchers.IO) {
            runCatching {
                reminderScheduler?.cancelReminder(clearActivity = true)
                reminderScheduler?.rescheduleIfWorkoutActive()
            }
            runCatching {
                supplementAlarmScheduler?.let { scheduler ->
                    SupplementSlot.entries.forEach { slot ->
                        scheduler.cancelSlotNotificationAndFollowUp(slot)
                    }
                    scheduler.rescheduleAllSlots()
                }
            }
            runCatching {
                warmupChecklistPreferences?.clearAll()
            }
            MartinWidgetUpdater.refreshImmediate(context)
        }
    }

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                readStreamWithLimit(stream, MAX_BACKUP_SIZE_BYTES)
            } ?: error("Unable to read selected backup file")
        }.fold(
            onSuccess = { raw -> importFromJsonString(raw) },
            onFailure = { err -> Result.failure(err) }
        )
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

    companion object {
        const val CURRENT_SCHEMA_VERSION = 5
        const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024 // 10 MB safety cap

        private val prettyBackupJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        private val compactBackupJson = Json {
            prettyPrint = false
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        internal fun readStreamWithLimit(input: InputStream, maxBytes: Int = MAX_BACKUP_SIZE_BYTES): String {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                require(total <= maxBytes) {
                    "Backup file exceeds the ${maxBytes / (1024 * 1024)} MB safety limit."
                }
                out.write(buffer, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }

        /**
         * Pure validation helper ensuring malformed, unsupported-future-version, multi-active-mesocycle,
         * or incomplete JSON payloads are rejected cleanly in memory before any database write or clear occurs.
         */
        fun validateBackupJson(rawJson: String): Result<MartinBackupSnapshot> = runCatching {
            require(rawJson.isNotBlank()) { "Backup file is empty." }
            val snapshot = compactBackupJson.decodeFromString<MartinBackupSnapshot>(rawJson)
            require(snapshot.schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
                "Unsupported backup version (${snapshot.schemaVersion}). Update Heracles before restoring."
            }
            require(snapshot.mesocycles.isNotEmpty() && snapshot.exercisePlans.isNotEmpty()) {
                "Backup file is missing mesocycle or program plan data."
            }
            val activeCount = snapshot.mesocycles.count { it.isActive }
            require(activeCount == 1) {
                if (activeCount == 0) {
                    "Backup file has no active mesocycle."
                } else {
                    "Backup file contains multiple active mesocycles ($activeCount)."
                }
            }
            snapshot
        }
    }
}
