package com.omniai.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.omniai.studio.settings.StudioTabId
import com.omniai.studio.viewmodel.OmniAiViewModel

private data class PaletteActionItem(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onExecute: () -> Unit
)

/**
 * Universal Command Palette (Spotlight / Ctrl+K modal) searching Settings items,
 * Saved Chat Threads, Scripts, Projects, and Quick Actions.
 */
@Composable
fun CommandPaletteDialog(
    viewModel: OmniAiViewModel,
    onDismiss: () -> Unit,
    onNavigateTab: (StudioTabId) -> Unit,
    onOpenOverlay: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val threads by viewModel.chatThreads.collectAsState()
    var query by remember { mutableStateOf("") }

    val trimmed = query.trim()
    val quickActions = remember(onNavigateTab, onOpenOverlay, onDismiss) {
        listOf(
            PaletteActionItem(
                id = "act_chat",
                category = "Quick Action",
                title = "Open Chat",
                subtitle = "Minimal AI chat, OCR, voice, and scripts",
                icon = Icons.Filled.ChatBubble,
                onExecute = { onOpenOverlay("NONE"); onNavigateTab(StudioTabId.CHAT); onDismiss() }
            ),
            PaletteActionItem(
                id = "act_gallery",
                category = "Quick Action",
                title = "Open Publish & Gallery",
                subtitle = "Downloaded videos and social publishing",
                icon = Icons.Filled.Download,
                onExecute = { onOpenOverlay("NONE"); onNavigateTab(StudioTabId.GALLERY); onDismiss() }
            ),
            PaletteActionItem(
                id = "act_cloud_account",
                category = "Quick Action",
                title = "Open Cloud DB & Roles (Supabase Sync)",
                subtitle = "Google OAuth PKCE, GZIP Text Delta Sync, Team RBAC & Pending Approvals",
                icon = Icons.Filled.AdminPanelSettings,
                onExecute = { onOpenOverlay("CLOUD_ACCOUNT"); onDismiss() }
            ),
            PaletteActionItem(
                id = "act_backup",
                category = "Quick Action",
                title = "Open Backup & Sync Center",
                subtitle = "AES-256-GCM Export, GitHub Cloud Sync, Telegram & Rolling Snapshots",
                icon = Icons.Filled.CloudSync,
                onExecute = { onOpenOverlay("BACKUP_CENTER"); onDismiss() }
            ),
            PaletteActionItem(
                id = "act_settings",
                category = "Settings",
                title = "Open Settings Hub",
                subtitle = "Appearance, AI Engine, RSS Agent, Duress PIN & Diagnostics",
                icon = Icons.Filled.Settings,
                onExecute = { onOpenOverlay("SETTINGS_HUB"); onDismiss() }
            ),
            PaletteActionItem(
                id = "act_director",
                category = "Quick Action",
                title = "Go to Video Director & Storyboards",
                subtitle = "Generate Wan 2.1 scenes and launch Dual-GPU Kaggle renders",
                icon = Icons.Filled.Settings,
                onExecute = { onOpenOverlay("NONE"); onNavigateTab(StudioTabId.DIRECTOR); onDismiss() }
            )
        )
    }

    val allItems = buildList {
        addAll(quickActions)

        threads.take(12).forEach { thread ->
            add(
                PaletteActionItem(
                    id = "chat_${thread.id}",
                    category = "Chat Thread",
                    title = thread.title,
                    subtitle = "Resume conversation in AI Chat Studio",
                    icon = Icons.Filled.ChatBubble,
                    onExecute = {
                        viewModel.selectThread(thread.id)
                        onOpenOverlay("NONE")
                        onNavigateTab(StudioTabId.CHAT)
                        onDismiss()
                    }
                )
            )
        }
    }

    val filtered = if (trimmed.isBlank()) {
        allItems.take(14)
    } else {
        allItems.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.subtitle.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colorScheme.primary)
                Text("Universal Command Palette", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search settings, chats, snippets or type '> sysinfo'...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        filtered.firstOrNull()?.onExecute?.invoke()
                    }),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { item.onExecute() }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(item.icon, contentDescription = null, tint = colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = item.category,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
