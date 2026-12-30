package com.meatproxy.habittracker.features.updater.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val checksumDownloadUrl: String?,
    val publishedAtIso: String,
    val htmlUrl: String,
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateUiState
    data class Verifying(val info: AppUpdateInfo) : UpdateUiState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String, val retryInfo: AppUpdateInfo? = null) : UpdateUiState
}

/**
 * Pure-Kotlin parser mapping GitHub's `/releases/latest` JSON payload into [AppUpdateInfo].
 */
object ReleaseParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseLatestRelease(rawJson: String): Result<AppUpdateInfo> = runCatching {
        val dto = json.decodeFromString<GitHubReleaseDto>(rawJson)
        require(!dto.draft) { "Latest release is a draft." }
        require(!dto.prerelease) { "Latest release is a pre-release." }

        val parsedVersion = SemanticVersion.parse(dto.tagName)
            ?: error("Invalid release tag: ${dto.tagName}")

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.startsWith("Stride-", ignoreCase = true) &&
                asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.browserDownloadUrl.startsWith("https://")
        } ?: dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.browserDownloadUrl.startsWith("https://")
        } ?: error("Release ${dto.tagName} does not include an installable APK.")

        val checksumAsset = dto.assets.firstOrNull { asset ->
            asset.name.equals("SHA256SUMS.txt", ignoreCase = true) &&
                asset.browserDownloadUrl.startsWith("https://")
        }

        AppUpdateInfo(
            versionName = parsedVersion.normalized,
            tagName = dto.tagName.trim(),
            releaseNotes = dto.body.trim(),
            apkDownloadUrl = apkAsset.browserDownloadUrl,
            apkFileName = apkAsset.name,
            apkSizeBytes = apkAsset.size,
            checksumDownloadUrl = checksumAsset?.browserDownloadUrl,
            publishedAtIso = dto.publishedAt,
            htmlUrl = dto.htmlUrl,
        )
    }
}
