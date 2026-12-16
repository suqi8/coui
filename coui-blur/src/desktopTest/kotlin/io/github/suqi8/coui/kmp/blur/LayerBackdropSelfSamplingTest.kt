// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A consumer inside the content its own [LayerBackdrop] captures would sample a layer that contains
 * itself. It must draw its content without the backdrop effect instead, while a consumer outside the
 * capture keeps sampling it.
 */
@OptIn(ExperimentalTestApi::class)
class LayerBackdropSelfSamplingTest {

    @Test
    fun aConsumerInsideItsOwnCaptureSkipsTheEffectAndKeepsItsContent() = runComposeUiTest {
        setContent {
            val backdrop = rememberLayerBackdrop()
            val effect = Modifier.size(48.dp).drawBackdrop(
                backdrop = backdrop,
                shape = { RectangleShape },
                effects = {},
                onDrawSurface = { drawRect(Color.Blue) },
            )
            Row {
                Box(Modifier.size(48.dp).layerBackdrop(backdrop).background(Color.Green), contentAlignment = Alignment.Center) {
                    Box(effect, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(16.dp).background(Color.Red))
                    }
                }
                Box(effect)
            }
        }

        val pixels = onRoot().captureToImage().toPixelMap()
        // Inside the capture: no surface, the page and the consumer's own content show.
        assertEquals(Color.Green, pixels[6, 24])
        assertEquals(Color.Red, pixels[24, 24])
        // Outside the capture: the effect still draws.
        assertEquals(Color.Blue, pixels[72, 24])
    }

    @Test
    fun aConsumerInItsOwnLayerFollowsChangesToTheCaptureAboveIt() = runComposeUiTest {
        val capture = mutableStateOf<Int?>(null)
        setContent {
            val source = rememberLayerBackdrop()
            val unrelated = rememberLayerBackdrop()
            Box(
                Modifier.size(48.dp)
                    .then(
                        when (capture.value) {
                            1 -> Modifier.layerBackdrop(source)
                            2 -> Modifier.layerBackdrop(unrelated)
                            else -> Modifier
                        },
                    )
                    .background(Color.Green),
            ) {
                Box(
                    Modifier.size(48.dp)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawBackdrop(source, shape = { RectangleShape }, effects = {}, onDrawSurface = { drawRect(Color.Blue) }),
                )
            }
        }

        fun surfaceColor() = onRoot().captureToImage().toPixelMap()[24, 24]

        assertEquals(Color.Blue, surfaceColor())
        runOnIdle { capture.value = 1 }
        assertEquals(Color.Green, surfaceColor())
        runOnIdle { capture.value = 2 }
        assertEquals(Color.Blue, surfaceColor())
        runOnIdle { capture.value = 1 }
        assertEquals(Color.Green, surfaceColor())
        runOnIdle { capture.value = null }
        assertEquals(Color.Blue, surfaceColor())
    }
}
