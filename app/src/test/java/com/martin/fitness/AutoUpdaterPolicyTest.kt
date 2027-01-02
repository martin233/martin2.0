package com.martin.fitness

import com.martin.fitness.data.update.ApkCacheManager
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.data.update.GitHubAssetDto
import com.martin.fitness.data.update.GitHubReleaseDto
import com.martin.fitness.data.update.GitHubReleaseParser
import com.martin.fitness.data.update.UpdateSettings
import com.martin.fitness.data.update.UpdateStatePolicy
import com.martin.fitness.data.update.VersionComparator
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AutoUpdaterPolicyTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleRelease(tag: String = "v1.9.3", size: Long = 16L): AppUpdateRelease =
        AppUpdateRelease(
            tagName = tag,
            title = "Martin 2.0 $tag",
            changelog = "- Auto-updater upgrade",
            assetId = 12345L,
            assetName = "app-release.apk",
            assetSizeBytes = size,
            browserDownloadUrl = "https://example.com/app-release.apk"
        )

    @Test
    fun apkCacheManager_reusesMatchingNonEmptyApkAndRejectsEmptyOrMismatchedSize() {
        val dir = tempFolder.newFolder("updates")
        val target = ApkCacheManager.apkFileForTag(dir, "v1.9.3")
        target.writeBytes(ByteArray(16) { 0x42 })

        // Matching tag + exact size -> reusable
        val reused = ApkCacheManager.findReusableCachedApk(dir, "v1.9.3", expectedSizeBytes = 16L)
        assertNotNull(reused)
        assertEquals(target.absolutePath, reused!!.absolutePath)

        // Expected size unknown (0) -> still reusable when non-empty
        assertNotNull(ApkCacheManager.findReusableCachedApk(dir, "v1.9.3", expectedSizeBytes = 0L))

        // Size mismatch -> rejected
        assertNull(ApkCacheManager.findReusableCachedApk(dir, "v1.9.3", expectedSizeBytes = 32L))

        // Empty file -> rejected
        target.writeBytes(ByteArray(0))
        assertNull(ApkCacheManager.findReusableCachedApk(dir, "v1.9.3", expectedSizeBytes = 0L))
    }

    @Test
    fun apkCacheManager_cleanupPreservesTargetOrWipesAllOnSuccess() {
        val dir = tempFolder.newFolder("updates_cleanup")
        val oldApk = ApkCacheManager.apkFileForTag(dir, "v1.9.1").apply { writeText("old") }
        val partial = ApkCacheManager.partFileForTag(dir, "v1.9.3").apply { writeText("part") }
        val currentApk = ApkCacheManager.apkFileForTag(dir, "v1.9.3").apply { writeText("current") }
        val unrelated = File(dir, "readme.txt").apply { writeText("keep") }

        val deletedStale = ApkCacheManager.cleanupStaleApks(dir, keepFileName = currentApk.name)
        assertEquals(2, deletedStale)
        assertFalse(oldApk.exists())
        assertFalse(partial.exists())
        assertTrue(currentApk.exists())
        assertTrue(unrelated.exists())

        // Full wipe on STATUS_SUCCESS / MY_PACKAGE_REPLACED
        val deletedAll = ApkCacheManager.cleanupStaleApks(dir, keepFileName = null)
        assertEquals(1, deletedAll)
        assertFalse(currentApk.exists())
        assertTrue(unrelated.exists())
    }

    @Test
    fun apkCacheManager_sanitizesSpecialCharactersInTagNames() {
        val dir = tempFolder.newFolder("updates_tags")
        val file = ApkCacheManager.apkFileForTag(dir, "release/v1.9.3+hotfix")
        assertEquals("martin2-update-release_v1.9.3_hotfix.apk", file.name)
    }

    @Test
    fun updateStatePolicy_resolvePostCheckStateReusesCachedApkOrTransitionsCleanly() {
        val dir = tempFolder.newFolder("updates_state")
        val cachedFile = ApkCacheManager.apkFileForTag(dir, "v1.9.3").apply { writeText("apk-bytes") }
        val release = sampleRelease(tag = "v1.9.3", size = cachedFile.length())

        // Newer release + verified cached APK -> straight to ReadyToInstall (zero download wait)
        val ready = UpdateStatePolicy.resolvePostCheckState(
            release = release,
            currentVersionName = "1.9.2",
            verifiedCachedApk = cachedFile,
            silent = false
        )
        assertTrue(ready is DownloadState.ReadyToInstall)
        assertEquals(cachedFile, (ready as DownloadState.ReadyToInstall).apkFile)

        // Newer release without cached APK -> Available
        val available = UpdateStatePolicy.resolvePostCheckState(
            release = release,
            currentVersionName = "1.9.2",
            verifiedCachedApk = null,
            silent = false
        )
        assertTrue(available is DownloadState.Available)

        // Same version -> UpToDate (manual) or Idle (silent)
        assertEquals(
            DownloadState.UpToDate,
            UpdateStatePolicy.resolvePostCheckState(release, "1.9.3", null, silent = false)
        )
        assertEquals(
            DownloadState.Idle,
            UpdateStatePolicy.resolvePostCheckState(release, "1.9.3", null, silent = true)
        )

        // Missing APK asset -> Error (manual) or Idle (silent)
        assertTrue(
            UpdateStatePolicy.resolvePostCheckState(null, "1.9.2", null, silent = false) is DownloadState.Error
        )
        assertEquals(
            DownloadState.Idle,
            UpdateStatePolicy.resolvePostCheckState(null, "1.9.2", null, silent = true)
        )
    }

    @Test
    fun updateStatePolicy_strictPackageVersionAndSignerVerification() {
        val valid = UpdateStatePolicy.validatePackageArchive(
            expectedPackageName = "com.martin.fitness",
            archivePackageName = "com.martin.fitness",
            currentVersionCode = 25L,
            archiveVersionCode = 26L,
            installedSignerDigests = setOf("abc123"),
            archiveSignerDigests = setOf("abc123")
        )
        assertEquals(UpdateStatePolicy.PackageArchiveValidation.Valid, valid)

        // Wrong package name
        val wrongPkg = UpdateStatePolicy.validatePackageArchive(
            expectedPackageName = "com.martin.fitness",
            archivePackageName = "com.other.app",
            currentVersionCode = 25L,
            archiveVersionCode = 26L
        )
        assertTrue(wrongPkg is UpdateStatePolicy.PackageArchiveValidation.Invalid)

        // Downgrade or same versionCode
        val notNewer = UpdateStatePolicy.validatePackageArchive(
            expectedPackageName = "com.martin.fitness",
            archivePackageName = "com.martin.fitness",
            currentVersionCode = 26L,
            archiveVersionCode = 26L
        )
        assertTrue(notNewer is UpdateStatePolicy.PackageArchiveValidation.Invalid)

        // Signing certificate mismatch
        val wrongSigner = UpdateStatePolicy.validatePackageArchive(
            expectedPackageName = "com.martin.fitness",
            archivePackageName = "com.martin.fitness",
            currentVersionCode = 25L,
            archiveVersionCode = 26L,
            installedSignerDigests = setOf("abc123"),
            archiveSignerDigests = setOf("deadbeef")
        )
        assertTrue(wrongSigner is UpdateStatePolicy.PackageArchiveValidation.Invalid)
    }

    @Test
    fun updateStatePolicy_silentInstallMatrixAndPendingCachePreservation() {
        // Android 12+ (API 31+) + toggle on + permission granted -> background silent install allowed
        assertTrue(
            UpdateStatePolicy.shouldAttemptBackgroundSilentInstall(
                silentInstallEnabled = true,
                sdkInt = 31,
                canRequestPackageInstalls = true
            )
        )
        // Missing permission -> false
        assertFalse(
            UpdateStatePolicy.shouldAttemptBackgroundSilentInstall(
                silentInstallEnabled = true,
                sdkInt = 35,
                canRequestPackageInstalls = false
            )
        )
        // Android 11 (API 30) -> false
        assertFalse(
            UpdateStatePolicy.shouldAttemptBackgroundSilentInstall(
                silentInstallEnabled = true,
                sdkInt = 30,
                canRequestPackageInstalls = true
            )
        )
        // Safeguard 1: Keep cached APK on STATUS_PENDING_USER_ACTION; only wipe on STATUS_SUCCESS
        assertFalse(
            UpdateStatePolicy.shouldDeleteCachedApkOnInstallStatus(UpdateStatePolicy.STATUS_PENDING_USER_ACTION)
        )
        assertTrue(
            UpdateStatePolicy.shouldDeleteCachedApkOnInstallStatus(UpdateStatePolicy.STATUS_SUCCESS)
        )
        assertTrue(
            UpdateStatePolicy.mapPackageInstallerFailure(UpdateStatePolicy.STATUS_FAILURE_ABORTED, null)
                .contains("canceled", ignoreCase = true)
        )
    }

    @Test
    fun duplicateNotificationSuppression_skipsSameVersion_andFiresOnNewerVersion() {
        // First time seeing v2.1.0 while on 2.0.1 -> notify
        assertTrue(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "v2.1.0",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = ""
            )
        )

        // Already notified for v2.1.0 -> suppress duplicate notification (case/prefix insensitive)
        assertFalse(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "v2.1.0",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = "v2.1.0"
            )
        )
        assertFalse(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "2.1.0",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = "v2.1.0"
            )
        )

        // Newer release v2.2.0 publishes -> fires automatically
        assertTrue(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "v2.2.0",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = "v2.1.0"
            )
        )

        // Same or older than installed version -> never notify
        assertFalse(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "v2.0.1",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = ""
            )
        )
        assertFalse(
            UpdateStatePolicy.shouldNotifyForRelease(
                remoteTag = "v2.0.0",
                currentVersionName = "2.0.1",
                lastNotifiedVersionTag = ""
            )
        )
    }

    @Test
    fun releaseAssetSelection_andSemverDetection_skipsDraftsPrereleasesAndMissingApks() {
        // Valid production release with APK asset
        val prodJson = """
            {
              "tag_name": "v2.1.0",
              "name": "Heracles v2.1.0",
              "body": "## Heracles v2.1.0\n- **1-tap self-updater** with PackageInstaller",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"id": 1, "name": "checksums.txt", "size": 64, "browser_download_url": "https://example.com/c.txt"},
                {"id": 2, "name": "app-release.apk", "size": 3800000, "browser_download_url": "https://example.com/app-release.apk"}
              ]
            }
        """.trimIndent()
        val parsed = GitHubReleaseParser.parseLatestApkRelease(prodJson)
        assertNotNull(parsed)
        assertEquals("v2.1.0", parsed!!.tagName)
        assertEquals("app-release.apk", parsed.assetName)
        assertTrue(VersionComparator.isUpdateAvailable(parsed.tagName, "2.0.1"))
        assertEquals(
            "1-tap self-updater with PackageInstaller",
            UpdateStatePolicy.extractReleaseSummaryLine(parsed.changelog)
        )

        // Draft release -> skipped
        val draft = GitHubReleaseDto(
            tagName = "v2.2.0",
            draft = true,
            prerelease = false,
            assets = listOf(GitHubAssetDto(10, "app-release.apk", 1000L, "https://example.com/a.apk"))
        )
        assertNull(GitHubReleaseParser.selectApkRelease(draft))

        // Prerelease -> skipped
        val pre = GitHubReleaseDto(
            tagName = "v2.2.0-rc1",
            draft = false,
            prerelease = true,
            assets = listOf(GitHubAssetDto(11, "app-release.apk", 1000L, "https://example.com/a.apk"))
        )
        assertNull(GitHubReleaseParser.selectApkRelease(pre))

        // Missing APK asset -> skipped
        val noApk = GitHubReleaseDto(
            tagName = "v2.2.0",
            draft = false,
            prerelease = false,
            assets = listOf(GitHubAssetDto(12, "notes.txt", 128L, "https://example.com/notes.txt"))
        )
        assertNull(GitHubReleaseParser.selectApkRelease(noApk))

        // Empty changelog falls back to "Tap Update to install."
        assertEquals("Tap Update to install.", UpdateStatePolicy.extractReleaseSummaryLine("   "))

        // PK zip header check
        assertTrue(UpdateStatePolicy.hasValidApkZipHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertFalse(UpdateStatePolicy.hasValidApkZipHeader(byteArrayOf(0x3C, 0x68)))
        assertFalse(UpdateStatePolicy.hasValidApkZipHeader(byteArrayOf(0x50)))
    }

    @Test
    fun packageInstallerStatusClassification_handlesPendingSuccessConflictAndStorage() {
        assertEquals(
            UpdateStatePolicy.PackageInstallerOutcome.PendingUserAction,
            UpdateStatePolicy.classifyPackageInstallerStatus(UpdateStatePolicy.STATUS_PENDING_USER_ACTION, null)
        )
        assertEquals(
            UpdateStatePolicy.PackageInstallerOutcome.Success,
            UpdateStatePolicy.classifyPackageInstallerStatus(UpdateStatePolicy.STATUS_SUCCESS, null)
        )

        val conflict = UpdateStatePolicy.classifyPackageInstallerStatus(
            UpdateStatePolicy.STATUS_FAILURE_CONFLICT,
            "INSTALL_FAILED_UPDATE_INCOMPATIBLE"
        ) as UpdateStatePolicy.PackageInstallerOutcome.Failure
        assertTrue(conflict.isSignatureConflict)
        assertFalse(conflict.isRetryable)
        assertTrue(conflict.deleteCachedApk)
        assertTrue(conflict.friendlyMessage.contains("signature", ignoreCase = true))

        val storage = UpdateStatePolicy.classifyPackageInstallerStatus(
            UpdateStatePolicy.STATUS_FAILURE_STORAGE,
            null
        ) as UpdateStatePolicy.PackageInstallerOutcome.Failure
        assertFalse(storage.isSignatureConflict)
        assertTrue(storage.isRetryable)
        assertTrue(storage.deleteCachedApk)
        assertTrue(storage.friendlyMessage.contains("storage", ignoreCase = true))

        val aborted = UpdateStatePolicy.classifyPackageInstallerStatus(
            UpdateStatePolicy.STATUS_FAILURE_ABORTED,
            null
        ) as UpdateStatePolicy.PackageInstallerOutcome.Failure
        assertTrue(aborted.isRetryable)
        assertFalse(aborted.deleteCachedApk)
    }

    @Test
    fun appUpdater_crossHostRedirect_stripsAuthorizationHeader_andHonorsSilentInstallPreference() = runTest {
        val secretPat = "ghp_super_secret_token"

        // Direct request policy check: same-host keeps Authorization, cross-host strips it
        val apiReq = AppUpdater.buildRedirectAwareDownloadRequest(
            targetUrl = "https://api.github.com/repos/owner/repo/releases/assets/99",
            initialHost = "api.github.com",
            token = secretPat,
            userAgent = "Heracles-Android/2.0.1"
        )
        assertEquals("Bearer $secretPat", apiReq.header("Authorization"))
        assertEquals("application/octet-stream", apiReq.header("Accept"))

        val s3Req = AppUpdater.buildRedirectAwareDownloadRequest(
            targetUrl = "https://objects.githubusercontent.com/github-production-release-asset/app.apk?sig=abc",
            initialHost = "api.github.com",
            token = secretPat,
            userAgent = "Heracles-Android/2.0.1"
        )
        assertNull("Cross-host redirect MUST strip Authorization header", s3Req.header("Authorization"))
        assertNull(s3Req.header("X-GitHub-Api-Version"))
        assertEquals("Heracles-Android/2.0.1", s3Req.header("User-Agent"))

        // End-to-end OkHttp redirect chain check (cooperatively cancellable executeFollowingRedirectsSafely)
        val seenRequests = mutableListOf<Request>()
        val fakeClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val req = chain.request()
                seenRequests += req
                if (req.url.host == "api.github.com") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(302)
                        .message("Found")
                        .header("Location", "https://objects.githubusercontent.com/release/heracles.apk?token=signed")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("PK\u0003\u0004fake".toResponseBody("application/octet-stream".toMediaType()))
                        .build()
                }
            }
            .build()

        val finalResp = AppUpdater.executeFollowingRedirectsSafely(
            client = fakeClient,
            initialUrl = "https://api.github.com/repos/owner/repo/releases/assets/99",
            initialHost = "api.github.com",
            token = secretPat,
            userAgent = "Heracles-Android/2.0.1"
        )
        finalResp.use { resp ->
            assertEquals(200, resp.code)
        }
        assertEquals(2, seenRequests.size)
        assertEquals("Bearer $secretPat", seenRequests[0].header("Authorization"))
        assertNull(seenRequests[1].header("Authorization"))

        // Silent install preference wiring check
        assertFalse(AppUpdater.resolveSilentInstallEnabled(UpdateSettings(silentInstallEnabled = false)))
        assertTrue(AppUpdater.resolveSilentInstallEnabled(UpdateSettings(silentInstallEnabled = true)))
    }
}
