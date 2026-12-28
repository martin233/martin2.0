package com.martin.fitness.data.update

import android.content.Context
import com.martin.fitness.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class AppUpdater(
    private val context: Context,
    private val updatePreferences: UpdatePreferences
) {
    private val operationMutex = Mutex()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    val settingsFlow: Flow<UpdateSettings> = updatePreferences.settingsFlow

    val repoOwner: String = BuildConfig.GITHUB_REPO_OWNER
    val repoName: String = BuildConfig.GITHUB_REPO_NAME
    val currentVersionName: String = BuildConfig.VERSION_NAME

    suspend fun setGithubToken(token: String) {
        updatePreferences.setGithubToken(token)
    }

    fun dismissUpdatePrompt() {
        val current = _downloadState.value
        if (current !is DownloadState.Downloading) {
            _downloadState.value = DownloadState.Idle
        }
    }

    suspend fun checkForUpdates(silent: Boolean = false) = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) return@withContext
        try {
            val prefs = updatePreferences.settingsFlow.first()
            val now = System.currentTimeMillis()
            if (silent && (now - prefs.lastSilentCheckMillis) < SILENT_CHECK_THROTTLE_MS) {
                return@withContext
            }
            if (silent) {
                updatePreferences.setLastSilentCheckMillis(now)
            } else {
                _downloadState.value = DownloadState.Checking
            }

            val endpoint = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
            val token = prefs.githubToken.trim()

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
                setRequestProperty("User-Agent", "Martin2.0-Android/$currentVersionName")
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            try {
                val status = conn.responseCode
                if (status in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = GitHubReleaseParser.parseLatestApkRelease(body)
                    if (release == null) {
                        if (!silent) {
                            _downloadState.value = DownloadState.Error("Latest release does not include an .apk asset.")
                        }
                    } else if (VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)) {
                        _downloadState.value = DownloadState.Available(release)
                    } else {
                        _downloadState.value = if (silent) DownloadState.Idle else DownloadState.UpToDate
                    }
                } else if (!silent) {
                    val hint = when (status) {
                        401 -> "Authentication failed (HTTP 401). Check your GitHub Read-Only PAT."
                        403 -> "Access denied or rate-limited (HTTP 403). Verify PAT Contents: Read-only scope."
                        404 -> "Release not found (HTTP 404). Private repos require a GitHub Read-Only PAT."
                        else -> "GitHub returned HTTP $status."
                    }
                    _downloadState.value = DownloadState.Error(hint)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: IOException) {
            if (!silent) {
                _downloadState.value = DownloadState.Error(
                    "Unable to reach GitHub. Check your internet connection."
                )
            }
        } catch (e: Exception) {
            if (!silent) {
                _downloadState.value = DownloadState.Error(
                    e.message ?: "Unexpected error checking for updates."
                )
            }
        } finally {
            operationMutex.unlock()
        }
    }

    suspend fun downloadUpdate(release: AppUpdateRelease) = withContext(Dispatchers.IO) {
        operationMutex.withLock {
            try {
                val token = updatePreferences.settingsFlow.first().githubToken.trim()
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }

                // Clean up any old cached APKs before downloading
                updatesDir.listFiles()?.forEach { old ->
                    runCatching { old.delete() }
                }

                val targetApk = File(updatesDir, "martin2-update.apk")
                val tempApk = File(updatesDir, "martin2-update.apk.part")

                val initialUrl = if (token.isNotEmpty()) {
                    "https://api.github.com/repos/$repoOwner/$repoName/releases/assets/${release.assetId}"
                } else {
                    release.browserDownloadUrl
                }
                val initialHost = URL(initialUrl).host

                _downloadState.value = DownloadState.Downloading(
                    release = release,
                    progress = 0f,
                    bytesDownloaded = 0L,
                    totalBytes = release.assetSizeBytes
                )

                val connection = openFollowingRedirectsSafely(
                    initialUrl = initialUrl,
                    initialHost = initialHost,
                    token = token
                )

                try {
                    val status = connection.responseCode
                    if (status !in 200..299) {
                        _downloadState.value = DownloadState.Error("APK download failed (HTTP $status).")
                        return@withLock
                    }

                    val contentLength = connection.contentLengthLong.takeIf { it > 0L }
                        ?: release.assetSizeBytes
                    var downloaded = 0L
                    var lastEmitMs = 0L

                    connection.inputStream.use { input ->
                        FileOutputStream(tempApk).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 80L || (contentLength > 0L && downloaded >= contentLength)) {
                                    lastEmitMs = now
                                    val progress = if (contentLength > 0L) {
                                        (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    _downloadState.value = DownloadState.Downloading(
                                        release = release,
                                        progress = progress,
                                        bytesDownloaded = downloaded,
                                        totalBytes = contentLength
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!tempApk.renameTo(targetApk)) {
                        tempApk.copyTo(targetApk, overwrite = true)
                        tempApk.delete()
                    }

                    _downloadState.value = DownloadState.ReadyToInstall(
                        release = release,
                        apkFile = targetApk
                    )
                } finally {
                    connection.disconnect()
                }
            } catch (e: IOException) {
                _downloadState.value = DownloadState.Error(
                    "Download interrupted: ${e.message ?: "network error"}"
                )
            } catch (e: Exception) {
                _downloadState.value = DownloadState.Error(
                    e.message ?: "Failed to download update APK."
                )
            }
        }
    }

    /**
     * Explicitly follows HTTP redirects while stripping the Authorization header whenever
     * redirected to a different host (e.g., GitHub API -> AWS S3 signed URL).
     */
    private fun openFollowingRedirectsSafely(
        initialUrl: String,
        initialHost: String,
        token: String
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val urlObj = URL(currentUrl)
            val sameHostAsInitial = urlObj.host.equals(initialHost, ignoreCase = true)
            val conn = (urlObj.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Martin2.0-Android/$currentVersionName")
                if (sameHostAsInitial && token.isNotEmpty()) {
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect response missing Location header.")
                }
                currentUrl = URL(urlObj, location).toString()
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while downloading APK.")
    }

    companion object {
        private const val GITHUB_API_VERSION = "2022-11-28"
        private const val MAX_REDIRECTS = 6
        private const val SILENT_CHECK_THROTTLE_MS = 12L * 60L * 60L * 1000L
    }
}
