// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TopAppBarSearchActionsTest {

    private fun PixelMap.red(xDp: Float, yDp: Float, d: Float): Int {
        val c = this[(xDp * d).toInt().coerceIn(0, width - 1), (yDp * d).toInt().coerceIn(0, height - 1)]
        return (c.red * 255f).toInt()
    }

    private data class ButtonSample(
        val bg: Int,
        val interior: Int,
        val rim: Int,
        val below: Int,
        val glyph: Int,
    )

    @Test
    fun lightModeNavigationAndActionsKeepGlassShadowAndFadeDuringSearch() = runComposeUiTest {
        var searching by mutableStateOf(false)
        lateinit var state: TopAppBarSearchState
        setContent {
            COUITheme(colors = lightColorScheme()) {
                state = rememberTopAppBarSearchState(active = searching)
                Box(Modifier.width(360.dp).background(COUITheme.colorScheme.backgroundWithCard)) {
                    TopAppBar(
                        title = "Modules",
                        defaultWindowInsetsPadding = false,
                        expandedHeight = 116.dp,
                        largeTitleFontSize = 40.sp,
                        titlePadding = 24.dp,
                        largeTitleBottomMargin = 18.dp,
                        fadeLargeTitleOnCollapse = true,
                        searchState = state,
                        navigationIcon = {
                            IconButton(onClick = {}, modifier = Modifier.testTag("nav")) {
                                Box(Modifier.size(6.dp).background(Color.Black))
                            }
                        },
                        actions = {
                            IconButton(onClick = {}, modifier = Modifier.testTag("action1")) {
                                Box(Modifier.size(6.dp).background(Color.Black))
                            }
                            IconButton(onClick = {}, modifier = Modifier.testTag("action2")) {
                                Box(Modifier.size(6.dp).background(Color.Black))
                            }
                        },
                        bottomContent = {
                            TopAppBarSearchBar(
                                query = "",
                                onQueryChange = {},
                                expanded = searching,
                                onExpandedChange = { searching = it },
                                cancelText = "Cancel",
                                label = "Search",
                            )
                        },
                    )
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val d = density.density

        fun sample(tag: String): ButtonSample {
            val b = onNodeWithTag(tag).getBoundsInRoot()
            val cx = (b.left.value + b.right.value) / 2f
            // Top edge may be clipped by the bar while sliding down, so derive the 40dp circle center from bottom.
            val cy = b.bottom.value - 20f
            val map = onRoot().captureToImage().toPixelMap()
            return ButtonSample(
                bg = map.red(160f, cy.coerceAtLeast(10f), d),
                interior = map.red(b.left.value + 10f, cy, d),
                rim = map.red(b.left.value + 1.5f, cy, d),
                below = map.red(cx, b.bottom.value + 3f, d),
                glyph = map.red(cx, cy, d),
            )
        }

        val restAction = sample("action1")
        val restNav = sample("nav")

        onNodeWithText("Search").performClick()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(1000)
        assertTrue(state.progress > 0.99f, "search must become active: progress=${state.progress}")

        onNodeWithText("Cancel").performClick()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(180)
        val midAction = sample("action1")

        mainClock.advanceTimeBy(80)
        val tailAction = sample("action1")
        val tailNav = sample("nav")

        mainClock.advanceTimeBy(120)
        val lateAction = sample("action1")

        mainClock.advanceTimeBy(2000)
        val afterAction = sample("action1")

        assertTrue(restAction.interior > 242 && restAction.rim > 240, "rest glass: $restAction")
        assertTrue(afterAction.interior > 242 && afterAction.rim > 240, "after-exit glass: $afterAction")
        assertTrue(restAction.below < restAction.bg - 5, "rest shadow below bounds: $restAction")
        assertTrue(afterAction.below < afterAction.bg - 5, "after-exit shadow below bounds: $afterAction")

        assertTrue(midAction.glyph in 20..80, "mid-exit glyph must fade smoothly: $midAction")
        assertTrue(midAction.interior >= midAction.bg + 2, "mid-exit glass must not turn dark grey: $midAction")
        assertTrue(midAction.rim >= midAction.bg + 2, "mid-exit rim must not turn dark: $midAction")
        assertTrue(midAction.below < midAction.bg - 3, "mid-exit shadow must not be clipped: $midAction")

        for ((name, s) in listOf("tailAction" to tailAction, "tailNav" to tailNav, "lateAction" to lateAction)) {
            assertTrue(s.interior > 242, "$name interior must stay bright glass: $s (restNav=$restNav)")
            assertTrue(s.rim > 240, "$name rim must not turn dark grey: $s")
            assertTrue(s.below < s.bg - 5, "$name shadow outside slot bounds must not be clipped: $s")
        }
        assertTrue(tailAction.glyph in 5..30, "tail-exit glyph must reflect ~0.94 alpha: $tailAction")
    }

    @Test
    fun darkModeActionsKeepGlassAndShadowDuringSearchExit() = runComposeUiTest {
        var searching by mutableStateOf(false)
        lateinit var state: TopAppBarSearchState
        setContent {
            COUITheme(colors = darkColorScheme()) {
                state = rememberTopAppBarSearchState(active = searching)
                Box(Modifier.width(360.dp).background(COUITheme.colorScheme.backgroundWithCard)) {
                    TopAppBar(
                        title = "Modules",
                        defaultWindowInsetsPadding = false,
                        expandedHeight = 116.dp,
                        largeTitleFontSize = 40.sp,
                        titlePadding = 24.dp,
                        largeTitleBottomMargin = 18.dp,
                        fadeLargeTitleOnCollapse = true,
                        searchState = state,
                        actions = {
                            IconButton(onClick = {}, modifier = Modifier.testTag("action1")) {
                                Box(Modifier.size(6.dp).background(Color.White))
                            }
                            IconButton(onClick = {}, modifier = Modifier.testTag("action2")) {
                                Box(Modifier.size(6.dp).background(Color.White))
                            }
                        },
                        bottomContent = {
                            TopAppBarSearchBar(
                                query = "",
                                onQueryChange = {},
                                expanded = searching,
                                onExpandedChange = { searching = it },
                                cancelText = "Cancel",
                                label = "Search",
                            )
                        },
                    )
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val d = density.density

        fun sample(): ButtonSample {
            val b = onNodeWithTag("action1").getBoundsInRoot()
            val cx = (b.left.value + b.right.value) / 2f
            val cy = b.bottom.value - 20f
            val map = onRoot().captureToImage().toPixelMap()
            return ButtonSample(
                bg = map.red(160f, cy.coerceAtLeast(10f), d),
                interior = map.red(b.left.value + 10f, cy, d),
                rim = map.red(b.left.value + 1.5f, cy, d),
                below = map.red(cx, b.bottom.value + 3f, d),
                glyph = map.red(cx, cy, d),
            )
        }

        val rest = sample()

        searching = true
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(1000)

        searching = false
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(260)
        val tail = sample()

        mainClock.advanceTimeBy(2000)
        val after = sample()

        assertTrue(abs(tail.interior - rest.interior) <= 5, "dark glass must match rest during exit: rest=$rest tail=$tail")
        assertTrue(abs(tail.rim - rest.rim) <= 10, "dark rim must match rest during exit: rest=$rest tail=$tail")
        assertTrue(tail.glyph in 225..248, "dark glyph must fade smoothly at ~0.94 alpha: rest=$rest tail=$tail")
        assertTrue(after == rest, "dark button after exit must match rest: rest=$rest after=$after")
    }

    @Test
    fun overflowExpandedSlotsKeepExactLayoutBoundsInLtrAndRtl() = runComposeUiTest {
        var rtl by mutableStateOf(false)
        setContent {
            COUITheme {
                val state = rememberTopAppBarSearchState(active = false)
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Box(Modifier.width(360.dp)) {
                        TopAppBar(
                            title = "Title",
                            defaultWindowInsetsPadding = false,
                            searchState = state,
                            navigationIcon = {
                                IconButton(onClick = {}, modifier = Modifier.testTag("nav")) {
                                    Box(Modifier.size(8.dp))
                                }
                            },
                            actions = {
                                IconButton(onClick = {}, modifier = Modifier.testTag("action1")) {
                                    Box(Modifier.size(8.dp))
                                }
                                IconButton(onClick = {}, modifier = Modifier.testTag("action2")) {
                                    Box(Modifier.size(8.dp))
                                }
                            },
                        )
                    }
                }
            }
        }
        waitForIdle()
        val navLtr = onNodeWithTag("nav").getBoundsInRoot()
        val a1Ltr = onNodeWithTag("action1").getBoundsInRoot()
        val a2Ltr = onNodeWithTag("action2").getBoundsInRoot()
        assertTrue(abs(navLtr.left.value - 16f) < 0.5f && abs(navLtr.top.value - 6f) < 0.5f, "LTR nav: $navLtr")
        assertTrue(abs(a2Ltr.right.value - (360f - 16f)) < 0.5f && abs(a2Ltr.top.value - 6f) < 0.5f, "LTR action2: $a2Ltr")
        assertTrue(abs(a1Ltr.right.value - (a2Ltr.left.value - 10f)) < 0.5f, "LTR spacing: $a1Ltr $a2Ltr")

        rtl = true
        waitForIdle()
        val navRtl = onNodeWithTag("nav").getBoundsInRoot()
        val a2Rtl = onNodeWithTag("action2").getBoundsInRoot()
        assertTrue(abs(navRtl.right.value - (360f - 16f)) < 0.5f && abs(navRtl.top.value - 6f) < 0.5f, "RTL nav: $navRtl")
        assertTrue(abs(a2Rtl.left.value - 16f) < 0.5f && abs(a2Rtl.top.value - 6f) < 0.5f, "RTL action2: $a2Rtl")
    }
}
