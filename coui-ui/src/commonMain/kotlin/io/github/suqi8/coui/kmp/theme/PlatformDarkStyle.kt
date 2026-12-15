// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The ColorOS dark mode styles: how far the dark page background is lifted from black. Cards,
 * labels and dividers are translucent white over the page, so they follow it.
 *
 * @property backgroundLightness The CIE L* (0..100) of the dark page background.
 */
enum class DarkStyle(val backgroundLightness: Float) {
    /** 增强 (enhanced): a black page. */
    Enhanced(0f),

    /** 适中 (medium). */
    Medium(8f),

    /** 柔和 (gentle). */
    Gentle(20f),
    ;

    internal companion object {
        /** The style closest to a system background lightness. */
        fun nearest(lightness: Float): DarkStyle = entries.minBy { abs(it.backgroundLightness - lightness) }
    }
}

/**
 * The CIE L* (0..100) the system lifts the dark page background to, or `null` when the system has
 * no such setting.
 *
 * ColorOS has three dark mode styles (enhanced / medium / gentle). In dark mode the COUI page
 * backgrounds (`couiColorBackground`, `couiColorBackgroundWithCard`) resolve to white and the
 * renderer maps them to a gray of `DarkMode_BackgroundMaxL_System` (0 / 8 / 20); cards, labels and
 * dividers are translucent white over that page, so they follow. Android reads that setting and
 * follows its changes; other systems and platforms return `null`.
 */
@Composable
internal expect fun platformDarkBackgroundLightness(): Float?

/** The system dark background lightness, as read by the nearest [COUITheme]; `null` when unavailable. */
internal val LocalSystemDarkBackgroundLightness: ProvidableCompositionLocal<Float?> = staticCompositionLocalOf { null }

/** The dark background lightness the nearest [COUITheme] applied, so a nested theme keeps it. */
internal val LocalAppliedDarkBackgroundLightness: ProvidableCompositionLocal<Float?> = staticCompositionLocalOf { null }

/**
 * Resolves the dark background lightness of a [COUITheme]: the explicit [darkStyle], else what an
 * enclosing theme applied, else the system setting, else none.
 */
@Composable
internal fun resolveDarkBackgroundLightness(darkStyle: DarkStyle?, system: Float?): Float = darkStyle?.backgroundLightness
    ?: LocalAppliedDarkBackgroundLightness.current
    ?: system
    ?: 0f

/**
 * Lifts the dark page backgrounds to [lightness] like the ColorOS dark mode styles, keeping any
 * background that is already lighter.
 */
internal fun Colors.applyDarkBackgroundLightness(lightness: Float) {
    if (!isDark || lightness <= 0f) return
    background = background.liftedTo(lightness)
    backgroundWithCard = backgroundWithCard.liftedTo(lightness)
}

private fun Color.liftedTo(lightness: Float): Color {
    if (alpha < 1f || lightness() >= lightness) return this
    return grayOfLightness(lightness)
}

/** CIE L* of this color's relative luminance (sRGB, D65). */
private fun Color.lightness(): Float {
    val y = 0.2126f * red.linear() + 0.7152f * green.linear() + 0.0722f * blue.linear()
    return if (y > LAB_EPSILON) 116f * cbrt(y) - 16f else LAB_KAPPA * y
}

/** The neutral gray of CIE L* [lightness] (`ColorUtils.LABToColor(l, 0, 0)`). */
internal fun grayOfLightness(lightness: Float): Color {
    val fy = (lightness + 16f) / 116f
    val y = if (lightness > LAB_KAPPA * LAB_EPSILON) fy * fy * fy else lightness / LAB_KAPPA
    val c = if (y <= 0.0031308f) 12.92f * y else 1.055f * y.pow(1f / 2.4f) - 0.055f
    // Quantized like ColorUtils.LABToColor, which rounds each channel to 8 bits.
    val channel = (c.coerceIn(0f, 1f) * 255f).roundToInt()
    return Color(red = channel, green = channel, blue = channel)
}

private fun Float.linear(): Float = if (this <= 0.04045f) this / 12.92f else ((this + 0.055f) / 1.055f).pow(2.4f)

private const val LAB_EPSILON = 216f / 24389f
private const val LAB_KAPPA = 24389f / 27f
