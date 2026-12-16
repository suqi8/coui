// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A mouse wheel or touchpad scroll never ends in a fling, so the [COUIScrollBehavior] bar would stay
 * between expanded and collapsed; once the wheel goes quiet the bar settles to the nearer end. A
 * finger held still mid-drag must not be settled.
 */
@OptIn(ExperimentalTestApi::class)
class TopAppBarWheelSettleTest {

    @Test
    fun aWheelScrollLeavingTheBarMidwaySettlesOnceIdle() = runComposeUiTest {
        val behavior = setScaffold()
        val limit = runOnUiThread { behavior.state.heightOffsetLimit }
        assertTrue(limit < 0f, "the bar must report its collapse range, got $limit")
        // Wheel steps until the bar is part-way collapsed.
        var offset = 0f
        repeat(20) {
            if (offset < 0f) return@repeat
            onNodeWithTag("list").performMouseInput {
                moveTo(center)
                scroll(0.25f)
            }
            mainClock.advanceTimeBy(100)
            offset = runOnUiThread { behavior.state.heightOffset }
        }
        assertTrue(offset < 0f && offset > limit, "the wheel must leave the bar midway, got $offset of $limit")
        mainClock.advanceTimeBy(1500)
        runOnUiThread {
            val settled = behavior.state.heightOffset
            assertTrue(settled == 0f || settled == limit, "the bar must settle to an end, got $settled of $limit")
            assertTrue(behavior.state.displayedHeightOffset == settled, "the drawn bar must catch up")
        }
    }

    @Test
    fun aFingerHeldMidDragIsNotSettled() = runComposeUiTest {
        val behavior = setScaffold()
        val limit = runOnUiThread { behavior.state.heightOffsetLimit }
        onNodeWithTag("list").performTouchInput {
            down(center)
            moveBy(Offset(0f, -40f))
            moveBy(Offset(0f, limit * 0.4f))
        }
        mainClock.advanceTimeBy(1500)
        runOnUiThread {
            val offset = behavior.state.heightOffset
            assertTrue(offset < 0f && offset > limit, "a held finger keeps the bar where it is, got $offset of $limit")
        }
        onNodeWithTag("list").performTouchInput { up() }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.setScaffold(): ScrollBehavior {
        lateinit var behavior: ScrollBehavior
        mainClock.autoAdvance = false
        setContent {
            COUITheme {
                behavior = COUIScrollBehavior()
                Box(Modifier.size(360.dp, 640.dp)) {
                    Scaffold(
                        topBar = {
                            TopAppBar(title = "Title", scrollBehavior = behavior, defaultWindowInsetsPadding = false)
                        },
                    ) { padding ->
                        LazyColumn(
                            modifier = Modifier
                                .testTag("list")
                                .nestedScroll(behavior.nestedScrollConnection),
                            contentPadding = padding,
                        ) {
                            items(60) { Box(Modifier.fillMaxWidth().height(56.dp)) }
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(500)
        return behavior
    }
}
