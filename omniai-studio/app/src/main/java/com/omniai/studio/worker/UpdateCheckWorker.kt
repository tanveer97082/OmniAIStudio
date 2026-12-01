package com.omniai.studio.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.omniai.studio.BuildConfig
import com.omniai.studio.OmniAiApplication
import com.omniai.studio.data.local.AppSettings
import com.omniai.studio.data.local.DEFAULT_OTA_GITHUB_REPOSITORY
import com.omniai.studio.data.remote.GitHubOtaClient
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? OmniAiApplication ?: return Result.failure()
        val settings = app.settingsRepository.current
        if (!settings.otaAutoCheckEnabled) return Result.success()

        return try {
            val repository = settings.otaGithubRepo.ifBlank { DEFAULT_OTA_GITHUB_REPOSITORY }
            val (owner, repo) = GitHubOtaClient.splitRepository(repository)
            val release = app.githubOtaClient.checkLatestRelease(
                owner = owner,
                repo = repo,
                githubToken = app.vaultManager.githubToken
            )
            if (!GitHubOtaClient.isRemoteNewer(BuildConfig.VERSION_NAME, release.tagName)) {
                return Result.success()
            }
            val asset = release.apkAsset ?: return Result.success()
            if (release.tagName == OtaUpdatePreferences.lastNotifiedTag(applicationContext) ||
                release.tagName == OtaUpdatePreferences.skippedUpdateTag(applicationContext)
            ) {
                return Result.success()
            }
            if (UpdateNotificationHelper.notifyRelease(applicationContext, release)) {
                OtaUpdatePreferences.markNotified(applicationContext, release.tagName)
            }
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "github_release_update_check"
        private const val LEGACY_WORK_NAME = "github_ota_check"
        private const val MAX_RETRIES = 3

        fun schedule(context: Context, settings: AppSettings, reschedule: Boolean = false) {
            val workManager = WorkManager.getInstance(context.applicationContext)
            workManager.cancelUniqueWork(LEGACY_WORK_NAME)
            if (!settings.otaAutoCheckEnabled) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            if (reschedule) workManager.cancelUniqueWork(WORK_NAME)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
                settings.otaCheckIntervalHours.toLong(),
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
