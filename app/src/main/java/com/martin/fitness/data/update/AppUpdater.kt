package com.martin.fitness.data.update

import android.content.Context
import com.martin.fitness.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface OneTapUpdateOutcome {
    data class SessionCommitted(val sessionId: Int, val releaseTag: String) : OneTapUpdateOutcome
    data class PermissionRequired(val releaseTag: String) : OneTapUpdateOutcome
    data object AlreadyUpToDate : OneTapUpdateOutcome
    data class Failed(
        val releaseTag: String,
        val message: String,
        val canRetry: Boolean
    ) : OneTapUpdateOutcome
}

class AppUpdater(
    private val context: Context,
    private val updatePreferences: UpdatePreferences,
    private val notificationHelper: AutoUpdateNotificationHelper,
    private val okHttpClient: OkHttpClient
) {
    private val operationMutex = Mutex()
    private val noRedirectClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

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

    fun getLastKnownRelease(): AppUpdateRelease? = lastKnownRelease

    suspend fun setGithubToken(token: String) {
        updatePreferences.setGithubToken(token)
    }

    suspend fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        updatePreferences.setAutoCheckUpdatesEnabled(enabled)
    }

    suspend fun setAutoDownloadOnWifi(enabled: Boolean) {
        updatePreferences.setAutoDownloadOnWifi(enabled)
    }

    suspend fun setSilentInstallEnabled(enabled: Boolean) {
        updatePreferences.setSilentInstallEnabled(enabled)
    }

    suspend fun markVersionNotified(tagName: String) {
        updatePreferences.setLastNotifiedVersionTag(tagName)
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
     * Manual or launch check for updates. Reuses the existing GitHub Releases metadata &
     * semver comparison over the shared singleton `OkHttpClient`.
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
     * Periodic background check invoked by `UpdateCheckWorker`:
     * - Checks latest non-draft, non-prerelease GitHub Release with an `.apk` asset
     * - Suppresses duplicate notifications via persisted `lastNotifiedVersionTag`
     * - Posts `"Heracles vX.Y.Z available"` with `Update` & `Later` actions once per new release
     *
     * Returns `true` when completed cleanly (no WorkManager retry needed).
     */
    suspend fun runBackgroundReleaseCheck(): Boolean = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) return@withContext true
        try {
            val settings = updatePreferences.settingsFlow.first()
            if (!settings.autoCheckUpdatesEnabled) return@withContext true

            val fetch = fetchLatestRelease(settings.githubToken.trim())
            val release = when (fetch) {
                is FetchResult.Success -> fetch.release
                is FetchResult.NetworkError -> return@withContext false
                is FetchResult.HttpError -> return@withContext true
            } ?: return@withContext true

            if (!VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)) {
                ApkCacheManager.cleanupStaleApks(updatesDir(), keepFileName = null)
                return@withContext true
            }

            lastKnownRelease = release
            if (UpdateStatePolicy.shouldNotifyForRelease(
                    remoteTag = release.tagName,
                    currentVersionName = currentVersionName,
                    lastNotifiedVersionTag = settings.lastNotifiedVersionTag
                )
            ) {
                updatePreferences.setLastNotifiedVersionTag(release.tagName)
                notificationHelper.postUpdateAvailableNotification(release)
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
     * Unified 1-tap download + `PackageInstaller.Session` pipeline shared by `UpdateInstallWorker`
     * (notification `Update`/`Retry` actions AND manual Settings/sheet `Update` buttons).
     */
    suspend fun downloadAndCommitPackageInstaller(
        explicitRelease: AppUpdateRelease? = null,
        onProgress: (releaseTag: String, percent: Int, isInstalling: Boolean) -> Unit = { _, _, _ -> }
    ): OneTapUpdateOutcome = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) {
            val tag = explicitRelease?.tagName ?: lastKnownRelease?.tagName.orEmpty()
            return@withContext OneTapUpdateOutcome.Failed(
                releaseTag = tag,
                message = "Another update operation is already in progress.",
                canRetry = true
            )
        }
        try {
            val settings = updatePreferences.settingsFlow.first()
            val token = settings.githubToken.trim()

            // Resolve target release if not passed explicitly (e.g., Retry action after process restart)
            val release = explicitRelease ?: lastKnownRelease ?: when (val fetch = fetchLatestRelease(token)) {
                is FetchResult.Success -> fetch.release
                is FetchResult.HttpError -> {
                    val msg = "Unable to fetch release metadata (HTTP ${fetch.code})."
                    _downloadState.value = DownloadState.Error(msg)
                    return@withContext OneTapUpdateOutcome.Failed("", msg, canRetry = true)
                }
                is FetchResult.NetworkError -> {
                    val msg = "Unable to reach GitHub. Check your internet connection."
                    _downloadState.value = DownloadState.Error(msg)
                    return@withContext OneTapUpdateOutcome.Failed("", msg, canRetry = true)
                }
            }

            if (release == null) {
                val msg = "Latest release does not include an .apk asset."
                _downloadState.value = DownloadState.Error(msg)
                return@withContext OneTapUpdateOutcome.Failed("", msg, canRetry = false)
            }

            if (!VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)) {
                _downloadState.value = DownloadState.UpToDate
                return@withContext OneTapUpdateOutcome.AlreadyUpToDate
            }

            lastKnownRelease = release

            if (!ApkInstaller.canRequestPackageInstalls(context)) {
                _downloadState.value = DownloadState.Available(release)
                return@withContext OneTapUpdateOutcome.PermissionRequired(release.tagName)
            }

            // Reuse verified cached APK if already present, otherwise stream download with 0..100% progress
            val verifiedApk = findAndVerifyCachedApk(release) ?: run {
                onProgress(release.tagName, 0, false)
                downloadAndVerifyApk(
                    release = release,
                    token = token,
                    emitProgress = true,
                    onPercentChanged = { pct -> onProgress(release.tagName, pct, false) }
                )
            } ?: run {
                val errMsg = (_downloadState.value as? DownloadState.Error)?.message
                    ?: "Failed to download or verify Heracles ${release.tagName}."
                return@withContext OneTapUpdateOutcome.Failed(
                    releaseTag = release.tagName,
                    message = errMsg,
                    canRetry = true
                )
            }

            _downloadState.value = DownloadState.Installing(release = release, apkFile = verifiedApk)
            onProgress(release.tagName, 100, true)

            when (val commitResult = ApkInstaller.commitPackageInstallerSession(
                context = context,
                apkFile = verifiedApk,
                releaseTag = release.tagName,
                currentVersionCode = currentVersionCode,
                silentInstallEnabled = resolveSilentInstallEnabled(settings)
            )) {
                is InstallLaunchResult.SessionCommitted -> {
                    OneTapUpdateOutcome.SessionCommitted(
                        sessionId = commitResult.sessionId,
                        releaseTag = release.tagName
                    )
                }
                InstallLaunchResult.PermissionRequired -> {
                    _downloadState.value = DownloadState.ReadyToInstall(release = release, apkFile = verifiedApk)
                    OneTapUpdateOutcome.PermissionRequired(release.tagName)
                }
                is InstallLaunchResult.Failed -> {
                    _downloadState.value = DownloadState.Error(message = commitResult.reason, release = release)
                    OneTapUpdateOutcome.Failed(
                        releaseTag = release.tagName,
                        message = commitResult.reason,
                        canRetry = true
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IOException) {
            val tag = explicitRelease?.tagName ?: lastKnownRelease?.tagName.orEmpty()
            val msg = "Download interrupted: ${e.message ?: "network error"}"
            _downloadState.value = DownloadState.Error(msg, release = explicitRelease ?: lastKnownRelease)
            OneTapUpdateOutcome.Failed(tag, msg, canRetry = true)
        } catch (e: Exception) {
            val tag = explicitRelease?.tagName ?: lastKnownRelease?.tagName.orEmpty()
            val msg = e.message ?: "Failed to install update."
            _downloadState.value = DownloadState.Error(msg, release = explicitRelease ?: lastKnownRelease)
            OneTapUpdateOutcome.Failed(tag, msg, canRetry = true)
        } finally {
            operationMutex.unlock()
        }
    }

    /**
     * Direct in-process commit for an already-verified cached APK (delegates to the same
     * `ApkInstaller.commitPackageInstallerSession` path).
     */
    suspend fun installUpdate(
        release: AppUpdateRelease,
        apkFile: File
    ): InstallLaunchResult = withContext(Dispatchers.IO) {
        val settings = updatePreferences.settingsFlow.first()
        lastKnownRelease = release
        _downloadState.value = DownloadState.Installing(release = release, apkFile = apkFile)

        val result = ApkInstaller.commitPackageInstallerSession(
            context = context,
            apkFile = apkFile,
            releaseTag = release.tagName,
            currentVersionCode = currentVersionCode,
            silentInstallEnabled = resolveSilentInstallEnabled(settings)
        )

        when (result) {
            is InstallLaunchResult.SessionCommitted -> Unit
            InstallLaunchResult.PermissionRequired -> {
                _downloadState.value = DownloadState.ReadyToInstall(release = release, apkFile = apkFile)
            }
            is InstallLaunchResult.Failed -> {
                _downloadState.value = DownloadState.Error(message = result.reason, release = release)
            }
        }
        result
    }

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

    private suspend fun downloadAndVerifyApk(
        release: AppUpdateRelease,
        token: String,
        emitProgress: Boolean,
        onPercentChanged: (Int) -> Unit = {}
    ): File? {
        val dir = updatesDir()
        val targetApk = ApkCacheManager.apkFileForTag(dir, release.tagName)
        val tempApk = ApkCacheManager.partFileForTag(dir, release.tagName)
        runCatching { tempApk.delete() }

        val initialUrl = if (token.isNotEmpty() && release.assetId > 0L) {
            "https://api.github.com/repos/$repoOwner/$repoName/releases/assets/${release.assetId}"
        } else {
            release.browserDownloadUrl
        }
        val initialHost = initialUrl.toHttpUrlOrNull()?.host.orEmpty()

        if (emitProgress) {
            _downloadState.value = DownloadState.Downloading(
                release = release,
                progress = 0f,
                bytesDownloaded = 0L,
                totalBytes = release.assetSizeBytes
            )
        }

        val response = executeFollowingRedirectsSafely(
            client = noRedirectClient,
            initialUrl = initialUrl,
            initialHost = initialHost,
            token = token,
            userAgent = "Heracles-Android/$currentVersionName"
        )

        try {
            response.use { resp ->
                if (!resp.isSuccessful) {
                    if (emitProgress) {
                        _downloadState.value = DownloadState.Error(
                            message = "APK download failed (HTTP ${resp.code}).",
                            release = release
                        )
                    }
                    return null
                }

                val body = resp.body ?: run {
                    if (emitProgress) {
                        _downloadState.value = DownloadState.Error(
                            message = "APK download returned an empty response.",
                            release = release
                        )
                    }
                    return null
                }

                val contentLength = body.contentLength().takeIf { it > 0L } ?: release.assetSizeBytes
                var downloaded = 0L
                var lastEmitMs = 0L
                var lastNotifPercent = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempApk).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            val progress = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val pct = (progress * 100f).toInt().coerceIn(0, 100)
                            if (emitProgress && (now - lastEmitMs >= 80L || (contentLength > 0L && downloaded >= contentLength))) {
                                lastEmitMs = now
                                _downloadState.value = DownloadState.Downloading(
                                    release = release,
                                    progress = progress,
                                    bytesDownloaded = downloaded,
                                    totalBytes = contentLength
                                )
                            }
                            if (pct != lastNotifPercent && (pct - lastNotifPercent >= 4 || pct == 100)) {
                                lastNotifPercent = pct
                                onPercentChanged(pct)
                            }
                        }
                        output.flush()
                    }
                }

                if (!tempApk.renameTo(targetApk)) {
                    tempApk.copyTo(targetApk, overwrite = true)
                    runCatching { tempApk.delete() }
                }

                // Strict non-empty + PK zip header + package/versionCode/signer verification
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

                ApkCacheManager.cleanupStaleApks(dir, keepFileName = targetApk.name)
                return targetApk
            }
        } catch (ce: CancellationException) {
            runCatching { tempApk.delete() }
            throw ce
        }
    }

    private sealed interface FetchResult {
        data class Success(val release: AppUpdateRelease?) : FetchResult
        data class HttpError(val code: Int) : FetchResult
        data class NetworkError(val error: IOException) : FetchResult
    }

    private suspend fun fetchLatestRelease(token: String): FetchResult {
        val endpoint = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
        val requestBuilder = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
            .header("User-Agent", "Heracles-Android/$currentVersionName")
            .get()
        if (token.isNotEmpty()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        return try {
            okHttpClient.newCall(requestBuilder.build()).awaitResponse().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    FetchResult.Success(GitHubReleaseParser.parseLatestApkRelease(body))
                } else {
                    FetchResult.HttpError(resp.code)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IOException) {
            FetchResult.NetworkError(e)
        }
    }

    companion object {
        private const val GITHUB_API_VERSION = "2022-11-28"
        private const val MAX_REDIRECTS = 6
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private const val SILENT_CHECK_THROTTLE_MS = 12L * 60L * 60L * 1000L

        internal fun resolveSilentInstallEnabled(settings: UpdateSettings): Boolean =
            settings.silentInstallEnabled

        internal fun buildRedirectAwareDownloadRequest(
            targetUrl: String,
            initialHost: String,
            token: String,
            userAgent: String = "Heracles-Android"
        ): Request {
            val parsed = targetUrl.toHttpUrlOrNull()
                ?: throw IOException("Invalid APK download URL.")
            val sameHostAsInitial = parsed.host.equals(initialHost, ignoreCase = true)
            val reqBuilder = Request.Builder()
                .url(parsed)
                .header("User-Agent", userAgent)
                .get()
            if (sameHostAsInitial && token.isNotEmpty()) {
                reqBuilder
                    .header("Accept", "application/octet-stream")
                    .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
                    .header("Authorization", "Bearer $token")
            }
            return reqBuilder.build()
        }

        /**
         * Explicitly follows HTTP redirects via OkHttp (cooperatively cancellable) while stripping
         * the `Authorization` header whenever redirected to a different host (e.g., GitHub API ->
         * signed S3 asset URL).
         */
        internal suspend fun executeFollowingRedirectsSafely(
            client: OkHttpClient,
            initialUrl: String,
            initialHost: String,
            token: String,
            userAgent: String = "Heracles-Android"
        ): Response {
            var currentUrl = initialUrl
            repeat(MAX_REDIRECTS) {
                currentCoroutineContext().ensureActive()
                val req = buildRedirectAwareDownloadRequest(
                    targetUrl = currentUrl,
                    initialHost = initialHost,
                    token = token,
                    userAgent = userAgent
                )
                val resp = client.newCall(req).awaitResponse()
                if (resp.code in REDIRECT_CODES) {
                    val location = resp.header("Location")
                    resp.close()
                    if (location.isNullOrBlank()) {
                        throw IOException("Redirect response missing Location header.")
                    }
                    val resolved = req.url.resolve(location)
                        ?: throw IOException("Invalid redirect target.")
                    currentUrl = resolved.toString()
                } else {
                    return resp
                }
            }
            throw IOException("Too many redirects while downloading APK.")
        }

        private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cancel() }
            enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) {
                        cont.resume(response)
                    } else {
                        response.close()
                    }
                }
            })
        }
    }
}
