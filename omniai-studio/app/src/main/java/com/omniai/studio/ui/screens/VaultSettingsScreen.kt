package com.omniai.studio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.omniai.studio.BuildConfig
import com.omniai.studio.security.BiometricAuthManager
import com.omniai.studio.security.VaultManager
import com.omniai.studio.data.remote.CompatibleAiProviderConfig
import com.omniai.studio.data.remote.GEMINI_DEFAULT_MODEL_ID
import com.omniai.studio.data.remote.PlatformApiCredential
import com.omniai.studio.cloud.CloudUserRole
import com.omniai.studio.ui.guides.PlatformGuideBottomSheet
import com.omniai.studio.ui.guides.PlatformGuideId
import com.omniai.studio.ui.guides.PlatformGuideTriggerButton
import com.omniai.studio.ui.components.AiRoutingModeSelector
import com.omniai.studio.ui.theme.OmniAlertKind
import com.omniai.studio.ui.theme.omniAlertColor
import com.omniai.studio.viewmodel.OmniAiViewModel
import java.util.UUID

private data class QuickProviderPreset(
    val label: String,
    val baseUrl: String,
    val modelId: String
)

private val QUICK_PROVIDER_PRESETS = listOf(
    QuickProviderPreset("Local OpenAI-Compatible Server", "http://127.0.0.1:8080/v1", "llama3.1:8b"),
    QuickProviderPreset("Cloudflare Tunnel", "https://omniai-tunnel.trycloudflare.com/v1", "mistral-nemo"),
    QuickProviderPreset("Hugging Face Router", "https://router.huggingface.co/v1", "Qwen/Qwen2.5-72B-Instruct"),
    QuickProviderPreset("DeepSeek", "https://api.deepseek.com", "deepseek-chat"),
    QuickProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    QuickProviderPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    QuickProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "deepseek/deepseek-chat"),
    QuickProviderPreset("Mistral", "https://api.mistral.ai/v1", "mistral-small-latest"),
    QuickProviderPreset("Together AI", "https://api.together.xyz/v1", "meta-llama/Meta-Llama-3.1-8B-Instruct-Turbo"),
    QuickProviderPreset("Fireworks AI", "https://api.fireworks.ai/inference/v1", "accounts/fireworks/models/llama-v3p1-8b-instruct"),
    QuickProviderPreset("Cerebras", "https://api.cerebras.ai/v1", "llama3.1-8b"),
    QuickProviderPreset("Gemini API", "https://generativelanguage.googleapis.com/v1beta/openai", GEMINI_DEFAULT_MODEL_ID)
)

private val API_PROVIDER_TABS = listOf("Primary AI", "Hugging Face", "Gemini", "Kaggle", "GitHub", "Other APIs")

@Composable
fun VaultSettingsScreen(
    activity: FragmentActivity,
    biometricManager: BiometricAuthManager,
    viewModel: OmniAiViewModel,
    onOpenCloudAccount: () -> Unit = {},
    onOpenBackupCenter: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val snapshot by viewModel.vaultSnapshot.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val cloudRole by viewModel.cloudRole.collectAsState()
    val cloudSession by viewModel.cloudSessionState.collectAsState()
    val roleCapabilities by viewModel.roleCapabilities.collectAsState()
    val isApiCredentialsCloudBusy by viewModel.isApiCredentialsCloudBusy.collectAsState()
    val pingResults by viewModel.pingResults.collectAsState()
    val isPinging by viewModel.isPinging.collectAsState()
    val localCandidates by viewModel.localServerCandidates.collectAsState()
    val isScanningLocalhost by viewModel.isScanningLocalhost.collectAsState()
    val kaggleAccounts by viewModel.kaggleAccounts.collectAsState()
    val activeKaggleAccountId by viewModel.activeKaggleAccountId.collectAsState()
    val tunnelWatchdogEnabled by viewModel.tunnelWatchdogEnabled.collectAsState()
    val remoteWorkerSource by viewModel.remoteWorkerSource.collectAsState()
    val isRemoteWorkerBusy by viewModel.isRemoteWorkerBusy.collectAsState()
    val isDetectingTgChatId by viewModel.isDetectingTelegramChatId.collectAsState()
    val isBackupBusy by viewModel.isBackupCenterBusy.collectAsState()
    val backupCenterStatus by viewModel.backupCenterStatus.collectAsState()
    val telegramAutoBackupEnabled by viewModel.telegramAutoBackupEnabled.collectAsState()
    val telegramAutoBackupIntervalDays by viewModel.telegramAutoBackupIntervalDays.collectAsState()
    val youTubeProfiles by viewModel.youTubeProfiles.collectAsState()
    val activeYouTubeProfileId by viewModel.activeYouTubeProfileId.collectAsState()

    var draft by remember(snapshot) { mutableStateOf(snapshot) }
    var selectedApiProvider by rememberSaveable { mutableIntStateOf(-1) }
    var secretsUnlocked by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var activeGuideId by remember { mutableStateOf<PlatformGuideId?>(null) }
    var showCompatibleProvidersDialog by remember { mutableStateOf(false) }
    var showPlatformCredentialsDialog by remember { mutableStateOf(false) }
    var supabaseExpanded by rememberSaveable { mutableStateOf(false) }
    var telegramExpanded by rememberSaveable { mutableStateOf(false) }
    var kagglePoolExpanded by rememberSaveable { mutableStateOf(false) }
    var youtubeExpanded by rememberSaveable { mutableStateOf(false) }
    var metaExpanded by rememberSaveable { mutableStateOf(false) }
    var githubExpanded by rememberSaveable { mutableStateOf(false) }

    var poolLabel by remember { mutableStateOf("") }
    var poolUsername by remember { mutableStateOf("") }
    var telegramBackupPassphrase by remember { mutableStateOf("") }
    var poolApiKey by remember { mutableStateOf("") }
    var ytProfileLabel by remember { mutableStateOf("") }
    var ytProfileClientId by remember { mutableStateOf("") }
    var ytProfileClientSecret by remember { mutableStateOf("") }
    var ytProfileRefreshToken by remember { mutableStateOf("") }
    var workerCommitMsg by remember { mutableStateOf("Update video_worker.py from OmniAI-Studio Android") }

    var showHfExplorer by remember { mutableStateOf(false) }

    val selectedProviderConfigured = when (selectedApiProvider) {
        -1 -> false
        0 -> draft.primaryTunnelUrl.isNotBlank() && draft.primaryModelName.isNotBlank()
        1 -> draft.huggingFaceToken.isNotBlank()
        2 -> draft.geminiApiKey.isNotBlank()
        3 -> draft.kaggleUsername.isNotBlank() && draft.kaggleApiKey.isNotBlank()
        4 -> draft.githubRepo.isNotBlank() && draft.githubToken.isNotBlank()
        else -> draft.braveSearchApiKey.isNotBlank() || draft.platformApiCredentials.isNotEmpty()
    }
    val primaryAiHasData = draft.primaryTunnelUrl.isNotBlank() ||
        draft.primaryModelName.isNotBlank() ||
        draft.primaryTunnelApiKey.isNotBlank()
    val primaryAiConfigured = draft.primaryTunnelUrl.isNotBlank() && draft.primaryModelName.isNotBlank()
    val aiProviderConfigured = primaryAiConfigured ||
        draft.huggingFaceToken.isNotBlank() ||
        draft.geminiApiKey.isNotBlank() ||
        draft.compatibleAiProviders.isNotEmpty()
    val aiProviderPartial = !aiProviderConfigured && primaryAiHasData
    val telegramComplete = draft.telegramBotToken.isNotBlank() && draft.telegramChatId.isNotBlank() &&
        draft.telegramApiId.isNotBlank() && draft.telegramApiHash.isNotBlank()
    val telegramPartial = listOf(
        draft.telegramBotToken,
        draft.telegramChatId,
        draft.telegramApiId,
        draft.telegramApiHash
    ).any(String::isNotBlank)
    val kaggleConfigured = kaggleAccounts.isNotEmpty() ||
        (draft.kaggleUsername.isNotBlank() && draft.kaggleApiKey.isNotBlank())
    val kagglePartial = !kaggleConfigured &&
        (draft.kaggleUsername.isNotBlank() || draft.kaggleApiKey.isNotBlank())
    val youtubeConfigured = youTubeProfiles.isNotEmpty() ||
        (draft.ytClientId.isNotBlank() && draft.ytRefreshToken.isNotBlank())
    val youtubePartial = !youtubeConfigured &&
        (draft.ytClientId.isNotBlank() || draft.ytClientSecret.isNotBlank() || draft.ytRefreshToken.isNotBlank())
    val githubConfigured = draft.githubRepo.isNotBlank() && draft.githubToken.isNotBlank()
    val githubPartial = !githubConfigured && (draft.githubRepo.isNotBlank() || draft.githubToken.isNotBlank())

    fun requireBiometricThen(reason: String, onVerified: () -> Unit) {
        if (!snapshot.vaultLockEnabled) {
            onVerified()
            return
        }
        biometricManager.authenticate(
            activity = activity,
            title = "Vault Verification",
            subtitle = reason,
            onSuccess = onVerified,
            onFailure = { err -> viewModel.postToast(err) }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("API Credentials", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Connections and credentials · v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (secretsUnlocked) {
                            secretsUnlocked = false
                        } else {
                            requireBiometricThen("Verify to reveal & edit API credentials") {
                                secretsUnlocked = true
                            }
                        }
                    },
                    enabled = roleCapabilities.canWriteVault
                ) {
                    Icon(
                        if (secretsUnlocked) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (!roleCapabilities.canWriteVault) "Owner Only" else if (secretsUnlocked) "Mask Keys" else "Reveal")
                }
            }
        }

        item {
            RoleGuardBanner(
                role = cloudRole,
                onOpenCloudRoles = onOpenCloudAccount
            )
        }

        item {
            ProviderStatusAccordion(
                title = "Supabase Cloud DB",
                subtitle = "Project URL and anon key",
                status = if (cloudSession.isConfigured) "Configured" else "Missing",
                statusColor = alertStatusColor(if (cloudSession.isConfigured) "success" else "danger"),
                expanded = supabaseExpanded,
                onClick = { supabaseExpanded = !supabaseExpanded }
            )
        }
        // v5.5 Supabase PostgreSQL Cloud DB, Google OAuth PKCE & Server-Enforced RBAC Card
        item {
            AnimatedVisibility(visible = supabaseExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Supabase PostgreSQL Cloud DB & RBAC", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Compressed text-only delta sync (<=256 KB/row) · Role: ${cloudRole.badgeText}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (BuildConfig.DEBUG || cloudRole == CloudUserRole.OWNER) {
                            PlatformGuideTriggerButton(
                                onClick = { activeGuideId = PlatformGuideId.SUPABASE_CLOUD }
                            )
                        }
                    }

                    Text(
                        text = if (cloudSession.isConfigured) {
                            "Supabase project credentials are bundled into this app build and are not editable in the vault."
                        } else {
                            "Supabase credentials are not configured in this build."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenCloudAccount,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cloud DB & Roles")
                        }
                    }
                }
            }
            }
        }

        // Multi-Profile AI, Kaggle & GitHub Config
        item {
            ProviderStatusAccordion(
                title = "Primary AI Engine",
                subtitle = "Tunnel, Hugging Face, Gemini, Groq and multi-key pool",
                status = when {
                    aiProviderConfigured -> "Configured"
                    aiProviderPartial -> "Partial"
                    else -> "Missing"
                },
                statusColor = alertStatusColor(
                    when {
                        aiProviderConfigured -> "success"
                        aiProviderPartial -> "warning"
                        else -> "danger"
                    }
                ),
                expanded = selectedApiProvider >= 0,
                onClick = {
                    selectedApiProvider = if (selectedApiProvider >= 0) -1 else 0
                    urlError = null
                }
            )
        }
        item {
            AnimatedVisibility(visible = selectedApiProvider >= 0) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("APIs & Integrations", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "AI providers, cloud services, and automation",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(API_PROVIDER_TABS.indices.toList()) { index ->
                                FilterChip(
                                    selected = selectedApiProvider == index,
                                    onClick = {
                                        selectedApiProvider = index
                                        urlError = null
                                    },
                                    label = { Text(API_PROVIDER_TABS[index]) }
                                )
                            }
                        }

                        AiRoutingModeSelector(
                            selectedMode = appSettings.aiRoutingMode,
                            onModeSelected = viewModel::setAiRoutingMode
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (selectedProviderConfigured) "Configuration ready" else "Setup needed",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedProviderConfigured) omniAlertColor(OmniAlertKind.SUCCESS) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (selectedApiProvider < 0) "Choose a provider" else "${selectedApiProvider + 1} of ${API_PROVIDER_TABS.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (selectedApiProvider == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { showCompatibleProvidersDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Manage additional AI providers (${draft.compatibleAiProviders.size})")
                                }
                                Text(
                                    "Supports DeepSeek, OpenAI and other OpenAI-compatible APIs. Copilot consumer and Meta AI apps do not expose general-purpose public API keys; use an official compatible provider endpoint instead.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Quick setup", style = MaterialTheme.typography.titleSmall)
                                    OutlinedButton(
                                        onClick = { viewModel.scanLocalhostPorts() },
                                        enabled = !isScanningLocalhost
                                    ) {
                                        Icon(Icons.Filled.Radar, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isScanningLocalhost) "Scanning..." else "Scan Localhost")
                                    }
                                }

                                if (localCandidates.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        localCandidates.forEach { candidate ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${candidate.baseUrl} (${candidate.serviceHint})",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                    Text(
                                                        text = if (candidate.reachable) {
                                                            "ONLINE · ${candidate.latencyMs}ms" +
                                                                if (candidate.detectedModel.isNotBlank()) " · ${candidate.detectedModel}" else ""
                                                        } else {
                                                            "OFFLINE (1s probe)"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (candidate.reachable) omniAlertColor(OmniAlertKind.SUCCESS) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (candidate.reachable) {
                                                    OutlinedButton(onClick = {
                                                        draft = draft.copy(
                                                            primaryTunnelUrl = candidate.baseUrl,
                                                            primaryModelName = candidate.detectedModel.ifBlank { draft.primaryModelName }
                                                        )
                                                        viewModel.applyDetectedLocalServer(candidate)
                                                    }) {
                                                        Text("Use")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Provider presets", style = MaterialTheme.typography.labelLarge)
                                    PlatformGuideTriggerButton(
                                        label = "Provider guide",
                                        onClick = { activeGuideId = PlatformGuideId.GROQ_OPENROUTER }
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(QUICK_PROVIDER_PRESETS) { preset ->
                                        FilterChip(
                                            selected = draft.primaryTunnelUrl.equals(preset.baseUrl, ignoreCase = true),
                                            onClick = {
                                                draft = draft.copy(
                                                    primaryTunnelUrl = preset.baseUrl,
                                                    primaryModelName = preset.modelId
                                                )
                                                urlError = null
                                                viewModel.postToast("Applied preset: ${preset.label}")
                                            },
                                            label = { Text(preset.label, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (selectedApiProvider) {
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProviderSettingsHeader(
                                title = "Primary AI endpoint",
                                description = "OpenAI-compatible tunnel, local server, or hosted API.",
                                guideId = PlatformGuideId.UNCENSORED_TUNNEL,
                                onOpenGuide = { activeGuideId = it }
                            )

                            OutlinedTextField(
                                value = draft.primaryTunnelUrl,
                                onValueChange = { draft = draft.copy(primaryTunnelUrl = it); urlError = null },
                                label = { Text("Base URL") },
                                placeholder = { Text("https://api.example.com/v1") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            SecretVaultField(
                                label = "API key",
                                value = draft.primaryTunnelApiKey,
                                unlocked = secretsUnlocked,
                                onValueChange = { draft = draft.copy(primaryTunnelApiKey = it) },
                                onCopy = {
                                    requireBiometricThen("Authenticate to copy Primary Tunnel Key") {
                                        clipboard.setText(AnnotatedString(draft.primaryTunnelApiKey))
                                        viewModel.postToast("Copied Primary Tunnel Key.")
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = draft.primaryModelName,
                                onValueChange = { draft = draft.copy(primaryModelName = it) },
                                label = { Text("Model ID") },
                                placeholder = { Text("e.g. llama-3.3-70b-versatile") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProviderSettingsHeader(
                                title = "Hugging Face",
                                description = "Secondary provider used when the primary endpoint is unavailable.",
                                guideId = PlatformGuideId.HUGGING_FACE,
                                onOpenGuide = { activeGuideId = it }
                            )

                            SecretVaultField(
                                label = "Hugging Face access token",
                                value = draft.huggingFaceToken,
                                unlocked = secretsUnlocked,
                                onValueChange = { draft = draft.copy(huggingFaceToken = it) },
                                onCopy = {
                                    requireBiometricThen("Authenticate to copy Hugging Face Token") {
                                        clipboard.setText(AnnotatedString(draft.huggingFaceToken))
                                        viewModel.postToast("Copied Hugging Face Token.")
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = draft.huggingFaceModel,
                                onValueChange = { draft = draft.copy(huggingFaceModel = it) },
                                label = { Text("Model ID") },
                                placeholder = { Text("e.g. Qwen/Qwen2.5-72B-Instruct") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedButton(
                                onClick = { showHfExplorer = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browse HF Models")
                            }
                        }

                        2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProviderSettingsHeader(
                                title = "Google Gemini",
                                description = "Use Gemini 3.5 Flash-Lite with optional key-pool rotation.",
                                guideId = PlatformGuideId.GEMINI,
                                onOpenGuide = { activeGuideId = it }
                            )

                            SecretVaultField(
                                label = "Gemini API key",
                                value = draft.geminiApiKey,
                                unlocked = secretsUnlocked,
                                onValueChange = { draft = draft.copy(geminiApiKey = it) },
                                onCopy = {
                                    requireBiometricThen("Authenticate to copy Gemini API Key") {
                                        clipboard.setText(AnnotatedString(draft.geminiApiKey))
                                        viewModel.postToast("Copied Gemini API Key.")
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Additional fallback providers", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "After Gemini, also try configured compatible or Hugging Face providers.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = draft.autoFallbackEnabled,
                                    onCheckedChange = { draft = draft.copy(autoFallbackEnabled = it) }
                                )
                            }
                        }

                        3 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProviderSettingsHeader(
                                title = "Kaggle GPU worker",
                                description = "Credentials for Kaggle API and remote render jobs.",
                                guideId = PlatformGuideId.KAGGLE_WORKER,
                                onOpenGuide = { activeGuideId = it }
                            )

                            OutlinedTextField(
                                value = draft.kaggleUsername,
                                onValueChange = { draft = draft.copy(kaggleUsername = it) },
                                label = { Text("Kaggle username") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            SecretVaultField(
                                label = "Kaggle API key",
                                value = draft.kaggleApiKey,
                                unlocked = secretsUnlocked,
                                onValueChange = { draft = draft.copy(kaggleApiKey = it) },
                                onCopy = {
                                    requireBiometricThen("Authenticate to copy Kaggle Key") {
                                        clipboard.setText(AnnotatedString(draft.kaggleApiKey))
                                        viewModel.postToast("Copied Kaggle API Key.")
                                    }
                                }
                            )
                        }

                        4 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProviderSettingsHeader(
                                title = "GitHub automation",
                                description = "Repository and token for CI/CD and project sync.",
                                guideId = PlatformGuideId.GITHUB_CICD,
                                onOpenGuide = { activeGuideId = it }
                            )

                            OutlinedTextField(
                                value = draft.githubRepo,
                                onValueChange = { draft = draft.copy(githubRepo = it) },
                                label = { Text("Repository (owner/name)") },
                                placeholder = { Text("owner/OmniAI-Studio") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            SecretVaultField(
                                label = "Personal access token",
                                value = draft.githubToken,
                                unlocked = secretsUnlocked,
                                onValueChange = { draft = draft.copy(githubToken = it) },
                                onCopy = {
                                    requireBiometricThen("Authenticate to copy GitHub Token") {
                                        clipboard.setText(AnnotatedString(draft.githubToken))
                                        viewModel.postToast("Copied GitHub Token.")
                                    }
                                }
                            )
                        }

                        5 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Other platform credentials",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Kaggle, Hugging Face, GitHub, YouTube, Meta, Telegram, Gemini, and Supabase already have dedicated app integrations. Other saved credentials are secure storage only until an app workflow is added; they are not sent to those vendors automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = draft.braveSearchApiKey,
                                onValueChange = { draft = draft.copy(braveSearchApiKey = it) },
                                label = { Text("Brave Search API key (optional)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Used only when you manually search Trends & Niches. The key is sent in an HTTPS request header, not included in the search URL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showPlatformCredentialsDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage saved platform credentials (${draft.platformApiCredentials.size})")
                            }
                        }
                    }

                    if (urlError != null) {
                        Text(urlError.orEmpty(), color = omniAlertColor(OmniAlertKind.DANGER), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        "Credentials are stored in your encrypted vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            urlError = viewModel.saveVaultConfiguration(draft)
                        },
                        enabled = roleCapabilities.canWriteVault,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (roleCapabilities.canWriteVault) "Save API Settings" else "Owner Only")
                    }
                    Text(
                        text = if (cloudSession.isSignedIn) {
                            "Private cloud account: ${cloudSession.email.ifBlank { cloudSession.userId }}"
                        } else {
                            "Sign in to Supabase to back up API settings to your account."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "RLS prevents other signed-in users from reading your row. Supabase project administrators remain privileged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                requireBiometricThen("Authenticate to save API credentials to your account") {
                                    urlError = viewModel.saveVaultConfiguration(draft)
                                    if (urlError == null) viewModel.pushUserApiCredentials()
                                }
                            },
                            enabled = roleCapabilities.canWriteVault &&
                                cloudSession.isSignedIn &&
                                !isApiCredentialsCloudBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isApiCredentialsCloudBusy) "Saving..." else "Save to my account")
                        }
                        OutlinedButton(
                            onClick = {
                                requireBiometricThen("Authenticate to restore API credentials from your account") {
                                    viewModel.pullUserApiCredentials()
                                }
                            },
                            enabled = roleCapabilities.canWriteVault &&
                                cloudSession.isSignedIn &&
                                !isApiCredentialsCloudBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isApiCredentialsCloudBusy) "Working..." else "Restore")
                        }
                    }
                }
            }
            }
        }

        // v5.2 Dedicated Telegram Bot & 2 GB Direct Kaggle Upload Card
        item {
            ProviderStatusAccordion(
                title = "Telegram 2GB Direct",
                subtitle = "Bot, chat, API ID and hash",
                status = when {
                    telegramComplete -> "Configured"
                    telegramPartial -> "Partial"
                    else -> "Missing"
                },
                statusColor = alertStatusColor(
                    when {
                        telegramComplete -> "success"
                        telegramPartial -> "warning"
                        else -> "danger"
                    }
                ),
                expanded = telegramExpanded,
                onClick = { telegramExpanded = !telegramExpanded }
            )
        }
        item {
            AnimatedVisibility(visible = telegramExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Telegram Bot & 2 GB Direct Kaggle Upload", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Encrypted MTProto keys for headless 2 GB uploads directly from Kaggle GPU",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PlatformGuideTriggerButton(
                            onClick = { activeGuideId = PlatformGuideId.TELEGRAM_2GB }
                        )
                    }

                    SecretVaultField(
                        label = "TG_BOT_TOKEN (from @BotFather)",
                        value = draft.telegramBotToken,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(telegramBotToken = it) },
                        onCopy = {
                            requireBiometricThen("Authenticate to copy TG_BOT_TOKEN") {
                                clipboard.setText(AnnotatedString(draft.telegramBotToken))
                                viewModel.postToast("Copied TG_BOT_TOKEN.")
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.telegramChatId,
                            onValueChange = { draft = draft.copy(telegramChatId = it) },
                            label = { Text("TG_CHAT_ID (Private Chat or -100... Channel)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.autoDetectTelegramChatId(draft.telegramBotToken) { detectedId ->
                                    draft = draft.copy(telegramChatId = detectedId)
                                }
                            },
                            enabled = !isDetectingTgChatId && draft.telegramBotToken.isNotBlank()
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isDetectingTgChatId) "Detecting..." else "Auto-Detect Chat ID")
                        }
                    }

                    SecretVaultField(
                        label = "TG_API_ID (from my.telegram.org · Enables 2 GB MTProto)",
                        value = draft.telegramApiId,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(telegramApiId = it) },
                        onCopy = {
                            requireBiometricThen("Authenticate to copy TG_API_ID") {
                                clipboard.setText(AnnotatedString(draft.telegramApiId))
                                viewModel.postToast("Copied TG_API_ID.")
                            }
                        }
                    )

                    SecretVaultField(
                        label = "TG_API_HASH (from my.telegram.org · Enables 2 GB MTProto)",
                        value = draft.telegramApiHash,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(telegramApiHash = it) },
                        onCopy = {
                            requireBiometricThen("Authenticate to copy TG_API_HASH") {
                                clipboard.setText(AnnotatedString(draft.telegramApiHash))
                                viewModel.postToast("Copied TG_API_HASH.")
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                requireBiometricThen("Authenticate to copy Kaggle Secrets template") {
                                    val setupText = viewModel.buildKaggleSecretsSetupText(
                                        botToken = draft.telegramBotToken,
                                        chatId = draft.telegramChatId,
                                        apiId = draft.telegramApiId,
                                        apiHash = draft.telegramApiHash
                                    )
                                    clipboard.setText(AnnotatedString(setupText))
                                    viewModel.postToast("Copied Kaggle Secrets checklist (4 keys). Paste in Kaggle Add-ons -> Secrets.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Kaggle Secrets Setup")
                        }

                        Button(
                            onClick = {
                                viewModel.saveTelegramCredentials(
                                    botToken = draft.telegramBotToken,
                                    chatId = draft.telegramChatId,
                                    apiId = draft.telegramApiId,
                                    apiHash = draft.telegramApiHash
                                )
                                viewModel.testTelegramBot()
                            },
                            enabled = !isBackupBusy && draft.telegramBotToken.isNotBlank() && draft.telegramChatId.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save & Test Bot")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenBackupCenter,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Encrypted Telegram Backup & Restore")
                    }

                    OutlinedTextField(
                        value = telegramBackupPassphrase,
                        onValueChange = { telegramBackupPassphrase = it },
                        label = { Text("AES-GCM backup passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isBackupBusy,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.saveTelegramCredentials(
                                botToken = draft.telegramBotToken,
                                chatId = draft.telegramChatId,
                                apiId = draft.telegramApiId,
                                apiHash = draft.telegramApiHash
                            )
                            viewModel.sendEncryptedSnapshotToTelegram(telegramBackupPassphrase)
                        },
                        enabled = !isBackupBusy &&
                            telegramBackupPassphrase.length >= 6 &&
                            draft.telegramBotToken.isNotBlank() &&
                            draft.telegramChatId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBackupBusy) "Encrypting & Sending..." else "Back Up Encrypted Snapshot Now")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scheduled Telegram Backup", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Encrypted snapshot · ${if (telegramAutoBackupIntervalDays == 7) "weekly" else "daily"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = telegramAutoBackupEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.saveTelegramCredentials(
                                    botToken = draft.telegramBotToken,
                                    chatId = draft.telegramChatId,
                                    apiId = draft.telegramApiId,
                                    apiHash = draft.telegramApiHash
                                )
                                viewModel.setTelegramAutoBackupSchedule(
                                    enabled,
                                    telegramAutoBackupIntervalDays,
                                    telegramBackupPassphrase
                                )
                            },
                            enabled = !isBackupBusy
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.setTelegramAutoBackupSchedule(
                                    telegramAutoBackupEnabled,
                                    1,
                                    telegramBackupPassphrase
                                )
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Daily")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.setTelegramAutoBackupSchedule(
                                    telegramAutoBackupEnabled,
                                    7,
                                    telegramBackupPassphrase
                                )
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Weekly")
                        }
                    }
                    if (backupCenterStatus.isNotBlank()) {
                        Text(
                            backupCenterStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    }
                }
            }
        }

        // Live Ping & Auth Connection Tester
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Connection & Auth Tester", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { viewModel.runConnectionPings() },
                            enabled = !isPinging
                        ) {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPinging) "Pinging..." else "Test All")
                        }
                    }

                    pingResults.forEach { res ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(res.name, style = MaterialTheme.typography.bodyMedium)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = alertStatusColor(if (res.reachable) "success" else "danger").copy(alpha = 0.12f),
                                border = BorderStroke(
                                    1.dp,
                                    alertStatusColor(if (res.reachable) "success" else "danger").copy(alpha = 0.36f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(6.dp),
                                        shape = CircleShape,
                                        color = alertStatusColor(if (res.reachable) "success" else "danger")
                                    ) {}
                                    Text(
                                        text = if (res.reachable) "Online · ${res.latencyMs}ms" else "Auth Error",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = alertStatusColor(if (res.reachable) "success" else "danger")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tunnel Health Watchdog (WorkManager)", style = MaterialTheme.typography.bodyMedium)
                            Text("Alerts if Primary Tunnel /models drops offline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = tunnelWatchdogEnabled,
                            onCheckedChange = { viewModel.setTunnelWatchdogEnabled(it) }
                        )
                    }

                }
            }
        }

        // v2.0 Multi-Account Kaggle GPU Pool (Auto-Rotates < 1.0 hr remaining)
        item {
            ProviderStatusAccordion(
                title = "Kaggle GPU Pool",
                subtitle = "Username, API key and backup accounts",
                status = when {
                    kaggleConfigured -> "Configured"
                    kagglePartial -> "Partial"
                    else -> "Missing"
                },
                statusColor = alertStatusColor(
                    when {
                        kaggleConfigured -> "success"
                        kagglePartial -> "warning"
                        else -> "danger"
                    }
                ),
                expanded = kagglePoolExpanded,
                onClick = { kagglePoolExpanded = !kagglePoolExpanded }
            )
        }
        item {
            AnimatedVisibility(visible = kagglePoolExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Multi-Account Kaggle Pool (Auto-Rotate < 1h)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Store multiple Kaggle accounts in EncryptedSharedPreferences. When weekly GPU quota drops below 1.0 hr, the render queue rotates automatically.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    kaggleAccounts.forEach { acct ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = acct.id == activeKaggleAccountId,
                                onClick = { viewModel.selectKaggleAccount(acct.id) },
                                label = { Text("${acct.label} (${acct.username})") }
                            )
                            IconButton(onClick = { viewModel.removeKaggleAccount(acct.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove Account", tint = omniAlertColor(OmniAlertKind.DANGER))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = poolLabel,
                        onValueChange = { poolLabel = it },
                        label = { Text("Account Label (e.g. Backup GPU #2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = poolUsername,
                        onValueChange = { poolUsername = it },
                        label = { Text("Kaggle Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = poolApiKey,
                        onValueChange = { poolApiKey = it },
                        label = { Text("Kaggle API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.saveKaggleAccount(
                                label = poolLabel,
                                username = poolUsername,
                                apiKey = poolApiKey,
                                datasetSlug = draft.kaggleDatasetSlug,
                                kernelSlug = draft.kaggleKernelSlug
                            )
                            poolLabel = ""
                            poolUsername = ""
                            poolApiKey = ""
                        },
                        enabled = poolUsername.isNotBlank() && poolApiKey.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Kaggle Account to Pool")
                    }
                }
            }
            }
        }

        // v5.3 YouTube Data API v3 (Multi-Channel OAuth2 Vault + Setup Guide)
        item {
            ProviderStatusAccordion(
                title = "YouTube Data API v3",
                subtitle = "OAuth client and refresh token",
                status = when {
                    youtubeConfigured -> "Configured"
                    youtubePartial -> "Partial"
                    else -> "Missing"
                },
                statusColor = alertStatusColor(
                    when {
                        youtubeConfigured -> "success"
                        youtubePartial -> "warning"
                        else -> "danger"
                    }
                ),
                expanded = youtubeExpanded,
                onClick = { youtubeExpanded = !youtubeExpanded }
            )
        }
        item {
            AnimatedVisibility(visible = youtubeExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YouTube Data API v3 (Multi-Channel Auto-Uploader)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pure OkHttp3 OAuth2 refresh + 2 MB chunked resumable uploader. Map channels to individual Niches.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PlatformGuideTriggerButton(
                        label = "? Setup Guide & Commands",
                        onClick = { activeGuideId = PlatformGuideId.YOUTUBE_API }
                    )

                    OutlinedTextField(
                        value = draft.ytChannelLabel,
                        onValueChange = { draft = draft.copy(ytChannelLabel = it) },
                        label = { Text("Active Channel Label (e.g. Main Tech Channel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecretVaultField(
                        label = "YT_CLIENT_ID (OAuth Desktop Client ID)",
                        value = draft.ytClientId,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(ytClientId = it) },
                        onCopy = { requireBiometricThen("Authenticate to copy YT_CLIENT_ID") { clipboard.setText(AnnotatedString(draft.ytClientId)); viewModel.postToast("Copied YT_CLIENT_ID.") } }
                    )
                    SecretVaultField(
                        label = "YT_CLIENT_SECRET",
                        value = draft.ytClientSecret,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(ytClientSecret = it) },
                        onCopy = { requireBiometricThen("Authenticate to copy YT_CLIENT_SECRET") { clipboard.setText(AnnotatedString(draft.ytClientSecret)); viewModel.postToast("Copied YT_CLIENT_SECRET.") } }
                    )
                    SecretVaultField(
                        label = "YT_REFRESH_TOKEN (1-Time Python OAuth Token)",
                        value = draft.ytRefreshToken,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(ytRefreshToken = it) },
                        onCopy = { requireBiometricThen("Authenticate to copy YT_REFRESH_TOKEN") { clipboard.setText(AnnotatedString(draft.ytRefreshToken)); viewModel.postToast("Copied YT_REFRESH_TOKEN.") } }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { urlError = viewModel.saveVaultConfiguration(draft) },
                            enabled = roleCapabilities.canWriteVault,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (roleCapabilities.canWriteVault) "Save YT Vault" else "Owner Only")
                        }
                        OutlinedButton(
                            onClick = { viewModel.testYouTubeConnection() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test OAuth")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text("Multi-Channel Pool (${youTubeProfiles.size} channel(s))", style = MaterialTheme.typography.labelMedium, color = omniAlertColor(OmniAlertKind.SUCCESS))
                    youTubeProfiles.forEach { profile ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = profile.id == activeYouTubeProfileId,
                                onClick = { viewModel.selectYouTubeChannelProfile(profile.id) },
                                label = { Text(profile.label) }
                            )
                            IconButton(onClick = { viewModel.removeYouTubeChannelProfile(profile.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove YT Profile", tint = omniAlertColor(OmniAlertKind.DANGER))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ytProfileLabel,
                        onValueChange = { ytProfileLabel = it },
                        label = { Text("New Channel Profile Label (e.g. Shorts Channel #2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ytProfileClientId,
                        onValueChange = { ytProfileClientId = it },
                        label = { Text("Channel OAuth Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ytProfileClientSecret,
                        onValueChange = { ytProfileClientSecret = it },
                        label = { Text("Channel OAuth Client Secret") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ytProfileRefreshToken,
                        onValueChange = { ytProfileRefreshToken = it },
                        label = { Text("Channel Refresh Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.saveYouTubeChannelProfile(
                                label = ytProfileLabel,
                                clientId = ytProfileClientId,
                                clientSecret = ytProfileClientSecret,
                                refreshToken = ytProfileRefreshToken
                            )
                            ytProfileLabel = ""
                            ytProfileClientId = ""
                            ytProfileClientSecret = ""
                            ytProfileRefreshToken = ""
                        },
                        enabled = ytProfileClientId.isNotBlank() && ytProfileRefreshToken.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add YouTube Channel to Pool")
                    }
                }
            }
            }
        }

        // v5.3 Meta (Facebook Page & Instagram) Reels Graph API Vault
        item {
            ProviderStatusAccordion(
                title = "Meta Reels (FB / IG)",
                subtitle = "Optional page and business account",
                status = "Optional",
                statusColor = MaterialTheme.colorScheme.onSurfaceVariant,
                expanded = metaExpanded,
                onClick = { metaExpanded = !metaExpanded }
            )
        }
        item {
            AnimatedVisibility(visible = metaExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Meta Reels Publisher (FB Page + IG Business)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Optional 1-tap direct Facebook Page Reels & Instagram Reels Graph API publishing.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PlatformGuideTriggerButton(
                        label = "? Setup Guide & Commands",
                        onClick = { activeGuideId = PlatformGuideId.META_REELS }
                    )
                    OutlinedTextField(
                        value = draft.metaPageId,
                        onValueChange = { draft = draft.copy(metaPageId = it) },
                        label = { Text("META_PAGE_ID (Facebook Page ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.metaIgUserId,
                        onValueChange = { draft = draft.copy(metaIgUserId = it) },
                        label = { Text("META_IG_USER_ID (IG Business Account ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecretVaultField(
                        label = "META_PAGE_ACCESS_TOKEN (60-Day Long-Lived Token)",
                        value = draft.metaPageAccessToken,
                        unlocked = secretsUnlocked,
                        onValueChange = { draft = draft.copy(metaPageAccessToken = it) },
                        onCopy = { requireBiometricThen("Authenticate to copy META_PAGE_ACCESS_TOKEN") { clipboard.setText(AnnotatedString(draft.metaPageAccessToken)); viewModel.postToast("Copied META_PAGE_ACCESS_TOKEN.") } }
                    )
                    Button(
                        onClick = {
                            viewModel.saveMetaReelsCredentials(
                                pageId = draft.metaPageId,
                                igUserId = draft.metaIgUserId,
                                pageAccessToken = draft.metaPageAccessToken
                            )
                        },
                        enabled = roleCapabilities.canWriteVault,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (roleCapabilities.canWriteVault) "Save Meta Reels Credentials" else "Owner Only")
                    }
                }
            }
            }
        }

        // v2.0 In-App GitHub Remote Worker Editor (GET / PUT kaggle_worker/video_worker.py)
        item {
            ProviderStatusAccordion(
                title = "GitHub CI/CD",
                subtitle = "Personal access token and repository",
                status = when {
                    githubConfigured -> "Configured"
                    githubPartial -> "Partial"
                    else -> "Missing"
                },
                statusColor = alertStatusColor(
                    when {
                        githubConfigured -> "success"
                        githubPartial -> "warning"
                        else -> "danger"
                    }
                ),
                expanded = githubExpanded,
                onClick = { githubExpanded = !githubExpanded }
            )
        }
        item {
            AnimatedVisibility(visible = githubExpanded) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GitHub Remote Worker Editor", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { viewModel.fetchRemoteKaggleWorkerScript() },
                            enabled = !isRemoteWorkerBusy
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isRemoteWorkerBusy) "Syncing..." else "Fetch Worker")
                        }
                    }
                    Text(
                        "Edit kaggle_worker/video_worker.py directly on GitHub via Contents REST API and trigger sync-kaggle-worker.yml.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (remoteWorkerSource.isNotBlank()) {
                        OutlinedTextField(
                            value = remoteWorkerSource,
                            onValueChange = { viewModel.updateRemoteWorkerDraft(it) },
                            label = { Text("kaggle_worker/video_worker.py") },
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = workerCommitMsg,
                            onValueChange = { workerCommitMsg = it },
                            label = { Text("Git Commit Message") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.commitRemoteKaggleWorkerScript(workerCommitMsg) },
                            enabled = !isRemoteWorkerBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Commit & Trigger Kaggle Sync")
                        }
                    }
                    }
                }
            }
        }

    }

    if (showHfExplorer) {
        HfExplorerSheet(
            viewModel = viewModel,
            onSelectActiveModel = { modelId ->
                draft = draft.copy(huggingFaceModel = modelId)
                viewModel.setActiveHuggingFaceModel(modelId)
            },
            onDismiss = { showHfExplorer = false }
        )
    }

    if (showCompatibleProvidersDialog) {
        CompatibleAiProvidersDialog(
            providers = draft.compatibleAiProviders,
            onSave = { providers ->
                draft = draft.copy(compatibleAiProviders = providers)
                showCompatibleProvidersDialog = false
            },
            onDismiss = { showCompatibleProvidersDialog = false }
        )
    }

    if (showPlatformCredentialsDialog) {
        PlatformApiCredentialsDialog(
            credentials = draft.platformApiCredentials,
            onSave = { credentials ->
                draft = draft.copy(platformApiCredentials = credentials)
                showPlatformCredentialsDialog = false
            },
            onDismiss = { showPlatformCredentialsDialog = false }
        )
    }

    activeGuideId?.takeIf {
        it != PlatformGuideId.SUPABASE_CLOUD || BuildConfig.DEBUG || cloudRole == CloudUserRole.OWNER
    }?.let { guideId ->
        PlatformGuideBottomSheet(
            guideId = guideId,
            onDismiss = { activeGuideId = null },
            onToast = { viewModel.postToast(it) }
        )
    }
}

@Composable
private fun ProviderSettingsHeader(
    title: String,
    description: String,
    guideId: PlatformGuideId,
    onOpenGuide: (PlatformGuideId) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            PlatformGuideTriggerButton(
                label = "Setup guide",
                onClick = { onOpenGuide(guideId) }
            )
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProviderStatusAccordion(
    title: String,
    subtitle: String,
    status: String,
    statusColor: Color,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.36f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(6.dp),
                        shape = CircleShape,
                        color = statusColor
                    ) {}
                    Text(status, style = MaterialTheme.typography.labelSmall, color = statusColor, maxLines = 1)
                }
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title"
            )
        }
    }
}

@Composable
private fun alertStatusColor(status: String): Color {
    return when (status) {
        "success" -> omniAlertColor(OmniAlertKind.SUCCESS)
        "warning" -> omniAlertColor(OmniAlertKind.WARNING)
        "info" -> omniAlertColor(OmniAlertKind.INFO)
        else -> omniAlertColor(OmniAlertKind.DANGER)
    }
}

@Composable
private fun SecretVaultField(
    label: String,
    value: String,
    unlocked: Boolean,
    onValueChange: (String) -> Unit,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = if (unlocked) value else VaultManager.maskSecret(value),
            onValueChange = { if (unlocked) onValueChange(it) },
            readOnly = !unlocked,
            label = { Text(label) },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        IconButton(onClick = onCopy, enabled = value.isNotBlank()) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label")
        }
    }
}

@Composable
private fun CompatibleAiProvidersDialog(
    providers: List<CompatibleAiProviderConfig>,
    onSave: (List<CompatibleAiProviderConfig>) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(providers) { mutableStateOf(providers) }

    fun update(id: String, transform: (CompatibleAiProviderConfig) -> CompatibleAiProviderConfig) {
        draft = draft.map { provider -> if (provider.id == id) transform(provider) else provider }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Additional AI providers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Providers use the OpenAI-compatible chat-completions API. Requests are tried in saved order after the Primary AI endpoint. OpenAI API billing is separate from a ChatGPT subscription. Tap Save API Settings to persist these changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QUICK_PROVIDER_PRESETS) { preset ->
                        val exists = draft.any {
                            it.name == preset.label && it.baseUrl.equals(preset.baseUrl, ignoreCase = true)
                        }
                        FilterChip(
                            selected = exists,
                            onClick = {
                                if (!exists) {
                                    draft = draft + CompatibleAiProviderConfig(
                                        id = UUID.randomUUID().toString(),
                                        name = preset.label,
                                        baseUrl = preset.baseUrl,
                                        model = preset.modelId
                                    )
                                }
                            },
                            label = { Text(preset.label, maxLines = 1) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        draft = draft + CompatibleAiProviderConfig(
                            id = UUID.randomUUID().toString(),
                            name = "Custom provider",
                            baseUrl = "",
                            model = ""
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add custom endpoint")
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(draft, key = { it.id }) { provider ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                OutlinedTextField(
                                    value = provider.name,
                                    onValueChange = { value -> update(provider.id) { it.copy(name = value) } },
                                    label = { Text("Provider name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = provider.baseUrl,
                                    onValueChange = { value -> update(provider.id) { it.copy(baseUrl = value) } },
                                    label = { Text("Base URL") },
                                    placeholder = { Text("https://api.example.com/v1") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = provider.model,
                                    onValueChange = { value -> update(provider.id) { it.copy(model = value) } },
                                    label = { Text("Model ID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = provider.apiKey,
                                    onValueChange = { value -> update(provider.id) { it.copy(apiKey = value) } },
                                    label = { Text("API key (optional for local endpoints)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Switch(
                                        checked = provider.enabled,
                                        onCheckedChange = { enabled ->
                                            update(provider.id) { it.copy(enabled = enabled) }
                                        }
                                    )
                                    Text("Enabled", modifier = Modifier.weight(1f))
                                    IconButton(onClick = { draft = draft.filterNot { it.id == provider.id } }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove ${provider.name}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Done") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PlatformApiCredentialsDialog(
    credentials: List<PlatformApiCredential>,
    onSave: (List<PlatformApiCredential>) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(credentials) { mutableStateOf(credentials) }
    val platformPresets = listOf("Amazon AWS / Bedrock", "Oracle OCI", "Azure", "Custom")

    fun update(id: String, transform: (PlatformApiCredential) -> PlatformApiCredential) {
        draft = draft.map { credential -> if (credential.id == id) transform(credential) else credential }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved platform credentials") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "These entries are encrypted on this device. Saving credentials does not enable a vendor workflow unless the app has a dedicated integration for that service. Tap Save API Settings to persist changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(platformPresets) { platform ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                draft = draft + PlatformApiCredential(
                                    id = UUID.randomUUID().toString(),
                                    platformName = platform
                                )
                            },
                            label = { Text(platform) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(draft, key = { it.id }) { credential ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                OutlinedTextField(
                                    value = credential.platformName,
                                    onValueChange = { value -> update(credential.id) { it.copy(platformName = value) } },
                                    label = { Text("Platform / service") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = credential.accountLabel,
                                    onValueChange = { value -> update(credential.id) { it.copy(accountLabel = value) } },
                                    label = { Text("Account or project label") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = credential.endpointUrl,
                                    onValueChange = { value -> update(credential.id) { it.copy(endpointUrl = value) } },
                                    label = { Text("Endpoint URL (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = credential.apiKey,
                                    onValueChange = { value -> update(credential.id) { it.copy(apiKey = value) } },
                                    label = { Text("API key / token") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = credential.apiSecret,
                                    onValueChange = { value -> update(credential.id) { it.copy(apiSecret = value) } },
                                    label = { Text("API secret") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = credential.extraCredentials,
                                    onValueChange = { value ->
                                        update(credential.id) { it.copy(extraCredentials = value) }
                                    },
                                    label = { Text("Extra fields (region, tenant, fingerprint, etc.)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = { draft = draft.filterNot { it.id == credential.id } },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remove credential")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Done") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
