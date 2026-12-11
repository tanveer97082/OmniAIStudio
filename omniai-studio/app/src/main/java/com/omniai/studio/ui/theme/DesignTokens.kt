package com.omniai.studio.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Monochrome surfaces and semantic alert tokens for OmniAI-Studio.
 *
 * Dark surface hierarchy: #09090C, #13131A, #1B1B25, #232330.
 * Light surface hierarchy: #FFFFFF, #F5F5F7, #EAEAEF, #E2E2E8.
 * Semantic alert colors are reserved for statuses, warnings, and destructive actions.
 *
 * Strict Spacing Grid:
 * - Screen horizontal padding: 16dp
 * - Vertical section gap: 12dp
 * - Card inner padding: 12dp
 * - Minimum touch target: 48dp
 * - Max 2 primary actions visible per card (secondary actions in overflow DropdownMenu)
 */
object OmniDesignTokens {
    val Background = Color(0xFF09090C)
    val Surface = Color(0xFF13131A)
    val SurfaceElevated = Color(0xFF1B1B25)
    val BorderSubtle = Color(0xFF232330)
    val Primary = Color(0xFFFFFFFF)
    val OnPrimary = Color(0xFF000000)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)

    val LightBackground = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFF5F5F7)
    val LightSurfaceElevated = Color(0xFFEAEAEF)
    val LightBorderSubtle = Color(0xFFE2E2E8)
    val LightPrimary = Color(0xFF000000)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightTextPrimary = Color(0xFF000000)
    val LightTextSecondary = Color(0xFF636366)

    val AlertSuccess = Color(0xFF22C55E)
    val AlertWarning = Color(0xFFF59E0B)
    val AlertDanger = Color(0xFFEF4444)
    val AlertInfo = Color(0xFF3B82F6)
    val LightAlertSuccess = Color(0xFF16A34A)
    val LightAlertWarning = Color(0xFFD97706)
    val LightAlertDanger = Color(0xFFDC2626)
    val LightAlertInfo = Color(0xFF2563EB)

    // Compatibility aliases for existing screens and components.
    val CanvasBackground = Background
    val CardSurfaceLevel1 = Surface
    val CardBorderSubtle = BorderSubtle
    val ElevatedSurfaceLevel2 = SurfaceElevated
    val SubtleDivider = BorderSubtle
    val StatusSuccess = AlertSuccess
    val StatusWarning = AlertWarning
    val StatusDanger = AlertDanger
    val StatusInfo = AlertInfo

    // Strict Spacing Grid
    val ScreenHorizontalPadding: Dp = 16.dp
    val SectionVerticalGap: Dp = 12.dp
    val CardInnerPadding: Dp = 12.dp
    val ItemGap: Dp = 12.dp
    val CompactGap: Dp = 8.dp
    val MinTouchTarget: Dp = 48.dp
    val TopBarHeight: Dp = 56.dp

    // Radii & Borders
    val BorderWidth: Dp = 1.dp
    val CardRadius: Dp = 12.dp
    val SheetRadius: Dp = 24.dp
    val CapsuleRadius: Dp = 28.dp
    val ChipRadius: Dp = 12.dp

    // Dynamic Accent Alpha
    const val AccentContainerAlpha: Float = 0.12f
    const val AccentBorderAlpha: Float = 0.12f

    // Glass surface (for overlays / bottom sheets / hero cards)
    val GlassSurface = Color(0xFF13131A)
    val GlassBorder = Color(0x33FFFFFF)

    // Elevation shadow opacity layers (applied via Modifier.background + alpha border)
    val ShadowLow = Color(0x1A000000)
    val ShadowMid = Color(0x26000000)
    val ShadowHigh = Color(0x33000000)

    // Brand gradient: emerald → cyan for hero / CTA accents
    val BrandStart = Color(0xFF22C55E) // emerald
    val BrandEnd = Color(0xFF00E5FF)   // cyan
}

/**
 * Horizontal brand gradient brush (emerald → cyan) for hero cards and CTA accents.
 */
fun brandGradientBrush(width: Dp, height: Dp): Brush = Brush.horizontalGradient(
    colors = listOf(OmniDesignTokens.BrandStart, OmniDesignTokens.BrandEnd),
    start = Offset(0f, 0f),
    end = Offset(width.toPx(), height.toPx())
)

/**
 * Glass-surface card: subtle translucent surface with a thin highlight border,
 * ideal for hero cards and floating panels.
 */
@Composable
fun OmniGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = OmniDesignTokens.GlassBorder,
    containerColor: Color = OmniDesignTokens.GlassSurface,
    cornerRadius: Dp = OmniDesignTokens.CardRadius,
    contentPadding: Dp = OmniDesignTokens.CardInnerPadding,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = OmniDesignTokens.MinTouchTarget)
                .clickable(onClick = onClick),
            shape = shape,
            color = containerColor,
            border = BorderStroke(OmniDesignTokens.BorderWidth, borderColor),
            alpha = 0.96f
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(OmniDesignTokens.CompactGap),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(OmniDesignTokens.BorderWidth, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(OmniDesignTokens.CompactGap),
                content = content
            )
        }
    }
}

/**
 * Entrance fade + slight slide-up animation for list items and cards.
 */
@Composable
fun OmniEntrance(
    delayMillis: Long = 0,
    content: @Composable () -> Unit
) {
    val alpha by remember {
        animateFloatAsState(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 500,
                delayMillis = delayMillis,
                easing = FastOutSlowInEasing
            )
        )
    }
    val offsetY by remember {
        animateFloatAsState(
            initialValue = 12f,
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 500,
                delayMillis = delayMillis,
                easing = FastOutSlowInEasing
            )
        )
    }
    Box(
        modifier = Modifier
            .alpha(alpha)
            .offset(y = offsetY.dp)
    ) {
        content()
    }
}

enum class OmniAlertKind {
    SUCCESS,
    WARNING,
    DANGER,
    INFO
}

@Composable
fun omniAlertColor(kind: OmniAlertKind): Color {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return when (kind) {
        OmniAlertKind.SUCCESS -> if (isLight) OmniDesignTokens.LightAlertSuccess else OmniDesignTokens.AlertSuccess
        OmniAlertKind.WARNING -> if (isLight) OmniDesignTokens.LightAlertWarning else OmniDesignTokens.AlertWarning
        OmniAlertKind.DANGER -> if (isLight) OmniDesignTokens.LightAlertDanger else OmniDesignTokens.AlertDanger
        OmniAlertKind.INFO -> if (isLight) OmniDesignTokens.LightAlertInfo else OmniDesignTokens.AlertInfo
    }
}

/**
 * Returns the 12% alpha tinted container color for chips, badges, and icon wells.
 */
fun Color.omniAccentContainer(): Color = this.copy(alpha = OmniDesignTokens.AccentContainerAlpha)

/**
 * Returns the subtle accented border tint.
 */
fun Color.omniAccentBorder(): Color = this.copy(alpha = OmniDesignTokens.AccentBorderAlpha)

/**
 * Level 1 card using the active theme surface, subtle 1dp border, and compact padding.
 */
@Composable
fun OmniSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    cornerRadius: Dp = OmniDesignTokens.CardRadius,
    contentPadding: Dp = OmniDesignTokens.CardInnerPadding,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        ElevatedCard(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
        ) {
            Surface(
                color = Color.Transparent,
                shape = shape,
                border = BorderStroke(OmniDesignTokens.BorderWidth, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(OmniDesignTokens.CompactGap),
                    content = content
                )
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(OmniDesignTokens.BorderWidth, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(OmniDesignTokens.CompactGap),
                content = content
            )
        }
    }
}

/**
 * Compact pill badge with a subtle accent tint.
 */
@Composable
fun OmniAccentBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(OmniDesignTokens.ChipRadius),
        color = accent.omniAccentContainer(),
        border = BorderStroke(OmniDesignTokens.BorderWidth, accent.omniAccentBorder())
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Section header with consistent typography and optional trailing action.
 */
@Composable
fun OmniSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Overflow action item for keeping cards clean (max 2 visible primary actions).
 */
data class OmniOverflowAction(
    val label: String,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Standardized 48dp touch-target overflow menu button (`⋮`).
 */
@Composable
fun OmniOverflowMenuButton(
    actions: List<OmniOverflowAction>,
    contentDescription: String = "More options",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.defaultMinSize(
                minWidth = OmniDesignTokens.MinTouchTarget,
                minHeight = OmniDesignTokens.MinTouchTarget
            )
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = contentDescription,
                tint = colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(colorScheme.surfaceVariant)
        ) {
            actions.forEach { item ->
                val tint = if (item.isDestructive) colorScheme.error else colorScheme.onSurface
                DropdownMenuItem(
                    text = {
                        Text(
                            text = item.label,
                            color = if (item.enabled) tint else colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = item.icon?.let { icon ->
                        {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (item.enabled) tint else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    enabled = item.enabled,
                    onClick = {
                        expanded = false
                        item.onClick()
                    }
                )
            }
        }
    }
}

/**
 * Crisp, intentional empty state with centered icon well, 1-line helper text,
 * and single primary action CTA.
 */
@Composable
fun OmniEmptyState(
    icon: ImageVector,
    title: String,
    helperText: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(OmniDesignTokens.CardRadius),
        color = colorScheme.surface,
        border = BorderStroke(OmniDesignTokens.BorderWidth, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary.omniAccentContainer()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    modifier = Modifier.defaultMinSize(minHeight = OmniDesignTokens.MinTouchTarget),
                    shape = RoundedCornerShape(OmniDesignTokens.ChipRadius)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/**
 * Lightweight Compose-only skeleton shimmer card for loading states (zero extra dependencies).
 */
@Composable
fun OmniSkeletonCard(
    modifier: Modifier = Modifier,
    lineCount: Int = 3
) {
    val transition = rememberInfiniteTransition(label = "omni_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val shimmerBrush = Brush.horizontalGradient(
        colors = listOf(
            baseColor.copy(alpha = alpha * 0.6f),
            baseColor.copy(alpha = alpha),
            baseColor.copy(alpha = alpha * 0.6f)
        )
    )
    OmniSurfaceCard(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        repeat(lineCount.coerceIn(1, 5)) { index ->
            val widthFraction = if (index == lineCount - 1) 0.7f else 1f
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
        }
    }
}
