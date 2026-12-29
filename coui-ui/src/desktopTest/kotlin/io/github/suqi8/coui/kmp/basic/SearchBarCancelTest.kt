// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.Search
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Verifies the standalone [SearchBar] collapse transition against COUI 17 `COUISearchBar`:
 * - the search capsule draws in front of the receding cancel button (`bringChildToFront`),
 * - with an outer button, cancel retracts leftward behind the capsule while the outer button stays
 *   at the end edge,
 * - once progress crosses zero during undershoot, the invisible cancel button unmounts instead of
 *   intercepting touches,
 * - inline expanded content collapses vertically in step with the capsule instead of snapping.
 */
@OptIn(ExperimentalTestApi::class)
class SearchBarCancelTest {

    @Test
    fun capsuleDrawsInFrontOfRecedingCancelButtonAndCollapsesResultsSmoothly() = runComposeUiTest {
        var expanded by mutableStateOf(true)
        var query by mutableStateOf("")
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3f)) {
                COUITheme(colors = lightColorScheme()) {
                    Column(
                        Modifier
                            .width(360.dp)
                            .background(COUITheme.colorScheme.backgroundWithCard)
                            .padding(vertical = 16.dp),
                    ) {
                        SearchBar(
                            inputField = {
                                InputField(
                                    query = query,
                                    onQueryChange = { query = it },
                                    onSearch = { expanded = false },
                                    expanded = expanded,
                                    onExpandedChange = { expanded = it },
                                    label = "Search",
                                    material = false,
                                    colors = SearchBarDefaults.searchBarColors(backgroundColor = Color.White),
                                    modifier = Modifier.testTag("input"),
                                )
                            },
                            onExpandedChange = { expanded = it },
                            expanded = expanded,
                            outsideEndAction = {
                                CancelButton(
                                    onClick = {
                                        query = ""
                                        expanded = false
                                    },
                                    text = "Cancel",
                                    material = false,
                                    colors = SearchBarDefaults.searchBarColors(backgroundColor = Color(0xFF0022CC)),
                                    modifier = Modifier.testTag("cancel"),
                                )
                            },
                        ) {
                            Box(Modifier.fillMaxWidth().height(120.dp))
                        }
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val expandedHeight = onRoot().captureToImage().height
        onNodeWithTag("cancel").performClick()

        val heights = mutableListOf<Int>()
        var elapsed = 0L
        var checkedOverlap = false
        for (ms in listOf(48L, 96L, 144L, 224L, 288L, 416L)) {
            mainClock.advanceTimeBy(ms - elapsed)
            elapsed = ms
            val img = onRoot().captureToImage()
            heights += img.height
            if (ms == 224L) {
                val inputBounds = onNodeWithTag("input").getBoundsInRoot()
                val cancelBounds = onNodeWithTag("cancel").getBoundsInRoot()
                // The expanding capsule overlaps the left side of the receding cancel button.
                assertTrue(inputBounds.right > cancelBounds.left + 8.dp, "expected overlap at 224ms")
                val sampleX = ((cancelBounds.left.value + 4f) * 3f).toInt()
                val sampleY = (((inputBounds.top.value + inputBounds.bottom.value) / 2f) * 3f).toInt()
                val pixel = img.toPixelMap()[sampleX, sampleY]
                // The white capsule must cover the blue cancel button where they overlap.
                assertTrue(
                    pixel.red > 0.9f && pixel.green > 0.9f && pixel.blue > 0.9f,
                    "Expected white capsule in front of cancel button at ($sampleX, $sampleY), got $pixel",
                )
                checkedOverlap = true
            }
        }
        assertTrue(checkedOverlap)
        // Results height should shrink gradually across intermediate frames rather than snapping.
        val midHeight = heights[2]
        val finalHeight = heights.last()
        assertTrue(midHeight < expandedHeight - 20 && midHeight > finalHeight + 20, "heights=$heights expanded=$expandedHeight")
        // Invisible cancel button must already be unmounted during the undershoot tail.
        onNodeWithTag("cancel").assertDoesNotExist()
    }

    @Test
    fun outerButtonCancelRetractsLeftwardAndUnmountsBeforeUndershoot() = runComposeUiTest {
        var expanded by mutableStateOf(true)
        var query by mutableStateOf("")
        var outerClicks by mutableIntStateOf(0)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3f)) {
                COUITheme(colors = lightColorScheme()) {
                    Column(
                        Modifier
                            .width(360.dp)
                            .background(COUITheme.colorScheme.backgroundWithCard)
                            .padding(vertical = 16.dp),
                    ) {
                        SearchBar(
                            inputField = {
                                InputField(
                                    query = query,
                                    onQueryChange = { query = it },
                                    onSearch = { expanded = false },
                                    expanded = expanded,
                                    onExpandedChange = { expanded = it },
                                    label = "Search",
                                    modifier = Modifier.testTag("input"),
                                )
                            },
                            onExpandedChange = { expanded = it },
                            expanded = expanded,
                            outerPrimaryButton = {
                                IconButton(
                                    onClick = { outerClicks++ },
                                    minWidth = SearchBarDefaults.OuterButtonSize,
                                    minHeight = SearchBarDefaults.OuterButtonSize,
                                    modifier = Modifier.testTag("outer"),
                                ) {
                                    Icon(COUIIcons.Basic.Search, contentDescription = "Scan")
                                }
                            },
                            outsideEndAction = {
                                CancelButton(
                                    onClick = {
                                        query = ""
                                        expanded = false
                                    },
                                    text = "Cancel",
                                    modifier = Modifier.testTag("cancel"),
                                )
                            },
                        ) {}
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(1000)

        val expandedCancelBounds = onNodeWithTag("cancel").getBoundsInRoot()
        onNodeWithTag("cancel").performClick()

        mainClock.advanceTimeBy(144)
        val midCancelBounds = onNodeWithTag("cancel").getBoundsInRoot()
        val midOuterBounds = onNodeWithTag("outer").getBoundsInRoot()
        // Cancel must slide leftward behind the capsule, clearing the outer button's center.
        assertTrue(
            midCancelBounds.left < expandedCancelBounds.left - 8.dp,
            "Expected cancel to retract left from ${expandedCancelBounds.left}, got ${midCancelBounds.left}",
        )
        assertTrue(
            midCancelBounds.right < midOuterBounds.right - 12.dp,
            "Expected cancel (${midCancelBounds.right}) to clear outer button (${midOuterBounds.right})",
        )

        // Advance into the spring's undershoot window (progress < 0, still running): cancel must be
        // unmounted so tapping the outer button succeeds immediately.
        mainClock.advanceTimeBy(272)
        onNodeWithTag("cancel").assertDoesNotExist()
        onNodeWithTag("outer").performClick()
        assertEquals(1, outerClicks)
    }
}
