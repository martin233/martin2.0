package com.martin.fitness.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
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

    fun installApk(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Failed("Downloaded APK file is missing or empty.")
        }
        if (!canRequestPackageInstalls(context)) {
            return InstallLaunchResult.PermissionRequired
        }
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallLaunchResult.Launched
        }.getOrElse { error ->
            InstallLaunchResult.Failed(error.message ?: "Unable to launch Android package installer.")
        }
    }
}
