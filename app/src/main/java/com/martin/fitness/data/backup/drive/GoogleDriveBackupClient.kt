package com.martin.fitness.data.backup.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@Serializable
data class DriveFileMetadata(
    val id: String = "",
    val name: String = "",
    val modifiedTime: String = "",
    val size: String? = null
) {
    val sizeBytes: Long
        get() = size?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
}

@Serializable
data class DriveFileListResponse(
    val files: List<DriveFileMetadata> = emptyList()
)

@Serializable
data class DriveUploadMetadata(
    val name: String,
    val parents: List<String> = listOf("appDataFolder")
)

@Serializable
data class DriveAboutResponse(
    val user: DriveAboutUser? = null
)

@Serializable
data class DriveAboutUser(
    val emailAddress: String? = null
)

sealed interface DriveApiResult<out T> {
    data class Success<T>(val data: T) : DriveApiResult<T>
    data object Unauthorized401 : DriveApiResult<Nothing>
    data class TransientError(val httpCode: Int?, val message: String) : DriveApiResult<Nothing>
    data class PermanentError(val httpCode: Int, val message: String) : DriveApiResult<Nothing>
}

/**
 * Lightweight Google Drive REST API v3 client targeting `appDataFolder` built strictly on OkHttp +
 * kotlinx.serialization (zero `google-api-services-drive` / Guava bloat).
 *
 * Uses cancellable async OkHttp `enqueue(...)` calls so WorkManager / UI coroutine cancellation
 * immediately aborts the underlying socket without stalling `DriveBackupManager.syncMutex`.
 */
class GoogleDriveBackupClient(
    private val httpClient: OkHttpClient = defaultOkHttpClient(),
    private val apiBaseUrl: HttpUrl = DEFAULT_API_BASE_URL.toHttpUrl(),
    private val uploadBaseUrl: HttpUrl = DEFAULT_UPLOAD_BASE_URL.toHttpUrl()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun listSnapshots(
        accessToken: String,
        pageSize: Int = 20
    ): DriveApiResult<List<DriveFileMetadata>> = withContext(Dispatchers.IO) {
        val url = apiBaseUrl.newBuilder()
            .addPathSegments("drive/v3/files")
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "trashed=false and name contains '$BACKUP_FILE_PREFIX'")
            .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", pageSize.coerceIn(1, 50).toString())
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        executeAndMap(request) { body ->
            val parsed = json.decodeFromString<DriveFileListResponse>(body)
            parsed.files.filter { it.id.isNotBlank() }
        }
    }

    suspend fun uploadSnapshot(
        accessToken: String,
        fileName: String,
        jsonPayload: String,
        boundary: String = generateBoundary()
    ): DriveApiResult<DriveFileMetadata> = withContext(Dispatchers.IO) {
        val metadataJson = json.encodeToString(
            DriveUploadMetadata(
                name = fileName,
                parents = listOf("appDataFolder")
            )
        )
        var safeBoundary = boundary
        while (metadataJson.contains(safeBoundary) || jsonPayload.contains(safeBoundary)) {
            safeBoundary = generateBoundary()
        }

        val multipartBytes = buildMultipartRelatedBody(
            boundary = safeBoundary,
            metadataJson = metadataJson,
            payloadJson = jsonPayload
        )
        if (multipartBytes.size > MAX_MULTIPART_UPLOAD_BYTES) {
            return@withContext DriveApiResult.PermanentError(
                httpCode = 413,
                message = "Backup exceeds Google Drive's 5 MB multipart upload limit."
            )
        }

        val url = uploadBaseUrl.newBuilder()
            .addPathSegments("upload/drive/v3/files")
            .addQueryParameter("uploadType", "multipart")
            .addQueryParameter("fields", "id,name,modifiedTime,size")
            .build()
        val mediaType = "multipart/related; boundary=$safeBoundary".toMediaType()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBytes.toRequestBody(mediaType))
            .build()

        executeAndMap(request) { body ->
            json.decodeFromString<DriveFileMetadata>(body)
        }
    }

    suspend fun downloadSnapshot(
        accessToken: String,
        fileId: String
    ): DriveApiResult<String> = withContext(Dispatchers.IO) {
        val url = apiBaseUrl.newBuilder()
            .addPathSegments("drive/v3/files")
            .addPathSegment(fileId)
            .addQueryParameter("alt", "media")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        executeAndMap(request) { body -> body }
    }

    suspend fun deleteFile(
        accessToken: String,
        fileId: String
    ): DriveApiResult<Unit> = withContext(Dispatchers.IO) {
        val url = apiBaseUrl.newBuilder()
            .addPathSegments("drive/v3/files")
            .addPathSegment(fileId)
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()

        executeAndMap(request) { Unit }
    }

    suspend fun fetchAccountEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        val url = apiBaseUrl.newBuilder()
            .addPathSegments("drive/v3/about")
            .addQueryParameter("fields", "user(emailAddress)")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        when (val res = executeAndMap(request) { body ->
            json.decodeFromString<DriveAboutResponse>(body).user?.emailAddress
        }) {
            is DriveApiResult.Success -> res.data?.trim()?.takeIf { it.isNotEmpty() }
            else -> null
        }
    }

    private suspend fun <T> executeAndMap(
        request: Request,
        parser: (String) -> T
    ): DriveApiResult<T> = suspendCancellableCoroutine { cont ->
        val call = httpClient.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isActive) return
                cont.resume(
                    DriveApiResult.TransientError(
                        httpCode = null,
                        message = e.message ?: "Network error while contacting Google Drive."
                    )
                )
            }

            override fun onResponse(call: Call, response: Response) {
                val mapped: DriveApiResult<T> = try {
                    response.use { res ->
                        val code = res.code
                        val body = res.body?.string().orEmpty()
                        when {
                            res.isSuccessful -> {
                                try {
                                    DriveApiResult.Success(parser(body))
                                } catch (e: Throwable) {
                                    DriveApiResult.PermanentError(
                                        httpCode = code,
                                        message = "Unexpected Drive response format: ${e.message ?: "parse error"}"
                                    )
                                }
                            }

                            code == 401 -> DriveApiResult.Unauthorized401
                            code == 429 || code in 500..599 -> DriveApiResult.TransientError(
                                httpCode = code,
                                message = "Google Drive temporarily unavailable (HTTP $code)."
                            )

                            else -> DriveApiResult.PermanentError(
                                httpCode = code,
                                message = "Google Drive request failed (HTTP $code)."
                            )
                        }
                    }
                } catch (e: IOException) {
                    DriveApiResult.TransientError(
                        httpCode = null,
                        message = e.message ?: "Network error while reading Google Drive response."
                    )
                }
                if (cont.isActive) {
                    cont.resume(mapped)
                }
            }
        })
    }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://www.googleapis.com"
        const val DEFAULT_UPLOAD_BASE_URL = "https://www.googleapis.com"
        const val BACKUP_FILE_PREFIX = "heracles_backup_"
        const val MAX_CLOUD_SNAPSHOTS = 7
        const val MAX_MULTIPART_UPLOAD_BYTES = 5 * 1024 * 1024

        private val FILE_TIMESTAMP_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        fun generateBoundary(): String =
            "heracles_${UUID.randomUUID().toString().replace("-", "")}"

        fun buildBackupFileName(
            epochMs: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String {
            val stamp = Instant.ofEpochMilli(epochMs)
                .atZone(zoneId)
                .format(FILE_TIMESTAMP_FORMATTER)
            return "$BACKUP_FILE_PREFIX$stamp.json"
        }

        /**
         * Builds a strict RFC 2387 `multipart/related` body with `\r\n` CRLF framing.
         */
        fun buildMultipartRelatedBody(
            boundary: String,
            metadataJson: String,
            payloadJson: String
        ): ByteArray {
            val crlf = "\r\n"
            val body = buildString {
                append("--").append(boundary).append(crlf)
                append("Content-Type: application/json; charset=UTF-8").append(crlf)
                append(crlf)
                append(metadataJson).append(crlf)
                append("--").append(boundary).append(crlf)
                append("Content-Type: application/json; charset=UTF-8").append(crlf)
                append(crlf)
                append(payloadJson).append(crlf)
                append("--").append(boundary).append("--").append(crlf)
            }
            return body.toByteArray(Charsets.UTF_8)
        }

        /**
         * Pure pruning selector: retains the newest [keepCount] snapshots (comparing parsed
         * ISO-8601 [Instant] descending so mixed fractional-second precision orders accurately,
         * falling back to `name` descending) and returns older files to delete from `appDataFolder`.
         */
        fun selectSnapshotsToPrune(
            snapshots: List<DriveFileMetadata>,
            keepCount: Int = MAX_CLOUD_SNAPSHOTS
        ): List<DriveFileMetadata> {
            val safeKeep = keepCount.coerceAtLeast(1)
            if (snapshots.size <= safeKeep) return emptyList()
            val sortedNewestFirst = snapshots.sortedWith(
                compareByDescending<DriveFileMetadata> { parseModifiedInstant(it.modifiedTime) }
                    .thenByDescending { it.name }
                    .thenBy { it.id }
            )
            return sortedNewestFirst.drop(safeKeep)
        }

        fun parseModifiedTimeEpochMs(raw: String): Long? =
            runCatching { Instant.parse(raw.trim()).toEpochMilli() }
                .getOrNull()
                ?.takeIf { it > 0L }

        fun findNewestSnapshotEpochMs(snapshots: List<DriveFileMetadata>): Long? =
            snapshots
                .filter { it.id.isNotBlank() }
                .mapNotNull { parseModifiedTimeEpochMs(it.modifiedTime) }
                .maxOrNull()

        private fun parseModifiedInstant(raw: String): Instant =
            runCatching { Instant.parse(raw) }.getOrDefault(Instant.EPOCH)
    }
}
