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
    val draft: Boolean = false,
    val prerelease: Boolean = false,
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
        return selectApkRelease(dto)
    }

    /**
     * Pure release filter: skips drafts, prereleases, blank tags, and releases lacking
     * a downloadable `.apk` asset.
     */
    fun selectApkRelease(dto: GitHubReleaseDto): AppUpdateRelease? {
        if (dto.draft || dto.prerelease) return null
        val cleanTag = dto.tagName.trim()
        if (cleanTag.isEmpty()) return null
        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                (asset.browserDownloadUrl.isNotBlank() || asset.id > 0L)
        } ?: return null
        return AppUpdateRelease(
            tagName = cleanTag,
            title = dto.name.trim().ifBlank { cleanTag },
            changelog = dto.body.trim(),
            assetId = apkAsset.id,
            assetName = apkAsset.name,
            assetSizeBytes = apkAsset.size,
            browserDownloadUrl = apkAsset.browserDownloadUrl.trim()
        )
    }
}
