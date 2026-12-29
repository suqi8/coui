// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ToolbarSearchTest {

    private fun PixelMap.red(xDp: Float, yDp: Float, d: Float): Int {
        val c = this[(xDp * d).toInt().coerceIn(0, width - 1), (yDp * d).toInt().coerceIn(0, height - 1)]
        return (c.red * 255f).toInt()
    }

    private data class ItemSample(
        val bg: Int,
        val interior: Int,
        val rim: Int,
        val below: Int,
        val glyph: Int,
    )

    @Test
    fun lightModeToolbarSearchItemsFadeAndHideWithoutGreyGlassOrClippedShadow() = runComposeUiTest {
        lateinit var state: ToolbarSearchState
        setContent {
            COUITheme(colors = lightColorScheme()) {
                state = rememberToolbarSearchState()
                Box(Modifier.width(360.dp).background(COUITheme.colorScheme.backgroundWithCard)) {
                    ToolbarSearchAnchor(state = state) {
                        SmallTopAppBar(
                            title = "Search",
                            defaultWindowInsetsPadding = false,
                            navigationIcon = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .testTag("nav")
                                        .toolbarSearchItem(state),
                                ) {
                                    Box(Modifier.size(6.dp).background(Color.Black))
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { state.expand() },
                                    modifier = Modifier
                                        .testTag("entry")
                                        .toolbarSearchEntry(state),
                                ) {
                                    Box(Modifier.size(6.dp).background(Color.Black))
                                }
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .testTag("more")
                                        .toolbarSearchItem(state),
                                ) {
                                    Box(Modifier.size(6.dp).background(Color.Black))
                                }
                            },
                        )
                    }
                    ToolbarFloatingSearchBar(state = state) {
                        Box(Modifier.size(1.dp))
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val d = density.density
        val navRest = onNodeWithTag("nav").getBoundsInRoot()
        val entryRest = onNodeWithTag("entry").getBoundsInRoot()
        val navCx = (navRest.left.value + navRest.right.value) / 2f
        val navCy = (navRest.top.value + navRest.bottom.value) / 2f
        val entryCx = (entryRest.left.value + entryRest.right.value) / 2f
        val entryCy = (entryRest.top.value + entryRest.bottom.value) / 2f

        fun sampleNav(): ItemSample {
            val scale = state.toolbarScale()
            val map = onRoot().captureToImage().toPixelMap()
            return ItemSample(
                bg = map.red(160f, navCy, d),
                interior = map.red(navCx - 10f * scale, navCy, d),
                rim = map.red(navCx - 18.5f * scale, navCy, d),
                below = map.red(navCx, navCy + 20f * scale + 3f, d),
                glyph = map.red(navCx, navCy, d),
            )
        }

        val rest = sampleNav()

        runOnUiThread { state.expand() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(64)
        val midExpand = sampleNav()

        mainClock.advanceTimeBy(1000)
        val expanded = sampleNav()
        val expandedEntryGlyph = onRoot().captureToImage().toPixelMap().red(entryCx, entryCy, d)

        runOnUiThread { state.collapse() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(120)
        val midCollapse = sampleNav()

        mainClock.advanceTimeBy(1000)
        val after = sampleNav()

        assertTrue(rest.interior > 242 && rest.rim > 240 && rest.below < rest.bg - 5, "rest: $rest")
        assertTrue(after == rest, "after must match rest: rest=$rest after=$after")

        assertTrue(midExpand.glyph in 25..200, "mid-expand glyph must fade smoothly: $midExpand")
        assertTrue(midExpand.interior >= midExpand.bg + 2, "mid-expand glass must not turn grey: $midExpand")
        assertTrue(midExpand.rim >= midExpand.bg + 2, "mid-expand rim must not turn dark: $midExpand")
        assertTrue(midExpand.below < midExpand.bg - 3, "mid-expand shadow must not be clipped: $midExpand")

        assertTrue(expanded.glyph >= expanded.bg - 2, "expanded nav must be invisible: $expanded")
        assertTrue(expandedEntryGlyph >= expanded.bg - 2, "expanded entry must be invisible: $expandedEntryGlyph")

        assertTrue(midCollapse.glyph in 40..210, "mid-collapse glyph must fade smoothly: $midCollapse")
        assertTrue(midCollapse.interior >= midCollapse.bg + 1, "mid-collapse glass must not turn grey: $midCollapse")
        assertTrue(midCollapse.rim >= midCollapse.bg + 1, "mid-collapse rim must not turn dark: $midCollapse")
        assertTrue(midCollapse.below < midCollapse.bg - 2, "mid-collapse shadow must not be clipped: $midCollapse")
    }

    @Test
    fun darkModeToolbarSearchItemsFadeCleanly() = runComposeUiTest {
        lateinit var state: ToolbarSearchState
        setContent {
            COUITheme(colors = darkColorScheme()) {
                state = rememberToolbarSearchState()
                Box(Modifier.width(360.dp).background(COUITheme.colorScheme.backgroundWithCard)) {
                    ToolbarSearchAnchor(state = state) {
                        SmallTopAppBar(
                            title = "Search",
                            defaultWindowInsetsPadding = false,
                            navigationIcon = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .testTag("nav")
                                        .toolbarSearchItem(state),
                                ) {
                                    Box(Modifier.size(6.dp).background(Color.White))
                                }
                            },
                        )
                    }
                    ToolbarFloatingSearchBar(state = state) {
                        Box(Modifier.size(1.dp))
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val d = density.density
        val navRest = onNodeWithTag("nav").getBoundsInRoot()
        val navCx = (navRest.left.value + navRest.right.value) / 2f
        val navCy = (navRest.top.value + navRest.bottom.value) / 2f

        fun sampleNav(): ItemSample {
            val scale = state.toolbarScale()
            val map = onRoot().captureToImage().toPixelMap()
            return ItemSample(
                bg = map.red(160f, navCy, d),
                interior = map.red(navCx - 10f * scale, navCy, d),
                rim = map.red(navCx - 18.5f * scale, navCy, d),
                below = map.red(navCx, navCy + 20f * scale + 3f, d),
                glyph = map.red(navCx, navCy, d),
            )
        }

        val rest = sampleNav()

        runOnUiThread { state.expand() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(1000)
        val expanded = sampleNav()

        runOnUiThread { state.collapse() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(120)
        val midCollapse = sampleNav()

        mainClock.advanceTimeBy(1000)
        val after = sampleNav()

        assertTrue(expanded.glyph <= expanded.bg + 2, "expanded dark nav must be invisible: $expanded")
        assertTrue(midCollapse.glyph in 30..220, "mid-collapse dark glyph must fade smoothly: $midCollapse")
        assertTrue(abs(after.interior - rest.interior) <= 1 && after == rest, "after dark must match rest: rest=$rest after=$after")
    }
}
