package com.necromagik.pureclock.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt

object SystemThemeUtils {

    const val SYSTEM_MONET_KEY = "SYSTEM_MONET"
    private const val FALLBACK_DARK_HEX = "#00E676"
    private const val FALLBACK_LIGHT_HEX = "#008A45"

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun getSystemAccentHex(context: Context, isDark: Boolean = true): String {
        return if (isDynamicColorSupported()) {
            try {
                val dynamicScheme = if (isDark) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
                val argb = dynamicScheme.primary.toArgb()
                String.format("#%06X", 0xFFFFFF and argb)
            } catch (_: Exception) {
                if (isDark) FALLBACK_DARK_HEX else FALLBACK_LIGHT_HEX
            }
        } else {
            if (isDark) FALLBACK_DARK_HEX else FALLBACK_LIGHT_HEX
        }
    }

    @Composable
    @ReadOnlyComposable
    fun rememberSystemAccentColor(isDark: Boolean = isSystemInDarkTheme()): Color {
        val context = LocalContext.current
        return Color(getSystemAccentHex(context, isDark).toColorInt())
    }

    /**
     * Адаптирует любой акцентный цвет (включая неон, белый, чёрный и пастельный Monet)
     * под целевую тему так, чтобы контраст текста/иконок был не ниже WCAG AA (4.5:1).
     */
    fun adaptAccentForTheme(accentColor: Color, isDark: Boolean): Color {
        val argb = accentColor.toArgb()
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)

        if (!isDark) {
            // Белый/почти белый акцент в светлой теме переводим в глубокий графит
            if (hsl[1] < 0.08f && hsl[2] > 0.80f) {
                return Color(0xFF161922)
            }
            val referenceBg = 0xFFFFFFFF.toInt()
            var candidate = argb
            var safety = 0
            while (ColorUtils.calculateContrast(candidate, referenceBg) < 4.5 && hsl[2] > 0.16f && safety < 30) {
                hsl[2] = (hsl[2] - 0.03f).coerceAtLeast(0.16f)
                if (hsl[1] > 0.12f) {
                    hsl[1] = (hsl[1] * 1.04f).coerceAtMost(0.95f)
                }
                candidate = ColorUtils.HSLToColor(hsl)
                safety++
            }
            return Color(candidate)
        } else {
            // Чёрный/почти чёрный акцент в тёмной теме переводим в чистый светло-серебристый
            if (hsl[1] < 0.08f && hsl[2] < 0.20f) {
                return Color(0xFFE6EAF2)
            }
            val referenceBg = 0xFF141720.toInt()
            var candidate = argb
            var safety = 0
            while (ColorUtils.calculateContrast(candidate, referenceBg) < 4.5 && hsl[2] < 0.80f && safety < 30) {
                hsl[2] = (hsl[2] + 0.03f).coerceAtMost(0.80f)
                candidate = ColorUtils.HSLToColor(hsl)
                safety++
            }
            return Color(candidate)
        }
    }

    /**
     * Вычисляет гарантированно читаемый цвет контента (чёрный или белый) поверх фона по WCAG.
     */
    fun getContrastingColor(backgroundColor: Color): Color {
        val bgArgb = backgroundColor.toArgb()
        val whiteContrast = ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), bgArgb)
        val blackContrast = ColorUtils.calculateContrast(0xFF000000.toInt(), bgArgb)
        return if (whiteContrast >= blackContrast) Color.White else Color.Black
    }

    fun isSystemSelected(currentAccentHex: String, context: Context): Boolean {
        if (currentAccentHex.equals(SYSTEM_MONET_KEY, ignoreCase = true)) return true
        val darkHex = getSystemAccentHex(context, isDark = true)
        val lightHex = getSystemAccentHex(context, isDark = false)
        return currentAccentHex.equals(darkHex, ignoreCase = true) ||
                currentAccentHex.equals(lightHex, ignoreCase = true)
    }
}