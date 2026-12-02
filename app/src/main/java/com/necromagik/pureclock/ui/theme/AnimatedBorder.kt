package com.necromagik.pureclock.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.pureAnimatedBorder(
    shape: Shape,
    accentColor: Color,
    borderWidth: Dp = 1.5.dp,
    enabled: Boolean = true,
    durationMillis: Int = 3000
): Modifier = composed {
    val isDark = LocalPureClockConfig.current.isDark

    if (!enabled) {
        val inactiveColor = if (isDark) {
            Color.White.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.60f)
        }
        return@composed this.border(1.dp, inactiveColor, shape)
    }

    val transition = rememberInfiniteTransition(label = "BorderShimmer")
    val offsetProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BorderOffset"
    )

    val breathingAlpha by transition.animateFloat(
        initialValue = if (isDark) 0.35f else 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BorderPulse"
    )

    val baseAlpha = if (isDark) 0.15f else 0.25f
    val gradientBrush = Brush.linearGradient(
        0.0f to accentColor.copy(alpha = baseAlpha),
        (offsetProgress * 0.5f).coerceIn(0.05f, 0.95f) to accentColor.copy(alpha = breathingAlpha),
        1.0f to accentColor.copy(alpha = baseAlpha + 0.05f)
    )

    this.border(
        width = borderWidth,
        brush = gradientBrush,
        shape = shape
    )
}