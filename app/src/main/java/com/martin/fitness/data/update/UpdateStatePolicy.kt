package com.martin.fitness.data.update

import java.io.File

/**
 * Pure Kotlin decision & state-transition policy for Martin 2.0 auto-updates.
 * Kept Android-framework-free so every edge case is covered by fast JVM unit tests.
 */
object UpdateStatePolicy {

    const val ANDROID_12_API = 31

    // Mirrors android.content.pm.PackageInstaller.STATUS_* constants for pure JVM testing
    const val STATUS_PENDING_USER_ACTION = -1
    const val STATUS_SUCCESS = 0
    const val STATUS_FAILURE = 1
    const val STATUS_FAILURE_BLOCKED = 2
    const val STATUS_FAILURE_ABORTED = 3
    const val STATUS_FAILURE_INVALID = 4
    const val STATUS_FAILURE_CONFLICT = 5
    const val STATUS_FAILURE_STORAGE = 6
    const val STATUS_FAILURE_INCOMPATIBLE = 7

    sealed interface PackageArchiveValidation {
        data object Valid : PackageArchiveValidation
        data class Invalid(val reason: String) : PackageArchiveValidation
    }

    fun validatePackageArchive(
        expectedPackageName: String,
        archivePackageName: String?,
        currentVersionCode: Long,
        archiveVersionCode: Long?,
        installedSignerDigests: Set<String> = emptySet(),
        archiveSignerDigests: Set<String> = emptySet()
    ): PackageArchiveValidation {
        if (archivePackageName.isNullOrBlank() || archiveVersionCode == null) {
            return PackageArchiveValidation.Invalid(
                "Downloaded APK is corrupt or unreadable."
            )
        }
        if (archivePackageName != expectedPackageName) {
            return PackageArchiveValidation.Invalid(
                "APK package mismatch ($archivePackageName != $expectedPackageName)."
            )
        }
        if (archiveVersionCode <= currentVersionCode) {
            return PackageArchiveValidation.Invalid(
                "Downloaded APK (vCode $archiveVersionCode) is not newer than installed version ($currentVersionCode)."
            )
        }
        if (installedSignerDigests.isNotEmpty() && archiveSignerDigests.isNotEmpty()) {
            val sharesSigner = installedSignerDigests.any { it in archiveSignerDigests }
            if (!sharesSigner) {
                return PackageArchiveValidation.Invalid(
                    "APK signing certificate does not match the installed Martin 2.0 app."
                )
            }
        }
        return PackageArchiveValidation.Valid
    }

    fun shouldUseUserActionNotRequired(
        silentInstallEnabled: Boolean,
        sdkInt: Int
    ): Boolean = silentInstallEnabled && sdkInt >= ANDROID_12_API

    fun shouldAttemptBackgroundSilentInstall(
        silentInstallEnabled: Boolean,
        sdkInt: Int,
        canRequestPackageInstalls: Boolean
    ): Boolean = silentInstallEnabled && sdkInt >= ANDROID_12_API && canRequestPackageInstalls

    fun resolvePostCheckState(
        release: AppUpdateRelease?,
        currentVersionName: String,
        verifiedCachedApk: File?,
        silent: Boolean
    ): DownloadState {
        if (release == null) {
            return if (silent) {
                DownloadState.Idle
            } else {
                DownloadState.Error("Latest release does not include an .apk asset.")
            }
        }
        if (!VersionComparator.isUpdateAvailable(release.tagName, currentVersionName)) {
            return if (silent) DownloadState.Idle else DownloadState.UpToDate
        }
        if (verifiedCachedApk != null && verifiedCachedApk.exists() && verifiedCachedApk.length() > 0L) {
            return DownloadState.ReadyToInstall(release = release, apkFile = verifiedCachedApk)
        }
        return DownloadState.Available(release)
    }

    fun shouldDeleteCachedApkOnInstallStatus(status: Int): Boolean =
        status == STATUS_SUCCESS

    fun mapPackageInstallerFailure(status: Int, statusMessage: String?): String {
        val cleanDetail = statusMessage?.trim().takeUnless { it.isNullOrBlank() }
        return when (status) {
            STATUS_FAILURE_ABORTED -> "Installation was canceled. Tap Install to retry."
            STATUS_FAILURE_BLOCKED -> "Installation was blocked by system security policy."
            STATUS_FAILURE_CONFLICT -> "Update conflicts with the installed app signature or version."
            STATUS_FAILURE_INCOMPATIBLE -> "This APK is not compatible with your device."
            STATUS_FAILURE_INVALID -> "The downloaded APK package is invalid."
            STATUS_FAILURE_STORAGE -> "Not enough storage space to install the update."
            else -> cleanDetail ?: "Installation failed (code $status). Tap Retry to try again."
        }
    }
}
