package com.omniai.studio.ui.screens

import android.graphics.BitmapFactory
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omniai.studio.cloud.CloudUserRole
import com.omniai.studio.profile.UserProfile
import com.omniai.studio.ui.theme.OmniAlertKind
import com.omniai.studio.ui.theme.OmniDesignTokens
import com.omniai.studio.ui.theme.omniAlertColor
import com.omniai.studio.viewmodel.OmniAiViewModel
import java.io.File

@Composable
fun ProfileAvatar(
    profile: UserProfile,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val image = remember(profile.avatarPath, profile.avatarVersion) {
        profile.avatarPath.takeIf { it.isNotBlank() && File(it).isFile }
            ?.let { path -> BitmapFactory.decodeFile(path)?.asImageBitmap() }
    }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                val initials = profile.displayName.trim()
                    .split(Regex("\\s+"))
                    .filter(String::isNotBlank)
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "M" }
                Text(
                    text = initials,
                    color = colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ProfileManagementScreen(
    viewModel: OmniAiViewModel,
    onBack: () -> Unit,
    onOpenCloudAccount: () -> Unit,
    onOpenBackupCenter: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val profile by viewModel.userProfile.collectAsState()
    val session by viewModel.cloudSessionState.collectAsState()
    val syncStatus by viewModel.cloudSyncStatus.collectAsState()
    val chats by viewModel.allWorkspaceChatThreads.collectAsState()
    val scripts by viewModel.videoScriptsWithRelations.collectAsState()
    val projects by viewModel.projects.collectAsState()

    var displayName by remember(profile.displayName, session.displayName) {
        mutableStateOf(profile.displayName.ifBlank { session.displayName })
    }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var shortBio by remember(profile.shortBio) { mutableStateOf(profile.shortBio) }
    var contactEmail by remember(profile.contactEmail, session.email) {
        mutableStateOf(profile.contactEmail.ifBlank { session.email })
    }
    var aboutMeForAi by remember(profile.aboutMeForAi) { mutableStateOf(profile.aboutMeForAi) }
    var showAiContext by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(viewModel::saveProfileAvatar)
    }
    val launchPhotoPicker = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val roleColor = roleAlertColor(session.role)
    val syncColor = when {
        syncStatus.isSyncing -> omniAlertColor(OmniAlertKind.INFO)
        syncStatus.lastMessage.contains("fail", ignoreCase = true) ||
            syncStatus.lastMessage.contains("error", ignoreCase = true) -> omniAlertColor(OmniAlertKind.DANGER)
        syncStatus.lastSyncedAtMs > 0L -> omniAlertColor(OmniAlertKind.SUCCESS)
        else -> omniAlertColor(OmniAlertKind.WARNING)
    }
    val syncLabel = when {
        syncStatus.isSyncing -> "Syncing"
        syncStatus.lastSyncedAtMs > 0L ->
            DateUtils.getRelativeTimeSpanString(syncStatus.lastSyncedAtMs).toString()
        else -> "Never"
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Personal Profile", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = OmniDesignTokens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProfileSectionCard(title = "Identity") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            profile = profile.copy(displayName = displayName),
                            size = 72.dp,
                            modifier = Modifier.clickable(onClick = launchPhotoPicker)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = launchPhotoPicker
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Change Photo")
                            }
                            if (profile.avatarPath.isNotBlank()) {
                                TextButton(onClick = viewModel::removeProfileAvatar) {
                                    Icon(Icons.Filled.RemoveCircleOutline, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove Photo", color = omniAlertColor(OmniAlertKind.DANGER))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80); formError = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Username / Handle") },
                        placeholder = { Text("@handle") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = shortBio,
                        onValueChange = { shortBio = it.take(180) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Short Bio / Role") },
                        minLines = 2,
                        maxLines = 3,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it.take(254) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Contact Email") },
                        singleLine = true
                    )
                    formError?.let { Text(it, color = colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                    Button(
                        onClick = {
                            if (displayName.isBlank()) {
                                formError = "Enter a display name to save your profile."
                            } else {
                                formError = null
                                viewModel.saveUserProfile(
                                    profile.copy(
                                        displayName = displayName.trim(),
                                        username = username.trim().removePrefix("@"),
                                        shortBio = shortBio.trim(),
                                        contactEmail = contactEmail.trim(),
                                        aboutMeForAi = aboutMeForAi,
                                        aboutMeForAiEnabled = profile.aboutMeForAiEnabled
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile")
                    }
                }
            }

            item {
                ProfileSectionCard(title = "Personal AI Context") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAiContext = !showAiContext },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("About Me for AI Replies", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Optional preferences for tone and language.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.aboutMeForAiEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.saveUserProfile(
                                    profile.copy(
                                        aboutMeForAiEnabled = enabled,
                                        aboutMeForAi = aboutMeForAi
                                    )
                                )
                            }
                        )
                        Icon(
                            imageVector = if (showAiContext) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showAiContext) "Collapse AI context" else "Expand AI context"
                        )
                    }
                    if (showAiContext) {
                        OutlinedTextField(
                            value = aboutMeForAi,
                            onValueChange = { aboutMeForAi = it.take(1200) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Preferences, language, or response style") },
                            minLines = 3,
                            maxLines = 5,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            )
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.saveUserProfile(
                                    profile.copy(
                                        aboutMeForAiEnabled = profile.aboutMeForAiEnabled,
                                        aboutMeForAi = aboutMeForAi
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save AI Context") }
                    }
                }
            }

            item {
                ProfileSectionCard(title = "Account, Security & Device") {
                    ProfileStatusRow(
                        title = "Google Auth",
                        value = if (session.isSignedIn) session.email.ifBlank { "Signed in" } else "Local only",
                        color = if (session.isSignedIn) roleColor else colorScheme.onSurfaceVariant,
                        icon = if (session.isSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudOff
                    )
                    ProfileStatusRow(
                        title = "Assigned Role",
                        value = roleLabel(session.role),
                        color = roleColor,
                        icon = Icons.Filled.Person
                    )
                    ProfileStatusRow(
                        title = "Device",
                        value = session.deviceName.ifBlank { android.os.Build.MODEL },
                        color = colorScheme.onSurfaceVariant,
                        icon = Icons.Filled.Person
                    )
                    ProfileStatusRow(
                        title = "Last Cloud Sync",
                        value = syncLabel,
                        color = syncColor,
                        icon = Icons.Filled.CloudDone
                    )
                    ProfileActionRow("Manage Cloud DB & Team Roles", onOpenCloudAccount)
                    ProfileActionRow("Backup & Export Profile", onOpenBackupCenter)
                    if (session.isSignedIn) {
                        OutlinedButton(
                            onClick = viewModel::signOutCloud,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, omniAlertColor(OmniAlertKind.DANGER)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = omniAlertColor(OmniAlertKind.DANGER)
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.startGoogleCloudSignIn(context) },
                            enabled = session.isConfigured,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign In with Google")
                        }
                    }
                }
            }

            item {
                ProfileSectionCard(title = "Activity") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStat("Chats", chats.size, Modifier.weight(1f))
                        ProfileStat("Scripts", scripts.size, Modifier.weight(1f))
                        ProfileStat("Projects", projects.size, Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                content()
            }
        )
    }
}

@Composable
private fun ProfileStatusRow(
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(value, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun ProfileActionRow(title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun roleLabel(role: CloudUserRole): String = when (role) {
    CloudUserRole.OWNER -> "OWNER"
    CloudUserRole.EDITOR -> "EDITOR"
    CloudUserRole.VIEWER -> "VIEWER"
    CloudUserRole.PENDING -> "PENDING"
    CloudUserRole.OFFLINE_LOCAL -> "LOCAL"
}

@Composable
private fun roleAlertColor(role: CloudUserRole): Color = when (role) {
    CloudUserRole.OWNER, CloudUserRole.EDITOR, CloudUserRole.VIEWER -> omniAlertColor(OmniAlertKind.SUCCESS)
    CloudUserRole.PENDING -> omniAlertColor(OmniAlertKind.WARNING)
    CloudUserRole.OFFLINE_LOCAL -> MaterialTheme.colorScheme.onSurfaceVariant
}
