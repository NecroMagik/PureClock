package com.necromagik.pureclock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class PureClockThemeConfig(
    val accentColor: Color = Color.Unspecified,
    val cardCornerRadius: Dp = 24.dp,
    val isDark: Boolean = true,
    val isAmoled: Boolean = false,
    val is3dEnabled: Boolean = true,
    val isGlowEnabled: Boolean = true,
    val depthIntensityDp: Dp = 8.dp
)

val LocalPureClockConfig = staticCompositionLocalOf { PureClockThemeConfig() }

@Composable
fun PureClockTheme(
    themeMode: String = "SYSTEM",
    isPureMonocolor: Boolean = false,
    accentColor: Color = SystemThemeUtils.rememberSystemAccentColor(),
    cardCornerRadiusDp: Int = 20,
    is3dEnabled: Boolean = true,
    isGlowEnabled: Boolean = true,
    depthIntensityDp: Int = 8,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }

    val resolvedAccent = SystemThemeUtils.adaptAccentForTheme(accentColor, isDark = isDark)
    val onAccent = SystemThemeUtils.getContrastingColor(resolvedAccent)

    val darkBg = if (isPureMonocolor) PureBlack else DarkBackground
    val darkCard = if (isPureMonocolor) DarkAmoledSurface else DarkSurface

    // В светлой теме фон и карточки всегда разведены по яркости, иначе пропадает глубина
    val lightBg = if (isPureMonocolor) PureWhite else LightBackground
    val lightCard = if (isPureMonocolor) LightPureSurface else LightSurface

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = resolvedAccent,
            onPrimary = onAccent,
            primaryContainer = resolvedAccent.copy(alpha = 0.20f),
            onPrimaryContainer = resolvedAccent,
            secondary = resolvedAccent,
            onSecondary = onAccent,
            secondaryContainer = resolvedAccent.copy(alpha = 0.16f),
            onSecondaryContainer = resolvedAccent,
            background = darkBg,
            onBackground = DarkTextPrimary,
            surface = darkCard,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant
        )
    } else {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = onAccent,
            primaryContainer = resolvedAccent.copy(alpha = 0.14f),
            onPrimaryContainer = resolvedAccent,
            secondary = resolvedAccent,
            onSecondary = onAccent,
            secondaryContainer = resolvedAccent.copy(alpha = 0.14f),
            onSecondaryContainer = LightTextPrimary,
            background = lightBg,
            onBackground = LightTextPrimary,
            surface = lightCard,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightTextSecondary,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant
        )
    }

    val customShapes = Shapes(
        small = RoundedCornerShape((cardCornerRadiusDp / 2).dp),
        medium = RoundedCornerShape(cardCornerRadiusDp.dp),
        large = RoundedCornerShape((cardCornerRadiusDp * 1.25).toInt().dp)
    )

    val config = PureClockThemeConfig(
        accentColor = resolvedAccent,
        cardCornerRadius = cardCornerRadiusDp.dp,
        isDark = isDark,
        isAmoled = isPureMonocolor,
        is3dEnabled = is3dEnabled,
        isGlowEnabled = isGlowEnabled,
        depthIntensityDp = depthIntensityDp.dp
    )

    CompositionLocalProvider(LocalPureClockConfig provides config) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = customShapes,
            typography = Typography,
            content = content
        )
    }
}