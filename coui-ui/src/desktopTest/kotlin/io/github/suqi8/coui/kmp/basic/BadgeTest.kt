// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.test.Test

/**
 * A [Badge] animates its label, width and visibility only when they change; these check where each
 * animation ends.
 */
@OptIn(ExperimentalTestApi::class)
class BadgeTest {

    @Test
    fun aNewCountReplacesTheOldOneAndResizesTheCapsule() = runComposeUiTest {
        val count = mutableIntStateOf(5)
        setContent {
            COUITheme { Badge(modifier = Modifier.testTag("badge"), count = count.intValue) }
        }
        onNodeWithText("5").assertExists()
        onNodeWithTag("badge").assertWidthIsEqualTo(BadgeDefaults.SmallWidth)

        runOnIdle { count.intValue = 120 }
        waitForIdle()
        onNodeWithText("120").assertExists()
        onNodeWithText("5").assertDoesNotExist()
        onNodeWithTag("badge")
            .assertWidthIsEqualTo(BadgeDefaults.LargeWidth)
            .assertHeightIsEqualTo(BadgeDefaults.Height)
    }

    @Test
    fun aHiddenBadgeLeavesTheLayoutAndComesBack() = runComposeUiTest {
        val visible = mutableStateOf(true)
        setContent {
            COUITheme { Badge(modifier = Modifier.testTag("badge"), count = 3, visible = visible.value) }
        }
        onNodeWithTag("badge").assertExists()

        runOnIdle { visible.value = false }
        waitForIdle()
        onNodeWithTag("badge").assertDoesNotExist()

        runOnIdle { visible.value = true }
        waitForIdle()
        onNodeWithText("3").assertExists()
    }
}
