package com.martin.fitness

import android.content.Intent
import androidx.work.ListenableWorker
import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.backup.MartinBackupSnapshot
import com.martin.fitness.data.backup.drive.DriveApiResult
import com.martin.fitness.data.backup.drive.DriveAuthOutcome
import com.martin.fitness.data.backup.drive.DriveAutoBackupPolicy
import com.martin.fitness.data.backup.drive.DriveBackupManager
import com.martin.fitness.data.backup.drive.DriveBackupMetadataStore
import com.martin.fitness.data.backup.drive.DriveBackupPreferences
import com.martin.fitness.data.backup.drive.DriveBackupSettings
import com.martin.fitness.data.backup.drive.DriveFileMetadata
import com.martin.fitness.data.backup.drive.DriveOperationOutcome
import com.martin.fitness.data.backup.drive.DriveTokenProvider
import com.martin.fitness.data.backup.drive.DriveTokenRetryExecutor
import com.martin.fitness.data.backup.drive.GoogleDriveBackupClient
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.ui.theme.ThemeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class GoogleDriveBackupTest {

    private fun stubHttpClient(handler: (Request) -> Response): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()

    private fun jsonResponse(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "ERR")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    @Test
    fun `uploadSnapshot frames strict CRLF multipart related body with appDataFolder parent`() = runBlocking {
        var capturedContentType: String? = null
        var capturedBodyText: String? = null
        var capturedUrl: String? = null
        var capturedAuth: String? = null

        val client = GoogleDriveBackupClient(
            httpClient = stubHttpClient { req ->
                capturedContentType = req.body?.contentType()?.toString()
                capturedUrl = req.url.toString()
                capturedAuth = req.header("Authorization")
                val buf = Buffer()
                req.body?.writeTo(buf)
                capturedBodyText = buf.readUtf8()
                jsonResponse(
                    req,
                    200,
                    """{"id":"file_99","name":"heracles_backup_2027-01-01_233000.json","modifiedTime":"2027-01-01T23:30:00.000Z","size":"42"}"""
                )
            }
        )

        val fileName = GoogleDriveBackupClient.buildBackupFileName(
            epochMs = 1_798_846_200_000L,
            zoneId = ZoneOffset.UTC
        )
        assertTrue(fileName.startsWith("heracles_backup_"))
        assertTrue(fileName.endsWith(".json"))

        val result = client.uploadSnapshot(
            accessToken = "tok_123",
            fileName = "heracles_backup_2027-01-01_233000.json",
            jsonPayload = """{"schemaVersion":5}""",
            boundary = "test_boundary_abc"
        )

        assertTrue(result is DriveApiResult.Success)
        val uploaded = (result as DriveApiResult.Success).data
        assertEquals("file_99", uploaded.id)
        assertEquals(42L, uploaded.sizeBytes)
        assertEquals("Bearer tok_123", capturedAuth)
        assertTrue(capturedUrl!!.contains("/upload/drive/v3/files"))
        assertTrue(capturedUrl!!.contains("uploadType=multipart"))
        assertTrue(capturedContentType!!.startsWith("multipart/related"))
        assertTrue(capturedContentType!!.contains("boundary=test_boundary_abc"))

        val expectedBody =
            "--test_boundary_abc\r\n" +
                "Content-Type: application/json; charset=UTF-8\r\n" +
                "\r\n" +
                """{"name":"heracles_backup_2027-01-01_233000.json","parents":["appDataFolder"]}""" + "\r\n" +
                "--test_boundary_abc\r\n" +
                "Content-Type: application/json; charset=UTF-8\r\n" +
                "\r\n" +
                """{"schemaVersion":5}""" + "\r\n" +
                "--test_boundary_abc--\r\n"
        assertEquals(expectedBody, capturedBodyText)
    }

    @Test
    fun `listSnapshots scopes query to heracles_backup_ prefix, filters blank ids, and maps HTTP 401 and 503`() = runBlocking {
        var capturedQuery: String? = null
        var nextCode = 200
        var nextBody = """
            {
              "files": [
                {"id":"f1","name":"heracles_backup_2027-01-02_100000.json","modifiedTime":"2027-01-02T10:00:00Z","size":"2048"},
                {"id":"","name":"corrupt.json","modifiedTime":"2027-01-01T00:00:00Z","size":"0"},
                {"id":"f2","name":"heracles_backup_2027-01-01_100000.json","modifiedTime":"2027-01-01T10:00:00Z","size":"1024"}
              ]
            }
        """.trimIndent()

        val client = GoogleDriveBackupClient(
            httpClient = stubHttpClient { req ->
                capturedQuery = req.url.queryParameter("q")
                jsonResponse(req, nextCode, nextBody)
            }
        )

        val ok = client.listSnapshots("tok") as DriveApiResult.Success
        assertEquals(listOf("f1", "f2"), ok.data.map { it.id })
        assertEquals(2048L, ok.data.first().sizeBytes)
        assertTrue(capturedQuery!!.contains("heracles_backup_"))

        nextCode = 401
        nextBody = """{"error":"invalid_token"}"""
        assertTrue(client.listSnapshots("tok") is DriveApiResult.Unauthorized401)

        nextCode = 503
        nextBody = """{"error":"backend_error"}"""
        assertTrue(client.listSnapshots("tok") is DriveApiResult.TransientError)
    }

    @Test
    fun `selectSnapshotsToPrune retains newest 7 and selects older snapshots for deletion`() {
        val tenSnapshots = (1..10).map { day ->
            val dd = day.toString().padStart(2, '0')
            DriveFileMetadata(
                id = "id_$day",
                name = "heracles_backup_2027-01-${dd}_120000.json",
                modifiedTime = "2027-01-${dd}T12:00:00.000Z",
                size = "1000"
            )
        }.shuffled()

        val toDelete = GoogleDriveBackupClient.selectSnapshotsToPrune(tenSnapshots, keepCount = 7)
        assertEquals(3, toDelete.size)
        assertEquals(setOf("id_1", "id_2", "id_3"), toDelete.map { it.id }.toSet())

        // <= 7 snapshots -> prune nothing
        assertTrue(GoogleDriveBackupClient.selectSnapshotsToPrune(tenSnapshots.take(7), keepCount = 7).isEmpty())

        // Mixed fractional-second ISO-8601 precision: .999Z is NEWER than whole-second Z
        val mixed = listOf(
            DriveFileMetadata(id = "older_whole", name = "heracles_backup_a.json", modifiedTime = "2027-01-01T12:00:00Z"),
            DriveFileMetadata(id = "newer_millis", name = "heracles_backup_b.json", modifiedTime = "2027-01-01T12:00:00.999Z")
        )
        val prunedMixed = GoogleDriveBackupClient.selectSnapshotsToPrune(mixed, keepCount = 1)
        assertEquals(listOf("older_whole"), prunedMixed.map { it.id })
    }

    @Test
    fun `tokenRetryExecutor clears stale token once on 401, pins account, and stops on ResolutionRequired`() = runBlocking {
        val clearedTokens = mutableListOf<String>()
        val pinnedEmailsSeen = mutableListOf<String?>()
        var authAttempt = 0

        val fakeProvider = object : DriveTokenProvider {
            override suspend fun authorizeSilently(accountEmail: String?): DriveAuthOutcome {
                pinnedEmailsSeen.add(accountEmail)
                authAttempt++
                return if (authAttempt == 1) {
                    DriveAuthOutcome.Authorized("stale_token", "user@example.com")
                } else {
                    DriveAuthOutcome.Authorized("fresh_token", "user@example.com")
                }
            }

            override fun parseConsentResult(data: Intent?): DriveAuthOutcome = DriveAuthOutcome.Failed("unused")
            override suspend fun clearToken(accessToken: String) {
                clearedTokens.add(accessToken)
            }

            override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) = Unit
        }

        val tokensAttempted = mutableListOf<String>()
        val successOutcome = DriveTokenRetryExecutor.execute(
            tokenProvider = fakeProvider,
            pinnedAccountEmail = "user@example.com"
        ) { token ->
            tokensAttempted.add(token)
            if (token == "stale_token") DriveApiResult.Unauthorized401 else DriveApiResult.Success("ok")
        }

        assertTrue(successOutcome is DriveOperationOutcome.Success)
        assertEquals(listOf("stale_token"), clearedTokens)
        assertEquals(listOf("stale_token", "fresh_token"), tokensAttempted)
        assertEquals(listOf("user@example.com", "user@example.com"), pinnedEmailsSeen)

        // When silent refresh requires interactive consent -> returns ResolutionRequired cleanly without looping
        var resolutionProviderCalls = 0
        val resolutionProvider = object : DriveTokenProvider {
            override suspend fun authorizeSilently(accountEmail: String?): DriveAuthOutcome {
                resolutionProviderCalls++
                return if (resolutionProviderCalls == 1) {
                    DriveAuthOutcome.Authorized("expired_token", "user@example.com")
                } else {
                    DriveAuthOutcome.ResolutionRequired(null)
                }
            }

            override fun parseConsentResult(data: Intent?): DriveAuthOutcome = DriveAuthOutcome.Failed("unused")
            override suspend fun clearToken(accessToken: String) = Unit
            override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) = Unit
        }

        val needsConsent = DriveTokenRetryExecutor.execute(
            tokenProvider = resolutionProvider,
            pinnedAccountEmail = "user@example.com"
        ) { DriveApiResult.Unauthorized401 }

        assertTrue(needsConsent is DriveOperationOutcome.ResolutionRequired)
        assertEquals(2, resolutionProviderCalls)
    }

    @Test
    fun `validateBackupJson rejects blank, malformed, future schemaVersion, or no-active-mesocycle JSON`() {
        assertTrue(BackupManager.validateBackupJson("").isFailure)
        assertTrue(BackupManager.validateBackupJson("{ not valid json").isFailure)
        assertTrue(BackupManager.validateBackupJson("""{"schemaVersion":5,"mesocycles":[],"exercisePlans":[]}""").isFailure)
        assertFalse(BackupManager.validateBackupJson("[]").isSuccess)

        val baseSnapshot = MartinBackupSnapshot(
            schemaVersion = BackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = 1_000L,
            themeSettings = ThemeSettings(),
            mesocycles = listOf(
                MesocycleEntity(id = 1L, name = "M1", startDateEpochDay = 100L, activeWeek = 1, isActive = true)
            ),
            exercisePlans = listOf(
                ExercisePlanEntity(
                    id = 1L,
                    dayOfWeek = 1,
                    orderIndex = 1,
                    name = "Incline Press",
                    muscleGroup = MuscleGroup.CHEST,
                    setsCount = 3,
                    repRangeLabel = "8–10",
                    restSeconds = 120,
                    setupCue = ""
                )
            ),
            workoutSetLogs = emptyList(),
            cardioPlyoLogs = emptyList(),
            bodyRecoveryLogs = emptyList(),
            postLegFlushLogs = emptyList()
        )
        val codec = Json { encodeDefaults = true }

        // Unsupported future schemaVersion -> rejected
        val futureJson = codec.encodeToString(baseSnapshot.copy(schemaVersion = 99))
        assertTrue(BackupManager.validateBackupJson(futureJson).isFailure)

        // Zero active mesocycles -> rejected
        val noActiveJson = codec.encodeToString(
            baseSnapshot.copy(mesocycles = baseSnapshot.mesocycles.map { it.copy(isActive = false) })
        )
        assertTrue(BackupManager.validateBackupJson(noActiveJson).isFailure)

        // Valid minimal snapshot with active mesocycle -> succeeds
        val validJson = codec.encodeToString(baseSnapshot)
        assertTrue(BackupManager.validateBackupJson(validJson).isSuccess)
    }

    @Test
    fun `driveAutoBackupPolicy never retries ResolutionRequired and caps transient retries`() {
        assertEquals(
            ListenableWorker.Result.success(),
            DriveAutoBackupPolicy.mapOutcomeToWorkResult(
                outcome = DriveOperationOutcome.Success(Unit, "ok"),
                runAttemptCount = 0
            )
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            DriveAutoBackupPolicy.mapOutcomeToWorkResult(
                outcome = DriveOperationOutcome.ResolutionRequired(null),
                runAttemptCount = 0
            )
        )
        assertEquals(
            ListenableWorker.Result.retry(),
            DriveAutoBackupPolicy.mapOutcomeToWorkResult(
                outcome = DriveOperationOutcome.TransientFailure("HTTP 503"),
                runAttemptCount = 0
            )
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            DriveAutoBackupPolicy.mapOutcomeToWorkResult(
                outcome = DriveOperationOutcome.TransientFailure("HTTP 503"),
                runAttemptCount = DriveAutoBackupPolicy.MAX_RETRY_ATTEMPTS
            )
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            DriveAutoBackupPolicy.mapOutcomeToWorkResult(
                outcome = DriveOperationOutcome.PermanentFailure("HTTP 403"),
                runAttemptCount = 0
            )
        )
    }

    private class FakeDriveMetadataStore(
        initial: DriveBackupSettings
    ) : DriveBackupMetadataStore {
        private val state = MutableStateFlow(initial)
        override val settingsFlow: Flow<DriveBackupSettings> = state

        override suspend fun currentSettings(): DriveBackupSettings = state.value

        override suspend fun markConnected(accountEmail: String?, clearEmailIfNull: Boolean) {
            state.update { prev ->
                prev.copy(
                    driveConnected = true,
                    needsReconnect = false,
                    driveAccountEmail = when {
                        !accountEmail.isNullOrBlank() -> accountEmail.trim()
                        clearEmailIfNull -> ""
                        else -> prev.driveAccountEmail
                    },
                    lastCloudBackupStatus = if (prev.lastCloudBackupStatus == DriveBackupPreferences.STATUS_RECONNECT_REQUIRED) {
                        ""
                    } else {
                        prev.lastCloudBackupStatus
                    }
                )
            }
        }

        override suspend fun updateAccountEmail(accountEmail: String?) {
            val cleaned = accountEmail?.trim().orEmpty()
            if (cleaned.isNotEmpty()) {
                state.update { it.copy(driveAccountEmail = cleaned) }
            }
        }

        override suspend fun setAutoBackupOnWifiEnabled(enabled: Boolean) {
            state.update { it.copy(autoBackupOnWifiEnabled = enabled) }
        }

        override suspend fun recordBackupSuccess(epochMs: Long, status: String) {
            state.update {
                it.copy(
                    driveConnected = true,
                    needsReconnect = false,
                    lastCloudBackupEpochMs = epochMs,
                    lastCloudBackupStatus = status
                )
            }
        }

        override suspend fun syncRemoteBackupMetadata(newestEpochMs: Long?) {
            state.update { prev ->
                prev.copy(
                    needsReconnect = false,
                    lastCloudBackupEpochMs = newestEpochMs?.takeIf { it > 0L } ?: 0L,
                    lastCloudBackupStatus = if (prev.lastCloudBackupStatus == DriveBackupPreferences.STATUS_RECONNECT_REQUIRED) {
                        ""
                    } else {
                        prev.lastCloudBackupStatus
                    }
                )
            }
        }

        override suspend fun recordReconnectRequired(status: String) {
            state.update { it.copy(needsReconnect = true, lastCloudBackupStatus = status) }
        }

        override suspend fun recordBackupStatus(status: String) {
            state.update { it.copy(lastCloudBackupStatus = status) }
        }

        override suspend fun markDisconnected() {
            state.value = DriveBackupSettings()
        }
    }

    @Test
    fun `refreshRemoteBackupStatus backfills remote modifiedTime, preserves cache on 503, and handles empty list`() = runBlocking {
        assertNull(GoogleDriveBackupClient.parseModifiedTimeEpochMs("garbage"))

        var nextCode = 200
        var nextBody = """
            {
              "files": [
                {"id":"f1","name":"heracles_backup_2027-01-02_100000.json","modifiedTime":"2027-01-02T10:00:00.000Z","size":"2048"}
              ]
            }
        """.trimIndent()

        val fakeProvider = object : DriveTokenProvider {
            override suspend fun authorizeSilently(accountEmail: String?): DriveAuthOutcome =
                DriveAuthOutcome.Authorized("tok", "user@example.com")

            override fun parseConsentResult(data: Intent?): DriveAuthOutcome =
                DriveAuthOutcome.Failed("unused")

            override suspend fun clearToken(accessToken: String) = Unit
            override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) = Unit
        }

        val client = GoogleDriveBackupClient(
            httpClient = stubHttpClient { req -> jsonResponse(req, nextCode, nextBody) }
        )

        val fakeStore = FakeDriveMetadataStore(
            DriveBackupSettings(
                driveConnected = true,
                driveAccountEmail = "user@example.com",
                lastCloudBackupEpochMs = 0L
            )
        )
        val manager = DriveBackupManager(
            tokenProvider = fakeProvider,
            driveClient = client,
            backupManager = null,
            preferences = fakeStore,
            autoBackupScheduler = null
        )

        // Test A: remote snapshot populates cached modifiedTime when local cache is empty (0L)
        val expectedEpoch = Instant.parse("2027-01-02T10:00:00Z").toEpochMilli()
        val resA = manager.refreshRemoteBackupStatus(force = true)
        assertTrue(resA is DriveOperationOutcome.Success)
        assertEquals(1, (resA as DriveOperationOutcome.Success).data)
        assertEquals(expectedEpoch, fakeStore.currentSettings().lastCloudBackupEpochMs)
        assertTrue(manager.remoteSyncStatus.value.hasVerifiedRemote)
        assertEquals(1, manager.remoteSyncStatus.value.remoteSnapshotCount)
        assertFalse(manager.remoteSyncStatus.value.isChecking)

        // Test B: transient 503 preserves cached lastCloudBackupEpochMs
        nextCode = 503
        nextBody = """{"error":"unavailable"}"""
        val resB = manager.refreshRemoteBackupStatus(force = true)
        assertTrue(resB is DriveOperationOutcome.TransientFailure)
        assertEquals(expectedEpoch, fakeStore.currentSettings().lastCloudBackupEpochMs)
        assertFalse(manager.remoteSyncStatus.value.isChecking)

        // Test C: empty list on a fresh store marks verified with 0 snapshots
        val emptyStore = FakeDriveMetadataStore(
            DriveBackupSettings(
                driveConnected = true,
                driveAccountEmail = "user@example.com",
                lastCloudBackupEpochMs = 0L
            )
        )
        val emptyManager = DriveBackupManager(
            tokenProvider = fakeProvider,
            driveClient = client,
            backupManager = null,
            preferences = emptyStore,
            autoBackupScheduler = null
        )
        nextCode = 200
        nextBody = """{"files":[]}"""
        val resC = emptyManager.refreshRemoteBackupStatus(force = true)
        assertTrue(resC is DriveOperationOutcome.Success)
        assertEquals(0, (resC as DriveOperationOutcome.Success).data)
        assertEquals(0L, emptyStore.currentSettings().lastCloudBackupEpochMs)
        assertTrue(emptyManager.remoteSyncStatus.value.hasVerifiedRemote)
        assertEquals(0, emptyManager.remoteSyncStatus.value.remoteSnapshotCount)
        assertFalse(emptyManager.remoteSyncStatus.value.isChecking)
    }
}
