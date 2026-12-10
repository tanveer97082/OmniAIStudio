package com.omniai.studio.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniai.studio.settings.AppFontFamily
import com.omniai.studio.settings.UiCustomizationConfig
import com.omniai.studio.settings.UiThemePreset

// Canonical AMOLED anchors (mirror OmniDesignTokens.Background / Surface).
val AmoledBlack = Color(0xFF09090C)
val AmoledSurface = Color(0xFF13131A)
val AmoledSurfaceVariant = OmniDesignTokens.SurfaceElevated
val AmoledBorder = OmniDesignTokens.BorderSubtle
val EmeraldAccent = OmniDesignTokens.AlertSuccess
val EmeraldContainer = OmniDesignTokens.AlertSuccess.copy(alpha = 0.12f)
val CyanSecondary = OmniDesignTokens.AlertInfo
val AmberWarning = OmniDesignTokens.AlertWarning
val CrimsonDanger = OmniDesignTokens.AlertDanger
val TextPrimary = OmniDesignTokens.TextPrimary
val TextSecondary = OmniDesignTokens.TextSecondary

// 4 dynamic Material 3 accent hex colors referenced by the settings audit.
val AccentPurple = "#BB86FC"
val AccentGreen = "#00E676"
val AccentCyan = "#00E5FF"
val AccentRed = "#FF5252"

val LocalUiConfig = staticCompositionLocalOf { UiCustomizationConfig() }

enum class ThemeAccent(
    val label: String,
    val hexLabel: String,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color
) {
    CYBER_PURPLE("Cyber Purple", "#FFFFFF", Color.White, Color.Black, Color(0xFF24242A), Color.White),
    MATRIX_GREEN("Matrix Green", "#FFFFFF", Color.White, Color.Black, Color(0xFF24242A), Color.White),
    ELECTRIC_CYAN("Electric Cyan", "#FFFFFF", Color.White, Color.Black, Color(0xFF24242A), Color.White),
    CRIMSON_RED("Crimson Red", "#FFFFFF", Color.White, Color.Black, Color(0xFF24242A), Color.White);

    companion object {
        fun fromStoredName(raw: String?): ThemeAccent =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MATRIX_GREEN
    }
}

fun parseHexColorOrFallback(hex: String, fallback: Color = Color.White): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching {
        Color((0xFF000000L or clean.toLong(16)).toInt())
    }.getOrDefault(fallback)
}

private fun pureDarkColorScheme() = darkColorScheme(
    primary = OmniDesignTokens.Primary,
    onPrimary = OmniDesignTokens.OnPrimary,
    primaryContainer = OmniDesignTokens.SurfaceElevated,
    onPrimaryContainer = OmniDesignTokens.TextPrimary,
    secondary = OmniDesignTokens.TextSecondary,
    onSecondary = OmniDesignTokens.Background,
    secondaryContainer = OmniDesignTokens.SurfaceElevated,
    onSecondaryContainer = OmniDesignTokens.TextPrimary,
    tertiary = OmniDesignTokens.TextSecondary,
    background = OmniDesignTokens.Background,
    onBackground = OmniDesignTokens.TextPrimary,
    surface = OmniDesignTokens.Surface,
    onSurface = OmniDesignTokens.TextPrimary,
    surfaceVariant = OmniDesignTokens.SurfaceElevated,
    onSurfaceVariant = OmniDesignTokens.TextSecondary,
    outline = OmniDesignTokens.BorderSubtle,
    outlineVariant = OmniDesignTokens.BorderSubtle,
    error = OmniDesignTokens.AlertDanger,
    onError = Color.White
)

private fun pureLightColorScheme() = lightColorScheme(
    primary = OmniDesignTokens.LightPrimary,
    onPrimary = OmniDesignTokens.LightOnPrimary,
    primaryContainer = OmniDesignTokens.LightSurfaceElevated,
    onPrimaryContainer = OmniDesignTokens.LightTextPrimary,
    secondary = OmniDesignTokens.LightTextSecondary,
    onSecondary = OmniDesignTokens.LightBackground,
    secondaryContainer = OmniDesignTokens.LightSurfaceElevated,
    onSecondaryContainer = OmniDesignTokens.LightTextPrimary,
    tertiary = OmniDesignTokens.LightTextSecondary,
    background = OmniDesignTokens.LightBackground,
    onBackground = OmniDesignTokens.LightTextPrimary,
    surface = OmniDesignTokens.LightSurface,
    onSurface = OmniDesignTokens.LightTextPrimary,
    surfaceVariant = OmniDesignTokens.LightSurfaceElevated,
    onSurfaceVariant = OmniDesignTokens.LightTextSecondary,
    outline = OmniDesignTokens.LightBorderSubtle,
    outlineVariant = OmniDesignTokens.LightBorderSubtle,
    error = OmniDesignTokens.LightAlertDanger,
    onError = Color.White
)

private fun buildColorScheme(preset: UiThemePreset, dynamicScheme: ColorScheme?): ColorScheme =
    when (preset) {
        UiThemePreset.MINIMAL_LIGHT -> pureLightColorScheme()
        UiThemePreset.MATERIAL_YOU -> dynamicScheme ?: pureDarkColorScheme()
        UiThemePreset.AMOLED_BLACK -> pureDarkColorScheme()
    }

private fun buildTypography(
    fontPref: AppFontFamily,
    fontSizeSp: Int,
    colorScheme: ColorScheme
): Typography {
    val primaryFamily = when (fontPref) {
        AppFontFamily.DEFAULT_SANS -> FontFamily.SansSerif
        AppFontFamily.MONOSPACE -> FontFamily.Monospace
        AppFontFamily.SERIF -> FontFamily.Serif
    }
    val scale = fontSizeSp.coerceIn(12, 18) / 14f
    return Typography(
        headlineSmall = TextStyle(
            fontFamily = primaryFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp * scale,
            lineHeight = 26.sp * scale,
            color = colorScheme.onSurface
        ),
        titleMedium = TextStyle(
            fontFamily = primaryFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp * scale,
            lineHeight = 22.sp * scale,
            color = colorScheme.onSurface
        ),
        bodyMedium = TextStyle(
            fontFamily = primaryFamily,
            fontWeight = FontWeight.Normal,
            fontSize = fontSizeSp.sp,
            lineHeight = 20.sp * scale,
            color = colorScheme.onSurface
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp * scale,
            lineHeight = 16.sp * scale,
            color = colorScheme.onSurfaceVariant
        )
    )
}

@Composable
fun OmniAiAmoledTheme(
    accent: ThemeAccent = ThemeAccent.MATRIX_GREEN,
    uiConfig: UiCustomizationConfig = UiCustomizationConfig(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicScheme = if (
        uiConfig.themePreset == UiThemePreset.MATERIAL_YOU &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        dynamicDarkColorScheme(context)
    } else {
        null
    }
    val colorScheme = buildColorScheme(uiConfig.themePreset, dynamicScheme)
    val radius = uiConfig.cardCornerRadiusDp.coerceIn(0, 24)
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((radius / 3).coerceAtLeast(0).dp),
        small = RoundedCornerShape((radius / 2).coerceAtLeast(0).dp),
        medium = RoundedCornerShape(radius.dp),
        large = RoundedCornerShape((radius + 4).coerceAtMost(28).dp),
        extraLarge = RoundedCornerShape((radius + 8).coerceAtMost(32).dp)
    )

    CompositionLocalProvider(LocalUiConfig provides uiConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(uiConfig.appFontFamily, uiConfig.fontSizeSp, colorScheme),
            shapes = shapes,
            content = content
        )
    }
}
