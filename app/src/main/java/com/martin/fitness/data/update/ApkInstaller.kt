package com.martin.fitness.data.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

sealed interface InstallLaunchResult {
    data class SessionCommitted(val sessionId: Int) : InstallLaunchResult
    data object PermissionRequired : InstallLaunchResult
    data class Failed(val reason: String) : InstallLaunchResult
}

object ApkInstaller {

    fun canRequestPackageInstalls(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun createUnknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openUnknownSourcesSettings(context: Context) {
        runCatching {
            context.startActivity(createUnknownSourcesSettingsIntent(context))
        }
    }

    /**
     * Strictly verifies that [apkFile] is a valid Android archive matching this app's
     * packageName, having a strictly higher versionCode than [currentVersionCode],
     * and (on API 28+) matching the installed app's signing certificate digest.
     */
    fun verifyApk(
        context: Context,
        apkFile: File,
        currentVersionCode: Long
    ): UpdateStatePolicy.PackageArchiveValidation {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return UpdateStatePolicy.PackageArchiveValidation.Invalid(
                "Downloaded APK file is missing or empty."
            )
        }
        val headerBytes = ByteArray(2)
        val headerRead = runCatching {
            FileInputStream(apkFile).use { it.read(headerBytes) }
        }.getOrDefault(0)
        if (headerRead < 2 || !UpdateStatePolicy.hasValidApkZipHeader(headerBytes)) {
            return UpdateStatePolicy.PackageArchiveValidation.Invalid(
                "Downloaded file is not a valid APK archive (missing PK zip header)."
            )
        }

        val pm = context.packageManager
        val archiveInfo = readPackageArchiveInfo(pm, apkFile)
        val archiveVersionCode = archiveInfo?.let { PackageInfoCompat.getLongVersionCode(it) }

        val installedSigners = readInstalledSignerDigests(pm, context.packageName)
        val archiveSigners = extractSignerDigests(archiveInfo)

        return UpdateStatePolicy.validatePackageArchive(
            expectedPackageName = context.packageName,
            archivePackageName = archiveInfo?.packageName,
            currentVersionCode = currentVersionCode,
            archiveVersionCode = archiveVersionCode,
            installedSignerDigests = installedSigners,
            archiveSignerDigests = archiveSigners
        )
    }

    /**
     * Commits a verified APK using Android's PackageInstaller.Session API.
     * On Android 12+ (API 31+), requests USER_ACTION_NOT_REQUIRED when [silentInstallEnabled] is true.
     */
    fun commitPackageInstallerSession(
        context: Context,
        apkFile: File,
        releaseTag: String,
        currentVersionCode: Long,
        silentInstallEnabled: Boolean
    ): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Failed("Downloaded APK file is missing or empty.")
        }
        if (!canRequestPackageInstalls(context)) {
            return InstallLaunchResult.PermissionRequired
        }

        val verification = verifyApk(context, apkFile, currentVersionCode)
        if (verification is UpdateStatePolicy.PackageArchiveValidation.Invalid) {
            return InstallLaunchResult.Failed(verification.reason)
        }

        val packageInstaller = context.packageManager.packageInstaller
        var sessionId = -1
        var session: PackageInstaller.Session? = null
        return try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                setInstallReason(PackageManager.INSTALL_REASON_USER)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val userActionMode = if (
                        UpdateStatePolicy.shouldUseUserActionNotRequired(
                            silentInstallEnabled = silentInstallEnabled,
                            sdkInt = Build.VERSION.SDK_INT
                        )
                    ) {
                        PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
                    } else {
                        PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                    }
                    setRequireUserAction(userActionMode)
                }
            }

            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            val apkSize = apkFile.length()
            session.openWrite("martin2_base.apk", 0L, apkSize).use { out ->
                FileInputStream(apkFile).use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                    }
                }
                session.fsync(out)
            }

            // Android 14-17 safety: explicit receiver Intent + FLAG_UPDATE_CURRENT | FLAG_MUTABLE
            val callbackIntent = Intent(context, UpdateInstallResultReceiver::class.java).apply {
                action = UpdateInstallResultReceiver.ACTION_INSTALL_RESULT
                putExtra(UpdateInstallResultReceiver.EXTRA_RELEASE_TAG, releaseTag)
                putExtra(UpdateInstallResultReceiver.EXTRA_APK_PATH, apkFile.absolutePath)
                putExtra(UpdateInstallResultReceiver.EXTRA_SESSION_ID, sessionId)
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingFlags
            )

            session.commit(pendingIntent.intentSender)
            session.close()
            session = null
            InstallLaunchResult.SessionCommitted(sessionId)
        } catch (e: Exception) {
            runCatching { session?.abandon() }
            runCatching { session?.close() }
            if (sessionId >= 0) {
                runCatching { packageInstaller.abandonSession(sessionId) }
            }
            InstallLaunchResult.Failed(e.message ?: "Unable to commit PackageInstaller session.")
        }
    }

    @Suppress("DEPRECATION")
    private fun readPackageArchiveInfo(pm: PackageManager, apkFile: File): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val flags = PackageManager.PackageInfoFlags.of(
                    PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                )
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun readInstalledSignerDigests(pm: PackageManager, packageName: String): Set<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return emptySet()
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        }.getOrNull()
        return extractSignerDigests(info)
    }

    private fun extractSignerDigests(info: PackageInfo?): Set<String> {
        if (info == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return emptySet()
        val signingInfo = info.signingInfo ?: return emptySet()
        val signatures = signingInfo.apkContentsSigners?.takeIf { it.isNotEmpty() }
            ?: signingInfo.signingCertificateHistory?.takeIf { it.isNotEmpty() }
            ?: return emptySet()
        return signatures.mapNotNull { sig ->
            runCatching {
                val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                digest.joinToString("") { byte -> "%02x".format(byte) }
            }.getOrNull()
        }.toSet()
    }
}
