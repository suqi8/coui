// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * The fade a ColorOS 17 page lays over its content under a [FloatingNavigationBar]: the page
 * background colour from transparent at the top to 80% at the bottom of the screen, so the list
 * dims out towards the bar and the gesture area.
 *
 * Mirrors the ColorOS 17 file manager's bottom navigation gradient overlay (`BtmNavGradientOverlay`):
 * a `GradientDrawable(TOP_BOTTOM)` of `couiColorBackground` with alphas 0 and `0xCC`, shown only
 * while the system navigation leaves a bottom inset, `88dp + max(0, inset - ((88dp - 56dp) / 2 -
 * 8dp)) - 10dp` tall (`nav_bar_content_height`, the 56dp bar, its 8dp distance to the navigation
 * bar, `dimen_10dp`).
 *
 * Place it at the bottom of the page, above the content and below the bar; it takes no input.
 *
 * @param modifier The modifier for the scrim, aligned to the bottom edge by the caller.
 * @param color The page background colour the content fades into.
 */
@Composable
fun FloatingNavigationBarScrim(
    modifier: Modifier = Modifier,
    color: Color = COUITheme.colorScheme.background,
) {
    val density = LocalDensity.current
    val inset = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    if (inset <= 0.dp) return
    val height = FloatingNavigationBarScrimDefaults.height(inset)
    val brush = remember(color) {
        Brush.verticalGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = FloatingNavigationBarScrimDefaults.BottomAlpha)))
    }
    Box(modifier.fillMaxWidth().height(height).background(brush))
}

/** Defaults for [FloatingNavigationBarScrim]. */
object FloatingNavigationBarScrimDefaults {
    /** The scrim alpha at the bottom edge (`0xCC`). */
    const val BottomAlpha = 0.8f

    /** `nav_bar_content_height` (coui_bottom_floating_navigation_bar_min_height_without_padding_vertical). */
    private val ContentHeight = 88.dp

    /** The floating bar height (coui_bottom_floating_navigation_bar_height). */
    private val BarHeight = 56.dp

    /** coui_bottom_floating_navigation_bar_menu_to_screen_navi_distance. */
    private val BarToNavigationDistance = 8.dp

    /** The file manager's `dimen_10dp` trim. */
    private val Trim = 10.dp

    /** The scrim height over a bottom navigation inset of [inset]. */
    fun height(inset: Dp): Dp {
        val gap = (ContentHeight - BarHeight) / 2 - BarToNavigationDistance
        return (ContentHeight + (inset - gap).coerceAtLeast(0.dp) - Trim).coerceAtLeast(0.dp)
    }
}
