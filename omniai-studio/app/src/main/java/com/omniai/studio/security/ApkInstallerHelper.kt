package com.omniai.studio.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

sealed interface ApkInstallResult {
    data object InstallerLaunched : ApkInstallResult
    data object PermissionRequired : ApkInstallResult
}

object ApkInstallerHelper {
    fun canRequestPackageInstalls(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun install(context: Context, apkFile: File): ApkInstallResult {
        require(apkFile.isFile && apkFile.length() > 0L && apkFile.extension.equals("apk", ignoreCase = true)) {
            "The cached APK is missing or invalid."
        }
        val updatesDirectory = File(context.cacheDir, "updates").canonicalFile
        require(apkFile.canonicalFile.parentFile == updatesDirectory) {
            "The APK is outside the trusted update cache."
        }
        if (!canRequestPackageInstalls(context)) {
            openInstallPermissionSettings(context)
            return ApkInstallResult.PermissionRequired
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ApkInstallResult.InstallerLaunched
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
}
