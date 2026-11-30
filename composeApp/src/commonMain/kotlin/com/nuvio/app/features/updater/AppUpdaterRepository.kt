package com.nuvio.app.features.updater

import com.nuvio.app.features.addons.httpRequestRaw
import com.nuvio.app.isDesktop
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.updates_github_api_error
import org.jetbrains.compose.resources.getString

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val size: Long? = null,
    @SerialName("content_type") val contentType: String? = null,
)

internal class NoChannelReleaseException : IllegalStateException()

internal object AppUpdaterRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun getLatestChannelUpdate(channel: UpdateChannel): Result<AppUpdate> = runCatching {
        val repoSlug = if (isDesktop) "K-Anudeep/NuvioA4k-Windows" else "NuvioMedia/NuvioMobile"
        val userAgent = if (isDesktop) "NuvioA4k-Windows" else "NuvioMobile"
        val response = httpRequestRaw(
            method = "GET",
            url = "https://api.github.com/repos/$repoSlug/${releasePath(channel)}",
            headers = mapOf(
                "Accept" to "application/vnd.github+json",
                "User-Agent" to userAgent,
            ),
            body = "",
        )
        currentCoroutineContext().ensureActive()
        if (response.status == 404) throw NoChannelReleaseException()
        if (response.status !in 200..299) {
            error(getString(Res.string.updates_github_api_error, response.status))
        }
        selectUpdate(response.body, channel, AppUpdaterPlatform.getSupportedAbis())
            ?: throw NoChannelReleaseException()
    }

    internal fun releasePath(channel: UpdateChannel): String = when (channel) {
        UpdateChannel.STABLE -> "releases/latest"
        UpdateChannel.BETA -> "releases?per_page=100"
    }

    internal fun selectUpdate(
        responseBody: String,
        channel: UpdateChannel,
        supportedAbis: List<String>,
    ): AppUpdate? {
        val releases = when (channel) {
            UpdateChannel.STABLE -> listOf(json.decodeFromString<GitHubReleaseDto>(responseBody))
            UpdateChannel.BETA -> json.decodeFromString<List<GitHubReleaseDto>>(responseBody)
        }
        val isWindowsTarget = supportedAbis.any { it.startsWith("windows", ignoreCase = true) }
        val isLinuxTarget = supportedAbis.any {
            it.startsWith("linux", ignoreCase = true) || it.equals("appimage", ignoreCase = true)
        }
        return ReleaseSelector.eligibleReleases(releases, channel).firstNotNullOfOrNull { release ->
            val asset = when {
                isWindowsTarget -> chooseBestWindowsAsset(release.assets)
                isLinuxTarget -> chooseBestLinuxAsset(release.assets)
                else -> chooseBestApkAsset(release.assets, supportedAbis)
            } ?: return@firstNotNullOfOrNull null
            val tag = release.tagName?.takeIf { VersionUtils.parse(it) != null }
                ?: release.name.orEmpty()
            AppUpdate(
                tag = tag,
                title = release.name?.takeIf { it.isNotBlank() } ?: tag,
                notes = release.body.orEmpty(),
                releaseUrl = release.htmlUrl,
                assetName = asset.name,
                assetUrl = asset.browserDownloadUrl,
                assetSizeBytes = asset.size,
            )
        }
    }

    private fun chooseBestWindowsAsset(assets: List<GitHubAssetDto>): GitHubAssetDto? {
        val zipAssets = assets.filter { asset ->
            asset.name.endsWith(".zip", ignoreCase = true) ||
                asset.contentType == "application/zip" ||
                asset.contentType == "application/x-zip-compressed"
        }
        return zipAssets.firstOrNull {
            val lower = it.name.lowercase()
            lower.contains("portable") && lower.contains("windows")
        } ?: zipAssets.firstOrNull {
            it.name.contains("windows", ignoreCase = true)
        } ?: zipAssets.firstOrNull {
            it.name.contains("x64", ignoreCase = true)
        } ?: zipAssets.firstOrNull()
    }

    private fun chooseBestLinuxAsset(assets: List<GitHubAssetDto>): GitHubAssetDto? {
        val appImageAssets = assets.filter { asset ->
            asset.name.endsWith(".AppImage", ignoreCase = true)
        }
        return appImageAssets.firstOrNull {
            val lower = it.name.lowercase()
            lower.contains("linux") && (lower.contains("x64") || lower.contains("x86_64") || lower.contains("amd64"))
        } ?: appImageAssets.firstOrNull {
            it.name.contains("linux", ignoreCase = true)
        } ?: appImageAssets.firstOrNull()
    }

    private fun chooseBestApkAsset(
        assets: List<GitHubAssetDto>,
        supportedAbis: List<String>,
    ): GitHubAssetDto? {
        val apkAssets = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) ||
                asset.contentType == "application/vnd.android.package-archive"
        }
        for (abi in supportedAbis) {
            apkAssets.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        return apkAssets.firstOrNull { asset ->
            val name = asset.name.lowercase()
            name.contains("universal") || name.contains("all")
        } ?: apkAssets.firstOrNull()
    }
}
