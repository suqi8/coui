// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.preference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A preference row composes nothing for end actions it was not given; it must lay out exactly like
 * a row given an empty slot. The titles wrap, so their width is the width the row leaves them.
 */
@OptIn(ExperimentalTestApi::class)
class PreferenceEndActionsTest {

    @Test
    fun anArrowRowWithoutEndActionsKeepsItsLayout() = runComposeUiTest {
        setContent {
            COUITheme {
                Column(Modifier.width(360.dp)) {
                    ArrowPreference(title = LONG_TITLE, summary = "Summary", onClick = {})
                    ArrowPreference(title = LONG_TITLE, summary = "Summary", onClick = {}, endActions = {})
                }
            }
        }
        assertSameRows(LONG_TITLE)
        assertSameRows("Summary")
    }

    @Test
    fun aSwitchRowWithoutEndActionsKeepsItsLayout() = runComposeUiTest {
        setContent {
            COUITheme {
                Column(Modifier.width(360.dp)) {
                    SwitchPreference(checked = true, onCheckedChange = {}, title = LONG_TITLE)
                    SwitchPreference(checked = true, onCheckedChange = {}, title = LONG_TITLE, endActions = {})
                }
            }
        }
        assertSameRows(LONG_TITLE)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.assertSameRows(text: String) {
        // The rows are clickable and merge their texts: look at the text nodes themselves.
        val nodes = onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(2, nodes.size)
        val (default, empty) = nodes.map { it.boundsInRoot }
        val rowHeight = onRoot().fetchSemanticsNode().boundsInRoot.height / 2f
        assertEquals(empty.left, default.left, "left of \"$text\"")
        assertEquals(empty.width, default.width, "width of \"$text\"")
        assertEquals(empty.top - rowHeight, default.top, "top of \"$text\" within its row")
    }
}

private const val LONG_TITLE = "A title long enough to wrap onto a second line in a narrow row"
