// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.Search
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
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

    @Test
    fun searchBarIconExpandPreservesGlyphContrastAndCleanButtonEdges() = runComposeUiTest {
        lateinit var state: ToolbarSearchState
        var query by mutableStateOf("")
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3f)) {
                COUITheme(colors = lightColorScheme()) {
                    state = rememberToolbarSearchState()
                    val onExpandedChange: (Boolean) -> Unit = { if (it) state.expand() else state.collapse() }
                    Box(Modifier.width(320.dp).background(COUITheme.colorScheme.backgroundWithCard)) {
                        ToolbarSearchAnchor(state = state) {
                            val titleColor = COUITheme.colorScheme.labelPrimary
                            SmallTopAppBar(
                                title = "Search",
                                titleColor = titleColor.copy(alpha = titleColor.alpha * state.toolbarTitleAlpha),
                                defaultWindowInsetsPadding = false,
                                actions = {
                                    IconButton(
                                        onClick = { state.expand() },
                                        modifier = Modifier.testTag("entry").toolbarSearchEntry(state),
                                    ) {
                                        Icon(COUIIcons.Basic.Search, contentDescription = "Search")
                                    }
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier.testTag("more").toolbarSearchItem(state),
                                    ) {
                                        Icon(COUIIcons.Basic.Search, contentDescription = "More")
                                    }
                                },
                            )
                        }
                        ToolbarFloatingSearchBar(state = state) {
                            SearchBar(
                                inputField = {
                                    InputField(
                                        query = query,
                                        onQueryChange = { query = it },
                                        onSearch = {},
                                        expanded = state.expanded,
                                        onExpandedChange = onExpandedChange,
                                        label = "Search",
                                    )
                                },
                                onExpandedChange = onExpandedChange,
                                modifier = Modifier.fillMaxWidth(),
                                expanded = state.expanded,
                                outsideEndAction = {
                                    CancelButton(
                                        onClick = {
                                            query = ""
                                            state.collapse()
                                        },
                                        text = "Cancel",
                                    )
                                },
                            ) {}
                        }
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val d = 3f
        val entryBounds = onNodeWithTag("entry").fetchSemanticsNode().boundsInRoot
        val moreBounds = onNodeWithTag("more").fetchSemanticsNode().boundsInRoot
        val entryCx = entryBounds.center.x / d
        val entryCy = entryBounds.center.y / d
        val moreCx = moreBounds.center.x / d
        val moreCy = moreBounds.center.y / d

        fun darkestInBox(map: PixelMap, cxDp: Float, cyDp: Float, halfDp: Float): Int {
            val x0 = ((cxDp - halfDp) * d).toInt().coerceIn(0, map.width - 1)
            val x1 = ((cxDp + halfDp) * d).toInt().coerceIn(0, map.width - 1)
            val y0 = ((cyDp - halfDp) * d).toInt().coerceIn(0, map.height - 1)
            val y1 = ((cyDp + halfDp) * d).toInt().coerceIn(0, map.height - 1)
            var minR = 255
            for (y in y0..y1) {
                for (x in x0..x1) {
                    val r = (map[x, y].red * 255f).toInt()
                    if (r < minR) minR = r
                }
            }
            return minR
        }

        fun darkestUpperRim(map: PixelMap, cxDp: Float, cyDp: Float, scale: Float): Int {
            var minR = 255
            // Sample the top and side perimeter where no downward caustic shadow sits.
            for (deg in listOf(180, 210, 240, 270, 300, 330, 0)) {
                val rad = deg * kotlin.math.PI / 180.0
                val dx = cos(rad).toFloat()
                val dy = sin(rad).toFloat()
                var rDp = 18.5f
                while (rDp <= 21.0f) {
                    val r = map.red(cxDp + dx * rDp * scale, cyDp + dy * rDp * scale, d)
                    if (r < minR) minR = r
                    rDp += 0.25f
                }
            }
            return minR
        }

        val restMap = onRoot().captureToImage().toPixelMap()
        val bg = restMap.red(160f, entryCy, d)
        val restGlyph = darkestInBox(restMap, entryCx, entryCy, 10f)
        val restRim = darkestUpperRim(restMap, moreCx, moreCy, 1f)
        assertTrue(restGlyph < 60, "resting search glyph should be dark labelPrimary: restGlyph=$restGlyph bg=$bg")
        assertTrue(restRim >= bg - 20, "resting upper/side rim sanity check: restRim=$restRim bg=$bg")

        runOnUiThread { state.expand() }
        mainClock.advanceTimeBy(16)
        val exp16Glyph = darkestInBox(onRoot().captureToImage().toPixelMap(), entryCx, entryCy, 10f)
        assertTrue(exp16Glyph <= restGlyph + 25, "expand frame 1 must not blank out the search glyph: exp16=$exp16Glyph rest=$restGlyph")

        mainClock.advanceTimeBy(16)
        val exp32Glyph = darkestInBox(onRoot().captureToImage().toPixelMap(), entryCx, entryCy, 10f)
        assertTrue(exp32Glyph <= restGlyph + 35, "expand start must not snap the search glyph grey: exp32=$exp32Glyph rest=$restGlyph")

        mainClock.advanceTimeBy(32)
        val exp64Map = onRoot().captureToImage().toPixelMap()
        val exp64Rim = darkestUpperRim(exp64Map, moreCx, moreCy, state.toolbarScale())
        assertTrue(exp64Rim >= restRim - 6, "fading toolbar button must not draw a dark 1px perimeter ring on expand: rim=$exp64Rim restRim=$restRim bg=$bg")

        mainClock.advanceTimeBy(1000)

        runOnUiThread { state.collapse() }
        mainClock.advanceTimeBy(192)
        val col192Map = onRoot().captureToImage().toPixelMap()
        val col192Rim = darkestUpperRim(col192Map, moreCx, moreCy, state.toolbarScale())
        assertTrue(col192Rim >= restRim - 6, "fading toolbar button must not draw a dark 1px perimeter ring on collapse: rim=$col192Rim restRim=$restRim bg=$bg")

        mainClock.advanceTimeBy(208)
        val col400Glyph = darkestInBox(onRoot().captureToImage().toPixelMap(), entryCx, entryCy, 10f)
        assertTrue(col400Glyph <= restGlyph + 25, "collapse tail must return the search glyph to labelPrimary without staying grey: col400=$col400Glyph rest=$restGlyph")
    }
}
