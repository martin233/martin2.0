package com.martin.fitness.data.update

import android.content.Context
import android.os.Build
import com.martin.fitness.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class AppUpdater(
    private val context: Context,
    private val updatePreferences: UpdatePreferences,
    private val notificationHelper: AutoUpdateNotificationHelper
) {
    private val operationMutex = Mutex()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var lastKnownRelease: AppUpdateRelease? = null

    val settingsFlow: Flow<UpdateSettings> = updatePreferences.settingsFlow

    val repoOwner: String = BuildConfig.GITHUB_REPO_OWNER
    val repoName: String = BuildConfig.GITHUB_REPO_NAME
    val currentVersionName: String = BuildConfig.VERSION_NAME
    val currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong()

    private fun updatesDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    suspend fun setGithubToken(token: String) {
        updatePreferences.setGithubToken(token)
    }

    suspend fun setAutoDownloadOnWifi(enabled: Boolean) {
        updatePreferences.setAutoDownloadOnWifi(enabled)
    }

    suspend fun setSilentInstallEnabled(enabled: Boolean) {
        updatePreferences.setSilentInstallEnabled(enabled)
    }

    fun dismissUpdatePrompt() {
        val current = _downloadState.value
        if (current !is DownloadState.Downloading && current !is DownloadState.Installing) {
            _downloadState.value = DownloadState.Idle
        }
    }

    fun clearAllCachedApks() {
        ApkCacheManager.cleanupStaleApks(updatesDir(), keepFileName = null)
    }

    /**
     * Manual or launch check for updates. Works on any connection (metered or Wi-Fi).
     * If a verified APK for the latest release is already cached, skips straight to ReadyToInstall.
     */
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

            when (val fetch = fetchLatestRelease(prefs.githubToken.trim())) {
                is FetchResult.Success -> {
                    val release = fetch.release
                    if (release != null) {
                        lastKnownRelease = release
                    }
                    val verifiedCached = if (
                        release != null &&
                        VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)
                    ) {
                        findAndVerifyCachedApk(release)
                    } else {
                        null
                    }
                    _downloadState.value = UpdateStatePolicy.resolvePostCheckState(
                        release = release,
                        currentVersionName = currentVersionName,
                        verifiedCachedApk = verifiedCached,
                        silent = silent
                    )
                }

                is FetchResult.HttpError -> {
                    if (!silent) {
                        val hint = when (fetch.code) {
                            401 -> "Authentication failed (HTTP 401). Check your GitHub Read-Only PAT."
                            403 -> "Access denied or rate-limited (HTTP 403). Verify PAT Contents: Read-only scope."
                            404 -> "Release not found (HTTP 404). Private repos require a GitHub Read-Only PAT."
                            else -> "GitHub returned HTTP ${fetch.code}."
                        }
                        _downloadState.value = DownloadState.Error(hint)
                    }
                }

                is FetchResult.NetworkError -> {
                    if (!silent) {
                        _downloadState.value = DownloadState.Error(
                            "Unable to reach GitHub. Check your internet connection."
                        )
                    }
                }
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

    /**
     * Manual download entrypoint. Works on metered or Wi-Fi connections.
     * Reuses an already-downloaded verified APK immediately if present.
     */
    suspend fun downloadUpdate(release: AppUpdateRelease) = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) return@withContext
        try {
            lastKnownRelease = release

            // Instant reuse if already pre-downloaded by WorkManager and verified
            val cached = findAndVerifyCachedApk(release)
            if (cached != null) {
                _downloadState.value = DownloadState.ReadyToInstall(release = release, apkFile = cached)
                return@withContext
            }

            val token = updatePreferences.settingsFlow.first().githubToken.trim()
            val downloadedFile = downloadAndVerifyApk(
                release = release,
                token = token,
                emitProgress = true
            )
            if (downloadedFile != null) {
                _downloadState.value = DownloadState.ReadyToInstall(
                    release = release,
                    apkFile = downloadedFile
                )
            }
        } catch (e: IOException) {
            _downloadState.value = DownloadState.Error(
                message = "Download interrupted: ${e.message ?: "network error"}",
                release = release
            )
        } catch (e: Exception) {
            _downloadState.value = DownloadState.Error(
                message = e.message ?: "Failed to download update APK.",
                release = release
            )
        } finally {
            operationMutex.unlock()
        }
    }

    /**
     * Commits a verified cached APK via PackageInstaller.Session.
     */
    suspend fun installUpdate(
        release: AppUpdateRelease,
        apkFile: File
    ): InstallLaunchResult = withContext(Dispatchers.IO) {
        lastKnownRelease = release
        val settings = updatePreferences.settingsFlow.first()
        _downloadState.value = DownloadState.Installing(release = release, apkFile = apkFile)

        val result = ApkInstaller.commitPackageInstallerSession(
            context = context,
            apkFile = apkFile,
            releaseTag = release.tagName,
            currentVersionCode = currentVersionCode,
            silentInstallEnabled = settings.silentInstallEnabled
        )

        when (result) {
            is InstallLaunchResult.SessionCommitted -> {
                // Keep DownloadState.Installing until UpdateInstallReceiver reports back
            }
            InstallLaunchResult.PermissionRequired -> {
                _downloadState.value = DownloadState.ReadyToInstall(release = release, apkFile = apkFile)
            }
            is InstallLaunchResult.Failed -> {
                _downloadState.value = DownloadState.Error(message = result.reason, release = release)
            }
        }
        result
    }

    /**
     * Background WorkManager entrypoint: checks GitHub Releases on Wi-Fi, pre-downloads
     * and verifies the APK into cacheDir/updates/, and either commits PackageInstaller.Session
     * with USER_ACTION_NOT_REQUIRED (Android 12+ with permission) or posts the ready notification.
     *
     * Returns true when work completed cleanly (no WorkManager retry needed).
     */
    suspend fun runBackgroundAutoUpdate(): Boolean = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) return@withContext true
        try {
            val settings = updatePreferences.settingsFlow.first()
            if (!settings.autoDownloadOnWifi) return@withContext true

            val fetch = fetchLatestRelease(settings.githubToken.trim())
            val release = when (fetch) {
                is FetchResult.Success -> fetch.release
                is FetchResult.NetworkError -> return@withContext false // let WorkManager retry
                is FetchResult.HttpError -> return@withContext true
            } ?: return@withContext true

            if (!VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)) {
                ApkCacheManager.cleanupStaleApks(updatesDir(), keepFileName = null)
                return@withContext true
            }

            lastKnownRelease = release
            val verifiedApk = findAndVerifyCachedApk(release)
                ?: downloadAndVerifyApk(
                    release = release,
                    token = settings.githubToken.trim(),
                    emitProgress = false
                )
                ?: return@withContext true

            val canSilent = UpdateStatePolicy.shouldAttemptBackgroundSilentInstall(
                silentInstallEnabled = settings.silentInstallEnabled,
                sdkInt = Build.VERSION.SDK_INT,
                canRequestPackageInstalls = ApkInstaller.canRequestPackageInstalls(context)
            )

            if (canSilent) {
                val commitResult = ApkInstaller.commitPackageInstallerSession(
                    context = context,
                    apkFile = verifiedApk,
                    releaseTag = release.tagName,
                    currentVersionCode = currentVersionCode,
                    silentInstallEnabled = true
                )
                if (commitResult is InstallLaunchResult.Failed) {
                    // Fall back to notification so the user can install from the app
                    _downloadState.value = DownloadState.ReadyToInstall(release, verifiedApk)
                    notificationHelper.postUpdateReadyNotification(releaseTag = release.tagName)
                }
            } else {
                _downloadState.value = DownloadState.ReadyToInstall(release, verifiedApk)
                notificationHelper.postUpdateReadyNotification(releaseTag = release.tagName)
            }
            true
        } catch (_: IOException) {
            false
        } catch (_: Exception) {
            true
        } finally {
            operationMutex.unlock()
        }
    }

    /**
     * Called by UpdateInstallReceiver when PackageInstaller requests user confirmation.
     * Safeguard 1: Keep cached APK intact and restore ReadyToInstall so canceling the prompt
     * allows instant retry without re-downloading.
     */
    fun onInstallPendingUserAction(apkPath: String?) {
        val current = _downloadState.value
        val release = when (current) {
            is DownloadState.Installing -> current.release
            is DownloadState.ReadyToInstall -> current.release
            else -> lastKnownRelease
        }
        val file = when {
            current is DownloadState.Installing -> current.apkFile
            current is DownloadState.ReadyToInstall -> current.apkFile
            !apkPath.isNullOrBlank() -> File(apkPath)
            else -> null
        }
        if (release != null && file != null && file.exists() && file.length() > 0L) {
            _downloadState.value = DownloadState.ReadyToInstall(release = release, apkFile = file)
        }
    }

    fun onInstallSuccess() {
        _downloadState.value = DownloadState.Idle
    }

    fun onInstallFailed(
        message: String,
        apkPath: String?,
        keepCachedApk: Boolean
    ) {
        if (!keepCachedApk && !apkPath.isNullOrBlank()) {
            runCatching { File(apkPath).delete() }
        }
        val current = _downloadState.value
        val release = when (current) {
            is DownloadState.Installing -> current.release
            is DownloadState.ReadyToInstall -> current.release
            is DownloadState.Error -> current.release
            else -> lastKnownRelease
        }
        _downloadState.value = DownloadState.Error(message = message, release = release)
    }

    private fun findAndVerifyCachedApk(release: AppUpdateRelease): File? {
        val candidate = ApkCacheManager.findReusableCachedApk(
            updatesDir = updatesDir(),
            tagName = release.tagName,
            expectedSizeBytes = release.assetSizeBytes
        ) ?: return null

        val validation = ApkInstaller.verifyApk(
            context = context,
            apkFile = candidate,
            currentVersionCode = currentVersionCode
        )
        return when (validation) {
            UpdateStatePolicy.PackageArchiveValidation.Valid -> candidate
            is UpdateStatePolicy.PackageArchiveValidation.Invalid -> {
                runCatching { candidate.delete() }
                null
            }
        }
    }

    private fun downloadAndVerifyApk(
        release: AppUpdateRelease,
        token: String,
        emitProgress: Boolean
    ): File? {
        val dir = updatesDir()
        val targetApk = ApkCacheManager.apkFileForTag(dir, release.tagName)
        val tempApk = ApkCacheManager.partFileForTag(dir, release.tagName)
        runCatching { tempApk.delete() }

        val initialUrl = if (token.isNotEmpty()) {
            "https://api.github.com/repos/$repoOwner/$repoName/releases/assets/${release.assetId}"
        } else {
            release.browserDownloadUrl
        }
        val initialHost = URL(initialUrl).host

        if (emitProgress) {
            _downloadState.value = DownloadState.Downloading(
                release = release,
                progress = 0f,
                bytesDownloaded = 0L,
                totalBytes = release.assetSizeBytes
            )
        }

        val connection = openFollowingRedirectsSafely(
            initialUrl = initialUrl,
            initialHost = initialHost,
            token = token
        )

        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                if (emitProgress) {
                    _downloadState.value = DownloadState.Error(
                        message = "APK download failed (HTTP $status).",
                        release = release
                    )
                }
                return null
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
                        if (emitProgress) {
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
                    }
                    output.flush()
                }
            }

            if (!tempApk.renameTo(targetApk)) {
                tempApk.copyTo(targetApk, overwrite = true)
                runCatching { tempApk.delete() }
            }

            // Safeguard 3: Strict APK verification before caching/installing
            val validation = ApkInstaller.verifyApk(
                context = context,
                apkFile = targetApk,
                currentVersionCode = currentVersionCode
            )
            if (validation is UpdateStatePolicy.PackageArchiveValidation.Invalid) {
                runCatching { targetApk.delete() }
                if (emitProgress) {
                    _downloadState.value = DownloadState.Error(
                        message = validation.reason,
                        release = release
                    )
                }
                return null
            }

            // Remove older cached versions while preserving the verified target APK
            ApkCacheManager.cleanupStaleApks(dir, keepFileName = targetApk.name)
            return targetApk
        } finally {
            connection.disconnect()
        }
    }

    private sealed interface FetchResult {
        data class Success(val release: AppUpdateRelease?) : FetchResult
        data class HttpError(val code: Int) : FetchResult
        data class NetworkError(val error: IOException) : FetchResult
    }

    private fun fetchLatestRelease(token: String): FetchResult {
        val endpoint = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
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

        return try {
            val status = conn.responseCode
            if (status in 200..299) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                FetchResult.Success(GitHubReleaseParser.parseLatestApkRelease(body))
            } else {
                FetchResult.HttpError(status)
            }
        } catch (e: IOException) {
            FetchResult.NetworkError(e)
        } finally {
            conn.disconnect()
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
