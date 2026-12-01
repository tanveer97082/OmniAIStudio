package com.omniai.studio.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.omniai.studio.MainActivity
import com.omniai.studio.R
import com.omniai.studio.data.remote.GitHubLatestRelease
import java.util.Locale

object UpdateNotificationHelper {
    const val CHANNEL_ID = "omni_release_updates"
    const val NOTIFICATION_ID = 4091
    const val EXTRA_NOTIFICATION_ID = "extra_update_notification_id"

    fun notifyRelease(context: Context, release: GitHubLatestRelease): Boolean {
        val asset = release.apkAsset ?: return false
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val notificationManager = NotificationManagerCompat.from(appContext)
        if (!notificationManager.areNotificationsEnabled()) return false
        createNotificationChannel(appContext)

        val version = release.tagName.trim().removePrefix("v").removePrefix("V")
        val sizeMb = String.format(Locale.ROOT, "%.1f", asset.size / (1024.0 * 1024.0))
        val changelog = release.body.lineSequence().take(3).joinToString("\n").ifBlank {
            "No release notes were provided."
        }
        val requestSalt = release.tagName.hashCode()
        val openIntent = otaIntent(appContext, MainActivity.OTA_ACTION_OPEN_DIALOG, release.tagName)
        val downloadIntent = otaIntent(appContext, MainActivity.OTA_ACTION_DOWNLOAD_NOW, release.tagName)
        val laterIntent = Intent(appContext, UpdateDismissReceiver::class.java)
            .putExtra(EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
        val openPendingIntent = PendingIntent.getActivity(
            appContext,
            CONTENT_REQUEST_CODE + requestSalt,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val downloadPendingIntent = PendingIntent.getActivity(
            appContext,
            DOWNLOAD_REQUEST_CODE + requestSalt,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val laterPendingIntent = PendingIntent.getBroadcast(
            appContext,
            LATER_REQUEST_CODE + requestSalt,
            laterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_omni)
            .setContentTitle("Update Available: v$version")
            .setContentText("New release (${sizeMb} MB) is ready on GitHub. Tap to update.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(changelog))
            .setContentIntent(openPendingIntent)
            .addAction(R.drawable.ic_stat_omni, "Download Now", downloadPendingIntent)
            .addAction(R.drawable.ic_stat_omni, "Later", laterPendingIntent)
            .setAutoCancel(true)
            .build()

        return runCatching {
            notificationManager.notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun cancel(context: Context, notificationId: Int = NOTIFICATION_ID) {
        NotificationManagerCompat.from(context.applicationContext).cancel(notificationId)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "App Release Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications about new OmniAI Studio releases."
            }
        )
    }

    private fun otaIntent(context: Context, action: String, tagName: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OTA_ACTION, action)
            putExtra(MainActivity.EXTRA_OTA_TAG, tagName)
        }

    private const val CONTENT_REQUEST_CODE = 4092
    private const val DOWNLOAD_REQUEST_CODE = 4093
    private const val LATER_REQUEST_CODE = 4094
}