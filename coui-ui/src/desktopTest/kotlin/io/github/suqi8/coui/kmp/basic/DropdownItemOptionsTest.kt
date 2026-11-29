// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.overlay.OverlayCascadingListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** [DropdownItem.dismissOnClick] and the [DropdownItem.leadingContent] / [DropdownItem.trailingContent] slots. */
@OptIn(ExperimentalTestApi::class)
class DropdownItemOptionsTest {

    private var show by mutableStateOf(false)

    private fun ComposeUiTest.openMenu(entries: List<DropdownEntry>, collapseOnSelection: Boolean = true) {
        setContent {
            COUITheme {
                Scaffold {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                        Box(Modifier.padding(start = 100.dp, top = 16.dp)) {
                            TextButton(text = "Anchor", onClick = { show = true }, modifier = Modifier.testTag("anchor"))
                            OverlayCascadingListPopup(
                                show = show,
                                entries = entries,
                                onDismissRequest = { show = false },
                                collapseOnSelection = collapseOnSelection,
                                materialEffect = false,
                            )
                        }
                    }
                }
            }
        }
        onNodeWithTag("anchor").performClick()
        mainClock.advanceTimeBy(1500)
        waitForIdle()
    }

    private fun ComposeUiTest.click(text: String) {
        onNodeWithText(text, useUnmergedTree = true).performClick()
        mainClock.advanceTimeBy(100)
        waitForIdle()
    }

    @Test
    fun itemCanKeepADismissingMenuOpen() = runComposeUiTest {
        var toggles by mutableIntStateOf(0)
        openMenu(
            listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(text = "Toggle", dismissOnClick = false, onClick = { toggles++ }),
                        DropdownItem(text = "Open"),
                    ),
                ),
            ),
        )
        click("Toggle")
        assertEquals(1, toggles, "the item's onClick runs")
        assertTrue(show, "a dismissOnClick = false item keeps the menu open")
        click("Open")
        assertFalse(show, "an item without its own value follows collapseOnSelection")
    }

    @Test
    fun itemCanDismissAMenuThatStaysOpen() = runComposeUiTest {
        openMenu(
            listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(text = "Toggle"),
                        DropdownItem(text = "Open", dismissOnClick = true),
                    ),
                ),
            ),
            collapseOnSelection = false,
        )
        click("Toggle")
        assertTrue(show, "the menu stays open with collapseOnSelection = false")
        click("Open")
        assertFalse(show, "a dismissOnClick = true item closes it")
    }

    @Test
    fun subMenuLeafHonoursItsOwnValue() = runComposeUiTest {
        var toggles by mutableIntStateOf(0)
        openMenu(
            listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = "More",
                            dismissOnClick = false,
                            children = listOf(
                                DropdownItem(text = "Alpha", dismissOnClick = false, onClick = { toggles++ }),
                                DropdownItem(text = "Beta"),
                            ),
                        ),
                    ),
                ),
            ),
        )
        click("More")
        mainClock.advanceTimeBy(1500)
        waitForIdle()
        click("Alpha")
        assertEquals(1, toggles)
        assertTrue(show, "a sub menu leaf with dismissOnClick = false keeps the menu open")
        click("Beta")
        assertFalse(show)
    }

    @Test
    fun customContentSitsAroundTheTitleAndIsCapped() = runComposeUiTest {
        openMenu(
            listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = "Item",
                            leadingContent = { Box(Modifier.testTag("leading").size(width = 200.dp, height = 20.dp)) },
                            trailingContent = { Box(Modifier.testTag("trailing").size(width = 30.dp, height = 16.dp)) },
                        ),
                        DropdownItem(text = "Other"),
                    ),
                ),
            ),
        )
        val leading = onNodeWithTag("leading", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val trailing = onNodeWithTag("trailing", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = onNodeWithText("Item", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertClose(DropdownDefaults.CustomContentMaxWidth, leading.right - leading.left, "leading content is capped")
        assertClose(30.dp, trailing.right - trailing.left, "trailing content keeps its own width")
        assertClose(DropdownDefaults.CustomContentPadding, title.left - leading.right, "gap before the title")
        assertTrue(trailing.left >= title.right, "trailing content follows the title")
        val titleCentre = (title.top + title.bottom) / 2
        assertClose(titleCentre, (leading.top + leading.bottom) / 2, "leading content is centred")
        assertClose(titleCentre, (trailing.top + trailing.bottom) / 2, "trailing content is centred")
    }

    private fun assertClose(expected: Dp, actual: Dp, message: String) {
        assertTrue(abs((expected - actual).value) <= 1f, "$message: expected $expected, was $actual")
    }
}
