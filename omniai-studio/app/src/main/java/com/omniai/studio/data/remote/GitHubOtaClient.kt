package com.omniai.studio.data.remote

import android.content.Context
import com.omniai.studio.BuildConfig
import com.omniai.studio.security.NetworkSecurityValidator
import com.omniai.studio.security.VaultManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.math.BigInteger
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class GitHubOtaClient(
    context: Context,
    private val vault: VaultManager,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val appContext = context.applicationContext
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()
    private val downloadInProgress = AtomicBoolean(false)

    @Volatile
    private var activeDownloadCall: Call? = null

    suspend fun checkLatestRelease(
        owner: String,
        repo: String,
        githubToken: String? = null
    ): GitHubLatestRelease = withContext(Dispatchers.IO) {
        _downloadState.value = DownloadState.Checking
        try {
            val safeOwner = owner.trim()
            val safeRepo = repo.trim()
            require(REPOSITORY_COMPONENT.matches(safeOwner) && REPOSITORY_COMPONENT.matches(safeRepo)) {
                "Enter a valid GitHub owner/repository."
            }

            val request = Request.Builder()
                .url("https://api.github.com/repos/$safeOwner/$safeRepo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .apply {
                    githubToken?.trim()?.takeIf(String::isNotBlank)?.let {
                        header("Authorization", "Bearer $it")
                    }
                }
                .get()
                .build()

            val release = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("GitHub release check failed: HTTP ${response.code}.")
                }
                val responseBody = response.body ?: throw IOException("GitHub returned an empty release response.")
                json.decodeFromString<GitHubLatestRelease>(responseBody.string())
            }
            _downloadState.value = if (isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)) {
                DownloadState.UpdateAvailable(release)
            } else {
                DownloadState.UpToDate
            }
            release
        } catch (ex: Exception) {
            _downloadState.value = DownloadState.Error(ex.message ?: "GitHub release check failed.")
            throw ex
        }
    }

    suspend fun fetchLatestRelease(): GitHubLatestRelease = withContext(Dispatchers.IO) {
        val (owner, repo) = splitRepository(vault.githubRepo)
        checkLatestRelease(owner, repo, vault.githubToken)
    }

    suspend fun downloadApkWithProgress(
        asset: GitHubReleaseAsset,
        githubToken: String? = null
    ): File {
        check(downloadInProgress.compareAndSet(false, true)) { "An APK download is already running." }
        val updateDirectory = File(appContext.cacheDir, UPDATE_DIRECTORY)
        var partialFile: File? = null
        try {
            withContext(Dispatchers.IO) {
                if (updateDirectory.exists()) {
                    val oldFiles = updateDirectory.listFiles()
                        ?: throw IOException("Could not inspect the APK update cache.")
                    oldFiles.forEach { oldFile ->
                        if (!oldFile.deleteRecursively()) {
                            throw IOException("Could not clear an old APK update file.")
                        }
                    }
                } else if (!updateDirectory.mkdirs() && !updateDirectory.isDirectory) {
                    throw IOException("Could not create the APK update cache.")
                }
            }

            val assetName = safeAssetName(asset.name)
            val destination = File(updateDirectory, assetName)
            val temporaryApk = File(updateDirectory, "$assetName.part")
            partialFile = temporaryApk
            val usePrivateAssetEndpoint = !githubToken.isNullOrBlank()
            val request = Request.Builder()
                .url(if (usePrivateAssetEndpoint) asset.url else asset.browserDownloadUrl)
                .apply {
                    if (usePrivateAssetEndpoint) {
                        header("Authorization", "Bearer ${githubToken!!.trim()}")
                        header("Accept", "application/octet-stream")
                    }
                }
                .get()
                .build()
            val call = client.newCall(request)
            activeDownloadCall = call

            return suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation {
                    call.cancel()
                    temporaryApk.delete()
                }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (call.isCanceled()) {
                            _downloadState.value = DownloadState.Idle
                            if (continuation.isActive) {
                                continuation.cancel(CancellationException("APK download cancelled."))
                            }
                        } else {
                            _downloadState.value = DownloadState.Error(e.message ?: "APK download failed.")
                            if (continuation.isActive) continuation.resumeWithException(e)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        try {
                            val downloadedFile = response.use {
                                if (!it.isSuccessful) {
                                    throw IOException("APK download failed: HTTP ${it.code}.")
                                }
                                val body = it.body ?: throw IOException("GitHub returned an empty APK stream.")
                                val totalBytes = body.contentLength().takeIf { length -> length > 0L } ?: asset.size
                                var downloadedBytes = 0L
                                _downloadState.value = DownloadState.Downloading(
                                    downloadedBytes = 0L,
                                    totalBytes = totalBytes,
                                    percent = 0
                                )
                                val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                                body.byteStream().use { input ->
                                    FileOutputStream(temporaryApk).use { output ->
                                        while (true) {
                                            if (call.isCanceled()) throw CancellationException("APK download cancelled.")
                                            val read = input.read(buffer)
                                            if (read == -1) break
                                            output.write(buffer, 0, read)
                                            downloadedBytes += read
                                            val percent = if (totalBytes > 0L) {
                                                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                            } else {
                                                0
                                            }
                                            _downloadState.value = DownloadState.Downloading(
                                                downloadedBytes = downloadedBytes,
                                                totalBytes = totalBytes,
                                                percent = percent
                                            )
                                        }
                                        output.flush()
                                        output.fd.sync()
                                    }
                                }
                                if (asset.size > 0L && downloadedBytes != asset.size) {
                                    throw IOException("APK download was incomplete ($downloadedBytes of ${asset.size} bytes).")
                                }
                                if (destination.exists() && !destination.delete()) {
                                    throw IOException("Could not replace the cached APK.")
                                }
                                if (!temporaryApk.renameTo(destination)) {
                                    throw IOException("Could not finalize the downloaded APK.")
                                }
                                destination
                            }
                            _downloadState.value = DownloadState.ReadyToInstall(downloadedFile)
                            if (continuation.isActive) continuation.resume(downloadedFile)
                        } catch (ex: Exception) {
                            temporaryApk.delete()
                            if (call.isCanceled() || ex is CancellationException) {
                                _downloadState.value = DownloadState.Idle
                                if (continuation.isActive) {
                                    continuation.cancel(CancellationException("APK download cancelled."))
                                }
                            } else {
                                _downloadState.value = DownloadState.Error(ex.message ?: "APK download failed.")
                                if (continuation.isActive) continuation.resumeWithException(ex)
                            }
                        }
                    }
                })
            }
        } catch (ex: CancellationException) {
            partialFile?.delete()
            _downloadState.value = DownloadState.Idle
            throw ex
        } catch (ex: Exception) {
            partialFile?.delete()
            _downloadState.value = DownloadState.Error(ex.message ?: "APK download failed.")
            throw ex
        } finally {
            activeDownloadCall = null
            downloadInProgress.set(false)
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
    }

    suspend fun downloadReleaseApk(
        asset: GitHubReleaseAsset,
        destination: File,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val parent = destination.parentFile
            ?: throw IOException("The APK destination has no parent directory.")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Could not create the APK destination directory.")
        }
        val temporaryFile = File(parent, "${destination.name}.part")
        val usePrivateAssetEndpoint = vault.githubToken.isNotBlank()
        val request = Request.Builder()
            .url(if (usePrivateAssetEndpoint) asset.url else asset.browserDownloadUrl)
            .apply {
                if (usePrivateAssetEndpoint) {
                    header("Authorization", "Bearer ${vault.githubToken.trim()}")
                    header("Accept", "application/octet-stream")
                }
            }
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("APK download failed: HTTP ${response.code}.")
                val body = response.body ?: throw IOException("GitHub returned an empty APK stream.")
                var downloadedBytes = 0L
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: asset.size
                val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                body.byteStream().use { input ->
                    FileOutputStream(temporaryFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            onProgress(
                                if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else 0
                            )
                        }
                        output.flush()
                        output.fd.sync()
                    }
                }
                if (asset.size > 0L && downloadedBytes != asset.size) {
                    throw IOException("APK download was incomplete ($downloadedBytes of ${asset.size} bytes).")
                }
            }
            if (destination.exists() && !destination.delete()) {
                throw IOException("Could not replace the existing APK.")
            }
            if (!temporaryFile.renameTo(destination)) {
                throw IOException("Could not finalize the downloaded APK.")
            }
            destination
        } catch (ex: Exception) {
            temporaryFile.delete()
            throw ex
        }
    }

    suspend fun runAllConnectionPings(): List<EndpointPingResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<EndpointPingResult>()

        // 1. Primary Tunnel
        if (vault.primaryTunnelUrl.isNotBlank()) {
            val validation = NetworkSecurityValidator.validateEndpointUrl(vault.primaryTunnelUrl)
            if (!validation.isValid) {
                results += EndpointPingResult("Primary Tunnel", false, 0L, 0, validation.errorMessage ?: "Invalid URL")
            } else {
                val url = "${validation.normalizedUrl}/v1/models"
                results += measurePing("Primary Tunnel", url) {
                    if (vault.primaryTunnelApiKey.isNotBlank()) {
                        header("Authorization", "Bearer ${vault.primaryTunnelApiKey}")
                    }
                }
            }
        } else {
            results += EndpointPingResult("Primary Tunnel", false, 0L, 0, "Not configured")
        }

        // 2. Hugging Face
        if (vault.huggingFaceToken.isNotBlank()) {
            results += measurePing("Hugging Face", "https://huggingface.co/api/whoami-v2") {
                header("Authorization", "Bearer ${vault.huggingFaceToken}")
            }
        } else {
            results += EndpointPingResult("Hugging Face", false, 0L, 0, "Not configured")
        }

        // 3. Gemini API
        if (vault.geminiApiKey.isNotBlank()) {
            results += measurePing(
                "Gemini 3.5 Flash-Lite",
                "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_DEFAULT_MODEL_ID?key=${vault.geminiApiKey}"
            ) {}
        } else {
            results += EndpointPingResult("Gemini 3.5 Flash-Lite", false, 0L, 0, "Not configured")
        }

        // 4. Kaggle API
        if (vault.kaggleUsername.isNotBlank() && vault.kaggleApiKey.isNotBlank()) {
            results += measurePing(
                "Kaggle API",
                "https://www.kaggle.com/api/v1/kernels/list?mine=true&pageSize=1"
            ) {
                header("Authorization", Credentials.basic(vault.kaggleUsername, vault.kaggleApiKey))
            }
        } else {
            results += EndpointPingResult("Kaggle API", false, 0L, 0, "Not configured")
        }

        // 5. GitHub OTA
        if (vault.githubRepo.contains("/")) {
            results += measurePing(
                "GitHub Releases",
                "https://api.github.com/repos/${vault.githubRepo.trim().trim('/')}/releases/latest"
            ) {
                header("Accept", "application/vnd.github+json")
                if (vault.githubToken.isNotBlank()) {
                    header("Authorization", "Bearer ${vault.githubToken}")
                }
            }
        } else {
            results += EndpointPingResult("GitHub Releases", false, 0L, 0, "Not configured")
        }

        results
    }

    private fun measurePing(
        name: String,
        url: String,
        configure: Request.Builder.() -> Unit
    ): EndpointPingResult {
        val start = System.currentTimeMillis()
        return try {
            val req = Request.Builder().url(url).get().apply(configure).build()
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                EndpointPingResult(
                    name = name,
                    reachable = resp.isSuccessful,
                    latencyMs = elapsed,
                    statusCode = resp.code,
                    detail = if (resp.isSuccessful) "Authenticated OK" else "HTTP ${resp.code}"
                )
            }
        } catch (ex: Exception) {
            val elapsed = System.currentTimeMillis() - start
            EndpointPingResult(name, false, elapsed, 0, ex.message ?: "Unreachable")
        }
    }

    companion object {
        private const val UPDATE_DIRECTORY = "updates"
        private const val DOWNLOAD_BUFFER_SIZE = 16 * 1024
        private val REPOSITORY_COMPONENT = Regex("^[A-Za-z0-9_.-]+$")

        fun splitRepository(ownerAndRepo: String): Pair<String, String> {
            val parts = ownerAndRepo.trim().trim('/').split('/')
            require(parts.size == 2 && parts.all(REPOSITORY_COMPONENT::matches)) {
                "Enter a valid GitHub repository as owner/repo."
            }
            return parts[0] to parts[1]
        }

        private fun safeAssetName(name: String): String {
            val normalized = name.trim()
            require(
                normalized.isNotBlank() &&
                    normalized == File(normalized).name &&
                    '/' !in normalized &&
                    '\\' !in normalized &&
                    normalized.endsWith(".apk", ignoreCase = true)
            ) {
                "GitHub release contains an invalid APK filename."
            }
            return normalized
        }

        fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
            val current = parseVersion(currentVersion) ?: return false
            val remote = parseVersion(remoteTag) ?: return false
            for (index in 0 until maxOf(current.core.size, remote.core.size)) {
                val currentPart = current.core.getOrElse(index) { BigInteger.ZERO }
                val remotePart = remote.core.getOrElse(index) { BigInteger.ZERO }
                if (remotePart != currentPart) return remotePart > currentPart
            }
            if (current.prerelease == null) return false
            if (remote.prerelease == null) return true
            for (index in 0 until maxOf(current.prerelease.size, remote.prerelease.size)) {
                val currentPart = current.prerelease.getOrNull(index) ?: return false
                val remotePart = remote.prerelease.getOrNull(index) ?: return true
                val comparison = comparePrereleaseIdentifier(remotePart, currentPart)
                if (comparison != 0) return comparison > 0
            }
            return false
        }

        private data class ParsedVersion(
            val core: List<BigInteger>,
            val prerelease: List<String>?
        )

        private fun parseVersion(raw: String): ParsedVersion? {
            val normalized = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
            if (normalized.isBlank()) return null
            val parts = normalized.split('-', limit = 2)
            val core = parts[0].split('.')
            if (core.isEmpty() || core.any { !it.matches(Regex("^\\d+$")) }) return null
            val prerelease = parts.getOrNull(1)?.takeIf(String::isNotBlank)?.split('.')
            return ParsedVersion(
                core = core.map { it.toBigIntegerOrNull() ?: return null },
                prerelease = prerelease
            )
        }

        private fun comparePrereleaseIdentifier(left: String, right: String): Int {
            val leftNumber = left.toBigIntegerOrNull()
            val rightNumber = right.toBigIntegerOrNull()
            return when {
                leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
                leftNumber != null -> -1
                rightNumber != null -> 1
                else -> left.compareTo(right)
            }
        }
    }
}

sealed interface DownloadState {
    data object Idle : DownloadState
    data object Checking : DownloadState
    data class UpdateAvailable(val release: GitHubLatestRelease) : DownloadState
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long, val percent: Int) : DownloadState
    data class ReadyToInstall(val apkFile: File) : DownloadState
    data object UpToDate : DownloadState
    data class Error(val message: String) : DownloadState
}
