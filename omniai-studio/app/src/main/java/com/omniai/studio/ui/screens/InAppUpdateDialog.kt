package com.omniai.studio.ui.screens

import android.text.format.Formatter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.omniai.studio.BuildConfig
import com.omniai.studio.data.remote.DownloadState
import com.omniai.studio.security.ApkInstallerHelper
import com.omniai.studio.ui.theme.OmniAlertKind
import com.omniai.studio.ui.theme.omniAlertColor
import com.omniai.studio.viewmodel.OmniAiViewModel
import kotlinx.coroutines.flow.first
import java.util.Locale

@Composable
fun InAppUpdateDialog(
    viewModel: OmniAiViewModel,
    autoStartDownload: Boolean,
    notificationTag: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val otaState by viewModel.otaState.collectAsState()
    val downloadState by viewModel.otaDownloadState.collectAsState()
    val release = otaState.latestRelease
    val asset = release?.apkAsset
    var canInstall by remember {
        mutableStateOf(ApkInstallerHelper.canRequestPackageInstalls(context))
    }
    val isDownloading = downloadState is DownloadState.Downloading || otaState.isDownloading
    val downloadError = (downloadState as? DownloadState.Error)?.message
    val monochromeButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canInstall = ApkInstallerHelper.canRequestPackageInstalls(context)
    }

    LaunchedEffect(autoStartDownload, notificationTag) {
        viewModel.checkGitHubOtaUpdate()
        val result = viewModel.otaState.first { !it.isChecking }
        if (autoStartDownload && result.updateAvailable && result.latestRelease?.apkAsset != null) {
            viewModel.downloadLatestOtaApk(onApkReady = { viewModel.installDownloadedOtaApk() })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("App update") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (otaState.isChecking) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Checking GitHub Releases…")
                    }
                } else if (release != null && otaState.updateAvailable) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusDot(OmniAlertKind.INFO)
                        Text(
                            "v${BuildConfig.VERSION_NAME} → v${release.tagName}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    asset?.let {
                        Text(
                            "${it.name} · ${Formatter.formatShortFileSize(context, it.size)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } ?: Text(
                        "This release does not include an APK asset.",
                        color = omniAlertColor(OmniAlertKind.WARNING),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            release.body.ifBlank { "No release notes were provided." },
                            modifier = Modifier
                                .padding(12.dp)
                                .height(160.dp)
                                .verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else if (!otaState.isChecking) {
                    Text(
                        otaState.message ?: "No newer release is available.",
                        color = if (downloadError != null) omniAlertColor(OmniAlertKind.DANGER)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                (downloadState as? DownloadState.Downloading)?.let { progress ->
                    val fraction = if (progress.totalBytes > 0L) {
                        progress.downloadedBytes.toFloat() / progress.totalBytes
                    } else {
                        progress.percent / 100f
                    }.coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = omniAlertColor(OmniAlertKind.INFO)
                        )
                        Text(
                            "${Formatter.formatShortFileSize(context, progress.downloadedBytes)} / " +
                                "${Formatter.formatShortFileSize(context, progress.totalBytes)} · ${progress.percent}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (downloadError != null) {
                    Text(downloadError, color = omniAlertColor(OmniAlertKind.DANGER))
                }
                if (!canInstall && otaState.downloadedApkFile != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = omniAlertColor(OmniAlertKind.WARNING).copy(alpha = 0.10f),
                        border = BorderStroke(
                            1.dp,
                            omniAlertColor(OmniAlertKind.WARNING).copy(alpha = 0.45f)
                        ),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            "Allow installs from OmniAI Studio to continue.",
                            modifier = Modifier.padding(10.dp),
                            color = omniAlertColor(OmniAlertKind.WARNING),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                otaState.downloadedApkFile != null && !canInstall -> Button(
                    onClick = viewModel::openOtaInstallPermissionSettings,
                    colors = monochromeButtonColors
                ) { Text("Grant Install Permission") }
                otaState.downloadedApkFile != null -> Button(
                    onClick = viewModel::installDownloadedOtaApk,
                    colors = monochromeButtonColors
                ) { Text("Install Now") }
                isDownloading -> OutlinedButton(onClick = viewModel::cancelOtaDownload) {
                    Text("Cancel")
                }
                downloadError != null && release?.apkAsset != null -> Button(
                    onClick = viewModel::downloadLatestOtaApk,
                    colors = monochromeButtonColors
                ) { Text("Retry") }
                otaState.updateAvailable && asset != null -> Button(
                    onClick = viewModel::downloadLatestOtaApk,
                    colors = monochromeButtonColors
                ) { Text("Download & Install") }
                otaState.isChecking -> Unit
                else -> Button(onClick = onDismiss, colors = monochromeButtonColors) { Text("Done") }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Later") }
                release?.let {
                    if (otaState.updateAvailable) {
                        TextButton(onClick = {
                            viewModel.skipOtaUpdate(it.tagName)
                            onDismiss()
                        }) { Text("Skip This Version") }
                    }
                }
            }
        }
    )
}

@Composable
private fun StatusDot(kind: OmniAlertKind) {
    Surface(
        modifier = Modifier.size(8.dp),
        color = omniAlertColor(kind),
        shape = MaterialTheme.shapes.extraLarge
    ) {}
}
