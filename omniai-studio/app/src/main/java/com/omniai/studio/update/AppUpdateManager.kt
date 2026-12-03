package com.omniai.studio.update

import android.content.Context
import com.omniai.studio.BuildConfig
import com.omniai.studio.data.remote.GitHubLatestRelease
import com.omniai.studio.data.remote.GitHubOtaClient
import com.omniai.studio.data.remote.GitHubReleaseAsset
import java.io.File
import java.net.URI

class AppUpdateManager(context: Context, private val otaClient: GitHubOtaClient) {
    private val cacheDirectory = File(context.applicationContext.cacheDir, UPDATE_DIRECTORY)

    suspend fun checkLatestRelease(): GitHubLatestRelease =
        otaClient.checkLatestRelease(REPOSITORY_OWNER, REPOSITORY_NAME)

    fun isNewerThanInstalled(release: GitHubLatestRelease): Boolean =
        GitHubOtaClient.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)

    fun isDownloadableAsset(asset: GitHubReleaseAsset?): Boolean =
        asset != null &&
            isSafeAssetName(asset.name) &&
            runCatching { URI(asset.browserDownloadUrl) }.getOrNull()?.let { uri ->
                uri.scheme == "https" &&
                    uri.host == GITHUB_DOWNLOAD_HOST &&
                    uri.path?.startsWith(RELEASE_DOWNLOAD_PATH) == true
            } == true

    fun cachedApk(asset: GitHubReleaseAsset?): File? {
        val safeAsset = asset?.takeIf(::isDownloadableAsset) ?: return null
        val apkFile = File(cacheDirectory, safeAsset.name).canonicalFile
        if (apkFile.parentFile != cacheDirectory.canonicalFile || !apkFile.isFile || apkFile.length() == 0L) {
            return null
        }
        return apkFile.takeIf { safeAsset.size <= 0L || it.length() == safeAsset.size }
    }

    suspend fun downloadApk(asset: GitHubReleaseAsset): File {
        require(isDownloadableAsset(asset)) { "GitHub release contains no trusted APK download URL." }
        return otaClient.downloadApkWithProgress(asset)
    }

    private fun isSafeAssetName(name: String): Boolean =
        name.isNotBlank() &&
            name == File(name).name &&
            '/' !in name &&
            '\\' !in name &&
            name.endsWith(".apk", ignoreCase = true)

    companion object {
        private const val UPDATE_DIRECTORY = "updates"
        private const val REPOSITORY_OWNER = "tanveer97082"
        private const val REPOSITORY_NAME = "OmniAIStudio"
        private const val GITHUB_DOWNLOAD_HOST = "github.com"
        private const val RELEASE_DOWNLOAD_PATH = "/$REPOSITORY_OWNER/$REPOSITORY_NAME/releases/download/"
    }
}
