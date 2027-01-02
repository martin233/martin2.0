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

    sealed interface PackageInstallerOutcome {
        data object PendingUserAction : PackageInstallerOutcome
        data object Success : PackageInstallerOutcome
        data class Failure(
            val friendlyMessage: String,
            val isSignatureConflict: Boolean,
            val isRetryable: Boolean,
            val deleteCachedApk: Boolean
        ) : PackageInstallerOutcome
    }

    /**
     * Checks the ZIP/APK magic header (`'P'`, `'K'` -> `0x50, 0x4B`) before archive parsing.
     */
    fun hasValidApkZipHeader(headerBytes: ByteArray): Boolean =
        headerBytes.size >= 2 &&
            headerBytes[0] == 0x50.toByte() &&
            headerBytes[1] == 0x4B.toByte()

    /**
     * Duplicate-notification suppression policy:
     * Returns `true` only when [remoteTag] is strictly newer than [currentVersionName] AND
     * has not already been notified ([lastNotifiedVersionTag]). Automatically notifies again
     * when a newer version publishes.
     */
    fun shouldNotifyForRelease(
        remoteTag: String,
        currentVersionName: String,
        lastNotifiedVersionTag: String
    ): Boolean {
        val cleanRemote = remoteTag.trim()
        if (cleanRemote.isEmpty()) return false
        if (!VersionComparator.isUpdateAvailable(cleanRemote, currentVersionName)) return false
        val cleanLast = lastNotifiedVersionTag.trim()
        if (cleanLast.isEmpty()) return true
        // Suppress if already notified for this exact version (or a newer one)
        return VersionComparator.compare(cleanRemote, cleanLast) > 0
    }

    /**
     * Extracts a clean single-line summary from Markdown release notes for the notification body,
     * falling back to `"Tap Update to install."`.
     */
    fun extractReleaseSummaryLine(changelog: String, maxChars: Int = 110): String {
        val candidate = changelog
            .lineSequence()
            .map { line ->
                line.trim()
                    .trimStart('#', '-', '*', '•', '>')
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
                    .trim()
            }
            .firstOrNull { line ->
                line.isNotEmpty() &&
                    !line.startsWith("Heracles v", ignoreCase = true) &&
                    !line.equals("What's New", ignoreCase = true) &&
                    !line.equals("Highlights", ignoreCase = true)
            }
            .orEmpty()
        if (candidate.isEmpty()) return "Tap Update to install."
        return if (candidate.length <= maxChars) {
            candidate
        } else {
            candidate.take(maxChars - 1).trimEnd() + "…"
        }
    }

    fun formatDisplayTag(rawTag: String): String {
        val clean = rawTag.trim()
        if (clean.isEmpty()) return ""
        return if (clean.startsWith("v", ignoreCase = true)) clean else "v$clean"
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
                    "APK signing certificate does not match the installed Heracles app."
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

    fun classifyPackageInstallerStatus(status: Int, statusMessage: String?): PackageInstallerOutcome {
        return when (status) {
            STATUS_PENDING_USER_ACTION -> PackageInstallerOutcome.PendingUserAction
            STATUS_SUCCESS -> PackageInstallerOutcome.Success
            STATUS_FAILURE_CONFLICT -> PackageInstallerOutcome.Failure(
                friendlyMessage = "Signature or package conflict — this APK was signed differently than the installed Heracles build.",
                isSignatureConflict = true,
                isRetryable = false,
                deleteCachedApk = true
            )
            STATUS_FAILURE_STORAGE -> PackageInstallerOutcome.Failure(
                friendlyMessage = "Not enough storage space to install the update. Free up space and retry.",
                isSignatureConflict = false,
                isRetryable = true,
                deleteCachedApk = true
            )
            STATUS_FAILURE_INVALID -> PackageInstallerOutcome.Failure(
                friendlyMessage = "The downloaded APK package is invalid or corrupted. Tap Retry to re-download.",
                isSignatureConflict = false,
                isRetryable = true,
                deleteCachedApk = true
            )
            STATUS_FAILURE_ABORTED -> PackageInstallerOutcome.Failure(
                friendlyMessage = "Installation was canceled. Tap Retry to install again.",
                isSignatureConflict = false,
                isRetryable = true,
                deleteCachedApk = false
            )
            STATUS_FAILURE_BLOCKED -> PackageInstallerOutcome.Failure(
                friendlyMessage = "Installation was blocked by system security policy.",
                isSignatureConflict = false,
                isRetryable = true,
                deleteCachedApk = true
            )
            STATUS_FAILURE_INCOMPATIBLE -> PackageInstallerOutcome.Failure(
                friendlyMessage = "This APK is not compatible with your device.",
                isSignatureConflict = false,
                isRetryable = false,
                deleteCachedApk = true
            )
            else -> {
                val cleanDetail = statusMessage?.trim().takeUnless { it.isNullOrBlank() }
                PackageInstallerOutcome.Failure(
                    friendlyMessage = cleanDetail ?: "Installation failed (code $status). Tap Retry to try again.",
                    isSignatureConflict = false,
                    isRetryable = true,
                    deleteCachedApk = true
                )
            }
        }
    }

    fun mapPackageInstallerFailure(status: Int, statusMessage: String?): String =
        when (val outcome = classifyPackageInstallerStatus(status, statusMessage)) {
            is PackageInstallerOutcome.Failure -> outcome.friendlyMessage
            PackageInstallerOutcome.PendingUserAction -> "Confirmation required to finish installing."
            PackageInstallerOutcome.Success -> "Update installed."
        }
}
