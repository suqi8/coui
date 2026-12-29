// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Verifies [couiCausticShadow] samples the recorded [LayerBackdrop] per pixel so dark or colored
 * regions behind a floating bar receive full caustic glow while bright areas damp by `(1 - gray)^2`,
 * and skips cleanly when placed inside its own capture.
 */
@OptIn(ExperimentalTestApi::class)
class CausticShadowTest {

    @Test
    fun causticLightDampsPerPixelAcrossDarkAndLightBackdropHalves() = runComposeUiTest {
        val darkGreen = Color(0xFF426B41)
        val shadowedWhite = Color(0xFFE7E7E7)
        val level4 = CausticShadowStyle(bottom = 4.9f.dp, sdfWidth = 10.4f.dp, shadowAttenuation = 0.904f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3.5f)) {
                val backdrop = rememberLayerBackdrop()
                Box(Modifier.size(280.dp, 140.dp), contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        Box(Modifier.weight(1f).fillMaxHeight().background(darkGreen))
                        Box(Modifier.weight(1f).fillMaxHeight().background(shadowedWhite))
                    }
                    Box(
                        Modifier
                            .size(220.dp, 56.dp)
                            .couiCausticShadow(
                                backdrop = backdrop,
                                style = level4,
                                color = Color(0x42FFFFFF),
                                cornerRadius = 28.dp,
                                fallbackLuminance = 0.9f,
                            )
                            .background(Color.White),
                    )
                }
            }
        }

        val pixels = onRoot().captureToImage().toPixelMap()
        // 56dp = 196px centred in 140dp = 490px -> bottom edge at y = 342; dy = +2px -> y = 344.
        val leftX = pixels.width / 3
        val rightX = pixels.width * 2 / 3
        val belowY = 344
        val floorY = 440

        val darkLift = (pixels[leftX, belowY].red - pixels[leftX, floorY].red) * 255f
        val lightLift = (pixels[rightX, belowY].red - pixels[rightX, floorY].red) * 255f

        assertTrue(darkLift in 22f..32f, "dark green half should get full caustic lift (~27), got $darkLift")
        assertTrue(lightLift in 11f..19f, "light half should damp caustic lift (~15), got $lightLift")
        assertTrue(darkLift > lightLift + 8f, "per-pixel damping must keep dark lift ($darkLift) well above light lift ($lightLift)")
    }

    @Test
    fun causticShadowInsideItsOwnCaptureSkipsWithoutCrash() = runComposeUiTest {
        val level4 = CausticShadowStyle(bottom = 4.9f.dp, sdfWidth = 10.4f.dp)
        setContent {
            val backdrop = rememberLayerBackdrop()
            Box(Modifier.size(120.dp, 80.dp).layerBackdrop(backdrop).background(Color.Black), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(80.dp, 40.dp)
                        .couiCausticShadow(
                            backdrop = backdrop,
                            style = level4,
                            color = Color(0x42FFFFFF),
                            cornerRadius = 20.dp,
                            fallbackLuminance = 0f,
                        )
                        .background(Color.Red),
                )
            }
        }

        val pixels = onRoot().captureToImage().toPixelMap()
        // Content draws normally and the skipped caustic adds nothing outside the box.
        assertEquals(Color.Red, pixels[60, 40])
        assertEquals(Color.Black, pixels[60, 62])
    }
}
