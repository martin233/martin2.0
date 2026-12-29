package com.martin.fitness.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String,
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val id: Long,
    val name: String,
    val size: Long = 0L,
    @SerialName("browser_download_url")
    val browserDownloadUrl: String = ""
)

data class AppUpdateRelease(
    val tagName: String,
    val title: String,
    val changelog: String,
    val assetId: Long,
    val assetName: String,
    val assetSizeBytes: Long,
    val browserDownloadUrl: String
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data object Checking : DownloadState
    data object UpToDate : DownloadState
    data class Available(val release: AppUpdateRelease) : DownloadState
    data class Downloading(
        val release: AppUpdateRelease,
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : DownloadState
    data class ReadyToInstall(
        val release: AppUpdateRelease,
        val apkFile: File
    ) : DownloadState
    data class Installing(
        val release: AppUpdateRelease,
        val apkFile: File
    ) : DownloadState
    data class Error(
        val message: String,
        val release: AppUpdateRelease? = null
    ) : DownloadState
}

object GitHubReleaseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseLatestApkRelease(rawJson: String): AppUpdateRelease? {
        val dto = json.decodeFromString<GitHubReleaseDto>(rawJson)
        val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            ?: return null
        return AppUpdateRelease(
            tagName = dto.tagName.trim(),
            title = dto.name.trim().ifBlank { dto.tagName.trim() },
            changelog = dto.body.trim(),
            assetId = apkAsset.id,
            assetName = apkAsset.name,
            assetSizeBytes = apkAsset.size,
            browserDownloadUrl = apkAsset.browserDownloadUrl
        )
    }
}
