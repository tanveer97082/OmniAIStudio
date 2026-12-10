package com.omniai.studio.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omniai.studio.settings.UiDensity
import com.omniai.studio.settings.UiThemePreset
import com.omniai.studio.ui.theme.OmniAlertKind
import com.omniai.studio.ui.theme.omniAlertColor
import com.omniai.studio.viewmodel.OmniAiViewModel
import kotlin.math.roundToInt

@Composable
fun UiThemeStudioScreen(
    viewModel: OmniAiViewModel,
    onBack: () -> Unit
) {
    val uiConfig by viewModel.uiConfig.collectAsState()
    val colorScheme = MaterialTheme.colorScheme
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var exportedJson by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Appearance", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Pure monochrome. Semantic color is reserved for status.",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = viewModel::resetUiCustomizationDefaults) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset appearance")
                }
            }
        }

        item {
            AppearanceCard(title = "Theme mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeModeChip(
                        text = "Pure Black",
                        selected = uiConfig.themePreset != UiThemePreset.MINIMAL_LIGHT &&
                            uiConfig.themePreset != UiThemePreset.MATERIAL_YOU,
                        onClick = { viewModel.setThemePreset(UiThemePreset.AMOLED_BLACK) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeChip(
                        text = "Pure White",
                        selected = uiConfig.themePreset == UiThemePreset.MINIMAL_LIGHT,
                        onClick = { viewModel.setThemePreset(UiThemePreset.MINIMAL_LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (supportsDynamicColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Dynamic", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Use Android's Material You colors",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiConfig.themePreset == UiThemePreset.MATERIAL_YOU,
                            onCheckedChange = { enabled ->
                                viewModel.setThemePreset(
                                    if (enabled) UiThemePreset.MATERIAL_YOU else UiThemePreset.AMOLED_BLACK
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            AppearanceCard(title = "Alertness preview") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AlertPreviewPill("Healthy", omniAlertColor(OmniAlertKind.SUCCESS), Modifier.weight(1f))
                    AlertPreviewPill("Warning", omniAlertColor(OmniAlertKind.WARNING), Modifier.weight(1f))
                    AlertPreviewPill("Critical", omniAlertColor(OmniAlertKind.DANGER), Modifier.weight(1f))
                    AlertPreviewPill("Active", omniAlertColor(OmniAlertKind.INFO), Modifier.weight(1f))
                }
            }
        }

        item {
            AppearanceCard(title = "Typography & density") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Font size", style = MaterialTheme.typography.bodyMedium)
                    Text("${uiConfig.fontSizeSp}sp", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = uiConfig.fontSizeSp.toFloat(),
                    onValueChange = { viewModel.setUiFontSizeSp(it.roundToInt()) },
                    valueRange = 12f..18f,
                    steps = 5
                )
                CompactChoices(
                    label = "UI density",
                    options = listOf(UiDensity.COMPACT, UiDensity.NORMAL),
                    selected = uiConfig.uiDensity,
                    optionLabel = { it.label },
                    onSelected = viewModel::setUiDensity
                )
                CompactChoices(
                    label = "Card radius",
                    options = listOf(4, 12),
                    selected = if (uiConfig.cardCornerRadiusDp <= 4) 4 else 12,
                    optionLabel = { if (it == 4) "Sharp 4dp" else "Minimal 12dp" },
                    onSelected = viewModel::setCardCornerRadiusDp
                )
            }
        }

        item {
            AppearanceCard(title = "Interaction") {
                PreferenceSwitch(
                    title = "Haptic feedback",
                    checked = uiConfig.hapticFeedbackEnabled,
                    onCheckedChange = viewModel::setHapticFeedbackEnabled
                )
                PreferenceSwitch(
                    title = "Reduced animations",
                    checked = uiConfig.reducedAnimations,
                    onCheckedChange = viewModel::setReducedAnimations
                )
            }
        }

        item {
            AppearanceCard(title = "Theme JSON") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { exportedJson = viewModel.exportThemeConfigJson() },
                        label = { Text("Export JSON") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showImportDialog = true },
                        label = { Text("Import JSON") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (exportedJson.isNotBlank()) {
                    Text(
                        text = exportedJson,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showImportDialog) {
        var importText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Theme JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste exported Theme Studio JSON...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.importThemeConfigJson(importText)
                    showImportDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AppearanceCard(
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ThemeModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, maxLines = 1) },
        modifier = modifier
    )
}

@Composable
private fun AlertPreviewPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(6.dp),
                shape = CircleShape,
                color = color
            ) {}
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun <T> CompactChoices(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelected(option) },
                    label = { Text(optionLabel(option)) }
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
