package com.martin.fitness

import com.martin.fitness.data.update.ApkCacheManager
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.data.update.UpdateStatePolicy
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
}
