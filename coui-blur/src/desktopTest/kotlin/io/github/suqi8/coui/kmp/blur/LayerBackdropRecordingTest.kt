// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a [LayerBackdrop] shows on the screen and what it captures, for each way it records: the
 * default single pass, the single pass with a capture-only background, and a custom onDraw.
 *
 * The capture spans a 96 x 48 black page; its content is a red square at the top start of each
 * half. A consumer over the end half draws the captured end half without any effect.
 */
@OptIn(ExperimentalTestApi::class)
class LayerBackdropRecordingTest {

    @Test
    fun theDefaultCaptureShowsTheContentOnScreenAndInTheCapture() = runComposeUiTest {
        setContent { Page { rememberLayerBackdrop() } }

        val pixels = onRoot().captureToImage().toPixelMap()
        assertEquals(Color.Red, pixels[8, 8])
        assertEquals(Color.Black, pixels[30, 30])
        // The consumer samples the captured content; where it is transparent the page shows.
        assertEquals(Color.Red, pixels[56, 8])
        assertEquals(Color.Black, pixels[78, 30])
    }

    @Test
    fun aBackgroundColorIsPaintedInTheCaptureOnly() = runComposeUiTest {
        setContent { Page { rememberLayerBackdrop(backgroundColor = Color.Yellow) } }

        val pixels = onRoot().captureToImage().toPixelMap()
        assertEquals(Color.Red, pixels[8, 8])
        assertEquals(Color.Black, pixels[30, 30])
        assertEquals(Color.Red, pixels[56, 8])
        assertEquals(Color.Yellow, pixels[78, 30])
    }

    @Test
    fun aCustomOnDrawStillDrawsTheContentToTheScreenAndItsOwnCapture() = runComposeUiTest {
        setContent {
            Page {
                rememberLayerBackdrop {
                    drawRect(Color.Yellow)
                    drawContent()
                }
            }
        }

        val pixels = onRoot().captureToImage().toPixelMap()
        assertEquals(Color.Red, pixels[8, 8])
        assertEquals(Color.Black, pixels[30, 30])
        assertEquals(Color.Red, pixels[56, 8])
        assertEquals(Color.Yellow, pixels[78, 30])
    }

    @Composable
    private fun Page(backdrop: @Composable () -> LayerBackdrop) {
        val captured = backdrop()
        Box(Modifier.size(96.dp, 48.dp).background(Color.Black)) {
            Box(Modifier.size(96.dp, 48.dp).layerBackdrop(captured)) {
                Box(Modifier.size(16.dp).background(Color.Red))
                Box(Modifier.offset(x = 48.dp).size(16.dp).background(Color.Red))
            }
            Box(
                Modifier
                    .offset(x = 48.dp)
                    .size(48.dp)
                    .drawBackdrop(backdrop = captured, shape = { RectangleShape }, effects = {}),
            )
        }
    }
}
