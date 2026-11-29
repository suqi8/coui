// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TextFieldCursorTest {

    @Test
    fun fieldFocusedFromCodeTypesAfterTheInitialText() = runComposeUiTest {
        var text by mutableStateOf("/workspace")
        setContent {
            COUITheme {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.testTag("field").focusRequester(focusRequester),
                )
            }
        }
        waitForIdle()
        onNodeWithTag("field").performTextInput("abc")
        waitForIdle()
        assertEquals("/workspaceabc", text)
    }

    @Test
    fun callerTransformKeepsTheCursorInPlace() = runComposeUiTest {
        // A caller that rewrites the input (here to upper case) must not push the cursor to the end.
        var text by mutableStateOf("AB")
        setContent {
            COUITheme {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
                TextField(
                    value = text,
                    onValueChange = { text = it.uppercase() },
                    modifier = Modifier.testTag("field").focusRequester(focusRequester),
                )
            }
        }
        waitForIdle()
        val field = onNodeWithTag("field")
        field.performTextInputSelection(TextRange(1))
        field.performTextInput("x")
        waitForIdle()
        field.performTextInput("y")
        waitForIdle()
        assertEquals("AXYB", text)
    }
}
