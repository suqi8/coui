// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import io.github.suqi8.coui.kmp.utils.COUIIndication
import io.github.suqi8.coui.kmp.utils.COUIOverscrollFactory

/**
 * The COUI theme that provides color and text styles for the COUI components.
 * This theme supports dynamic color schemes through the [ThemeController].
 *
 * @param controller The [ThemeController] that controls the current color scheme and the dark
 *   style ([ThemeController.darkStyle]).
 * @param textStyles The text styles for the COUI components.
 * @param content The content of the COUI theme.
 */
@Composable
fun COUITheme(
    controller: ThemeController,
    textStyles: TextStyles = COUITheme.textStyles,
    content: @Composable () -> Unit,
) {
    val rawColors = controller.currentColors()
    val systemDarkBackgroundLightness = platformDarkBackgroundLightness()
    val darkBackgroundLightness = resolveDarkBackgroundLightness(controller.darkStyle, systemDarkBackgroundLightness)
    val couiColors = remember { rawColors.copy() }.apply {
        updateColorsFrom(rawColors)
        applyDarkBackgroundLightness(darkBackgroundLightness)
    }
    val couiTextStyles = remember { textStyles.copy() }.apply { updateTextStylesFrom(textStyles) }
    val couiIndication = remember(couiColors.labelPrimary, couiColors.press, couiColors.hover, couiColors.focus) {
        COUIIndication(
            color = couiColors.labelPrimary,
            pressColor = couiColors.press,
            hoverColor = couiColors.hover,
            focusColor = couiColors.focus,
        )
    }
    CompositionLocalProvider(
        LocalColors provides couiColors,
        LocalTextStyles provides couiTextStyles,
        LocalIndication provides couiIndication,
        LocalContentColor provides couiColors.labelPrimary,
        LocalColorSchemeMode provides controller.colorSchemeMode,
        LocalSystemDarkBackgroundLightness provides systemDarkBackgroundLightness,
        LocalAppliedDarkBackgroundLightness provides darkBackgroundLightness,
        LocalOverscrollFactory provides COUIOverscrollFactory,
        LocalTextSelectionColors provides rememberCOUITextSelectionColors(couiColors),
    ) {
        PlatformBackProgressSource()
        content()
    }
}

/**
 * The COUI theme that provides color and text styles for the COUI components.
 * This theme uses the provided [colors] and [textStyles].
 *
 * @param colors The color scheme for the COUI components.
 * @param textStyles The text styles for the COUI components.
 * @param darkStyle How far the dark page background is lifted (the ColorOS dark mode styles).
 *   `null` keeps what an enclosing [COUITheme] applied, else follows the system setting where one
 *   exists ([COUITheme.systemDarkStyle]), else [DarkStyle.Enhanced].
 * @param content The content of the COUI theme.
 */
@Composable
fun COUITheme(
    colors: Colors = COUITheme.colorScheme,
    textStyles: TextStyles = COUITheme.textStyles,
    darkStyle: DarkStyle? = null,
    content: @Composable () -> Unit,
) {
    val systemDarkBackgroundLightness = platformDarkBackgroundLightness()
    val darkBackgroundLightness = resolveDarkBackgroundLightness(darkStyle, systemDarkBackgroundLightness)
    val couiColors = remember { colors.copy() }.apply {
        updateColorsFrom(colors)
        applyDarkBackgroundLightness(darkBackgroundLightness)
    }
    val couiTextStyles = remember { textStyles.copy() }.apply { updateTextStylesFrom(textStyles) }
    val couiIndication = remember(couiColors.labelPrimary, couiColors.press, couiColors.hover, couiColors.focus) {
        COUIIndication(
            color = couiColors.labelPrimary,
            pressColor = couiColors.press,
            hoverColor = couiColors.hover,
            focusColor = couiColors.focus,
        )
    }
    CompositionLocalProvider(
        LocalColors provides couiColors,
        LocalTextStyles provides couiTextStyles,
        LocalIndication provides couiIndication,
        LocalSystemDarkBackgroundLightness provides systemDarkBackgroundLightness,
        LocalAppliedDarkBackgroundLightness provides darkBackgroundLightness,
        LocalOverscrollFactory provides COUIOverscrollFactory,
        LocalTextSelectionColors provides rememberCOUITextSelectionColors(couiColors),
    ) {
        PlatformBackProgressSource()
        content()
    }
}

/**
 * The COUI text selection colors: the handles are tinted with couiColorPrimary
 * (`coui_text_select_*_tint`) and the highlight is `android:textColorHighlight` (`?couiColorSecondary`,
 * the theme color at 15% / 25%), [Colors.textColorHighlight].
 */
@Composable
private fun rememberCOUITextSelectionColors(colors: Colors): TextSelectionColors {
    val handle = colors.primary
    val highlight = colors.textColorHighlight
    return remember(handle, highlight) { TextSelectionColors(handleColor = handle, backgroundColor = highlight) }
}

object COUITheme {
    val colorScheme: Colors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current

    val textStyles: TextStyles
        @Composable @ReadOnlyComposable
        get() = LocalTextStyles.current

    val colorSchemeMode: ColorSchemeMode?
        @Composable @ReadOnlyComposable
        get() = LocalColorSchemeMode.current

    /** Whether the current color scheme is dark (COUI isCOUIDarkTheme), [Colors.isDark]. */
    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalColors.current.isDark

    val isDynamicColor: Boolean
        @Composable @ReadOnlyComposable
        get() = when (colorSchemeMode) {
            ColorSchemeMode.MonetSystem,
            ColorSchemeMode.MonetLight,
            ColorSchemeMode.MonetDark,
            -> true

            else -> false
        }

    /**
     * The font family the COUI text styles and components draw with: the system UI variable font
     * on ColorOS (so Compose text matches the system views weight for weight), the platform
     * default everywhere else. Use it for text you style yourself instead of a COUI text style.
     */
    val fontFamily: FontFamily
        get() = PlatformDefaultFontFamily ?: FontFamily.Default

    /**
     * The dark style the system is set to (ColorOS 增强 / 适中 / 柔和), or `null` where the system has
     * no such setting. Use it to offer a "follow system" option only where there is one to follow.
     */
    val systemDarkStyle: DarkStyle?
        @Composable @ReadOnlyComposable
        get() = LocalSystemDarkBackgroundLightness.current?.let(DarkStyle::nearest)

    /** The dark style the current theme applies. */
    val darkStyle: DarkStyle
        @Composable @ReadOnlyComposable
        get() = DarkStyle.nearest(LocalAppliedDarkBackgroundLightness.current ?: 0f)
}
