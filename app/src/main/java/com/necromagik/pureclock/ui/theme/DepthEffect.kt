package com.necromagik.pureclock.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Превращает контейнер в объёмный 3D-элемент с корректной физикой света
 * как на тёмных/AMOLED, так и на светлых экранах.
 */
fun Modifier.pure3DEffect(
    shape: Shape = RoundedCornerShape(20.dp),
    accentColor: Color = Color(0xFF00E676),
    depthDp: Dp = 8.dp,
    is3dEnabled: Boolean = true,
    isGlowEnabled: Boolean = true,
    surfaceColor: Color = Color(0xFF141720)
): Modifier {
    val isLightSurface = surfaceColor.luminance() > 0.5f

    if (!is3dEnabled) {
        val flatBorder = if (isLightSurface) {
            Color(0xFF0F172A).copy(alpha = 0.10f)
        } else {
            Color.White.copy(alpha = 0.08f)
        }
        return this
            .clip(shape)
            .background(surfaceColor)
            .border(width = 1.dp, color = flatBorder, shape = shape)
    }

    val elevation = if (depthDp > 0.dp) depthDp else 4.dp

    if (isLightSurface) {
        // Светлая тема: чистая физическая тень + чёткая окантовка карточки
        val neutralShadow = Color(0xFF0F172A)
        val shadowElevation = (elevation * 0.75f).coerceIn(2.dp, 12.dp)
        val borderBrush = if (isGlowEnabled) {
            Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.32f),
                    neutralShadow.copy(alpha = 0.09f),
                    neutralShadow.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    neutralShadow.copy(alpha = 0.07f),
                    neutralShadow.copy(alpha = 0.12f)
                )
            )
        }

        val subtleBottomTint = Color(
            red = (surfaceColor.red * 0.975f).coerceIn(0f, 1f),
            green = (surfaceColor.green * 0.978f).coerceIn(0f, 1f),
            blue = (surfaceColor.blue * 0.985f).coerceIn(0f, 1f),
            alpha = 1f
        )

        return this
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = if (isGlowEnabled) accentColor.copy(alpha = 0.18f) else neutralShadow.copy(alpha = 0.14f),
                spotColor = neutralShadow.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(surfaceColor, subtleBottomTint)
                )
            )
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = shape
            )
    }

    // Тёмная / AMOLED тема: верхний блик + акцентное рассеивание
    val ambientAlpha = if (isGlowEnabled) 0.50f else 0.22f
    val spotAlpha = if (isGlowEnabled) 0.34f else 0.14f
    val borderAlpha = if (isGlowEnabled) 0.48f else 0.18f

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = accentColor.copy(alpha = ambientAlpha),
            spotColor = accentColor.copy(alpha = spotAlpha)
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    surfaceColor.copy(alpha = 1f),
                    surfaceColor.copy(alpha = 0.86f)
                )
            )
        )
        .border(
            width = 1.15.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = borderAlpha),
                    Color.White.copy(alpha = 0.14f),
                    accentColor.copy(alpha = borderAlpha * 0.18f),
                    Color.White.copy(alpha = 0.04f)
                )
            ),
            shape = shape
        )
}