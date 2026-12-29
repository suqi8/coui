// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.effect.CAUSTIC_FAB_SHADOW_ATTENUATION
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.MaterialCausticSpec
import io.github.suqi8.coui.kmp.effect.flatten
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FloatingActionButtonTest {

    @Test
    fun disabledFillMatchesCoui() = runComposeUiTest {
        var light = Color.Unspecified
        var dark = Color.Unspecified
        setContent {
            COUITheme(colors = lightColorScheme()) { light = FloatingActionButtonDefaults.disabledContainerColor() }
            COUITheme(colors = darkColorScheme()) { dark = FloatingActionButtonDefaults.disabledContainerColor() }
        }
        waitForIdle()
        assertClose(0xFFB2D9FF.toInt(), light.toArgb())
        assertClose(0xFF3E6083.toInt(), dark.toArgb())
    }

    @Test
    fun shadowGeometryFollowsTheOplusLight() {
        // 60dp at 10000dp under a 2000dp light: a ~12dp penumbra.
        val penumbra = FloatingActionButtonDefaults.shadowPenumbra(60.dp).value
        assertTrue(abs(penumbra - 12.07f) < 0.01f, "penumbra $penumbra")
    }

    @Test
    fun backdropPresetsMatchCoui() {
        val blue = Color(0xFF0080FF)
        val light = fabBackdropSpec(isDark = false, enabled = true, fill = blue, disabledFill = Color.Gray, themeFill = true)
        assertEquals(10f, light.blurRadiusPx)
        assertEquals(229, (light.layer1.alpha * 255f + 0.5f).toInt())
        assertEquals(Color(0x1AFFFFFF), light.layer2)
        assertEquals(BlendMode.Overlay, light.mode2)
        val dark = fabBackdropSpec(isDark = true, enabled = true, fill = blue, disabledFill = Color.Gray, themeFill = true)
        assertEquals(230, (dark.layer1.alpha * 255f + 0.5f).toInt())
        assertEquals(Color(0x19FFFFFF), dark.layer2)
        val disabled = fabBackdropSpec(isDark = false, enabled = false, fill = blue, disabledFill = Color.Gray, themeFill = true)
        assertEquals(77, (disabled.layer1.alpha * 255f + 0.5f).toInt())
        val custom = fabBackdropSpec(isDark = false, enabled = false, fill = Color.Red, disabledFill = Color.Gray, themeFill = false)
        assertEquals(Color.Gray, custom.layer1)
    }

    @Test
    fun strokePresetsMatchCoui() {
        assertEquals(0.25f, fabStrokeParams(isDark = false, enabled = true).edgeAlpha)
        assertEquals(2.5f, fabStrokeParams(isDark = true, enabled = true).edgeWidth)
        assertEquals(0.075f, fabStrokeParams(isDark = false, enabled = false).edgeAlpha)
        assertEquals(0.12f, fabStrokeParams(isDark = true, enabled = false).edgeAlpha)
        assertEquals(2f, fabStrokeParams(isDark = true, enabled = false).shadowFadeScale)
    }

    @Test
    fun disabledButtonIgnoresClicks() = runComposeUiTest {
        var clicks by mutableIntStateOf(0)
        var enabled by mutableIntStateOf(1)
        setContent {
            COUITheme {
                Box(Modifier.padding(80.dp)) {
                    FloatingActionButton(
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("fab"),
                        enabled = enabled == 1,
                    ) {}
                }
            }
        }
        onNodeWithTag("fab").performClick()
        waitForIdle()
        assertEquals(1, clicks)
        enabled = 0
        waitForIdle()
        onNodeWithTag("fab").performClick()
        waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun fadingFabsAvoidDarkRingsAndPremultipliedOverflow() = runComposeUiTest {
        val fadeLayer = Modifier.graphicsLayer {
            alpha = 0.5f
            compositingStrategy = CompositingStrategy.Offscreen
        }
        var scene by mutableIntStateOf(0)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3.5f)) {
                COUITheme(colors = lightColorScheme()) {
                    Box(
                        modifier = Modifier.size(120.dp).background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (scene) {
                            0 -> FloatingActionButton(
                                onClick = {},
                                modifier = fadeLayer,
                                shadowElevation = 0.dp,
                            ) {}

                            1 -> FloatingActionButton(
                                onClick = {},
                                modifier = fadeLayer,
                                containerColor = FloatingActionButtonDefaults.secondaryContainerColor(),
                                shadowElevation = 0.dp,
                            ) {}

                            else -> FloatingActionButton(
                                onClick = {},
                                modifier = fadeLayer,
                                containerColor = Color.White,
                                shadowElevation = 0.dp,
                            ) {}
                        }
                    }
                }
            }
        }

        // Primary blue FAB fading on white: guard against premultiplied blue channel wraparound.
        waitForIdle()
        val primaryPixels = onRoot().captureToImage().toPixelMap()
        for (y in 0 until primaryPixels.height) {
            for (x in 0 until primaryPixels.width) {
                val p = primaryPixels[x, y]
                assertTrue(
                    !(p.blue < 0.4f && p.green > 0.6f),
                    "corrupted non-blue edge pixel at ($x, $y): $p",
                )
            }
        }

        // Secondary translucent FAB (#0F000000) fading on white: no dark ColorDodge ring or black overflow arcs.
        scene = 1
        waitForIdle()
        val secondaryPixels = onRoot().captureToImage().toPixelMap()
        for (y in 0 until secondaryPixels.height) {
            for (x in 0 until secondaryPixels.width) {
                val lum = secondaryPixels[x, y].red * 255f
                assertTrue(lum >= 242f, "unexpected dark pixel on fading secondary FAB at ($x, $y): $lum")
            }
        }

        // Opaque white FAB fading on white: no anti-aliased ColorDodge dark perimeter ring.
        scene = 2
        waitForIdle()
        val whitePixels = onRoot().captureToImage().toPixelMap()
        for (y in 0 until whitePixels.height) {
            for (x in 0 until whitePixels.width) {
                val lum = whitePixels[x, y].red * 255f
                assertTrue(lum >= 253f, "unexpected dark perimeter pixel on fading white FAB at ($x, $y): $lum")
            }
        }
    }

    @Test
    fun fabBackdropUsesFullRectShapeAndCausticShadowAttenuation() = runComposeUiTest {
        var backdropShape: Shape? = null
        var causticSpec: MaterialCausticSpec? = null
        val provider = object : MaterialBackdropProvider {
            override fun materialBackdrop(spec: MaterialBackdropSpec, shape: Shape): Modifier {
                backdropShape = shape
                return Modifier.background(spec.flatten(Color.White), shape)
            }

            override fun causticShadow(
                spec: MaterialCausticSpec,
                color: Color,
                cornerRadius: Dp,
                fallbackLuminance: Float,
                oval: Boolean,
                alphaScale: () -> Float,
            ): Modifier? {
                causticSpec = spec
                return null
            }
        }
        var shadowElevation by mutableStateOf(FloatingActionButtonDefaults.ShadowElevation)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3.5f)) {
                COUITheme(colors = lightColorScheme()) {
                    Box(
                        modifier = Modifier.size(120.dp).background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalMaterialBackdrop provides provider) {
                            FloatingActionButton(
                                onClick = {},
                                containerColor = Color.White,
                                shadowElevation = shadowElevation,
                            ) {}
                        }
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(RectangleShape, backdropShape, "FAB backdrop must stay full-rect inside squircleSurface")
        assertEquals(
            CAUSTIC_FAB_SHADOW_ATTENUATION,
            causticSpec?.shadowAttenuation,
            "FAB causticShadow must forward CausticFab shadow attenuation",
        )
        // With shadow off, every pixel on the 360-degree anti-aliased perimeter must stay bright white.
        shadowElevation = 0.dp
        waitForIdle()
        val pixels = onRoot().captureToImage().toPixelMap()
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                val lum = pixels[x, y].red * 255f
                assertTrue(lum >= 253f, "unexpected dark edge pixel on white FAB with backdrop at ($x, $y): $lum")
            }
        }
    }

    @Test
    fun expandableFabLabelOmitsCausticShadowAndFadesCleanlyWhenDisabled() = runComposeUiTest {
        var causticCalls = 0
        val backdropSpecs = mutableListOf<MaterialBackdropSpec>()
        val provider = object : MaterialBackdropProvider {
            override fun materialBackdrop(spec: MaterialBackdropSpec, shape: Shape): Modifier {
                backdropSpecs += spec
                return Modifier.background(spec.flatten(Color.White), shape)
            }

            override fun causticShadow(
                spec: MaterialCausticSpec,
                color: Color,
                cornerRadius: Dp,
                fallbackLuminance: Float,
                oval: Boolean,
                alphaScale: () -> Float,
            ): Modifier? {
                causticCalls++
                return null
            }
        }
        val customGreen = Color(0xFF10B981)
        var withBackdrop by mutableIntStateOf(1)
        var useCustomLabel by mutableIntStateOf(0)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3.5f)) {
                COUITheme(colors = lightColorScheme()) {
                    Box(
                        modifier = Modifier.size(220.dp).background(Color.White).padding(24.dp),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        CompositionLocalProvider(LocalMaterialBackdrop provides if (withBackdrop == 1) provider else null) {
                            ExpandableFloatingActionButton(
                                expanded = true,
                                onExpandedChange = {},
                                items = listOf(
                                    if (useCustomLabel == 0) {
                                        FloatingActionButtonItem(
                                            icon = {},
                                            onClick = {},
                                            label = "Disabled",
                                            enabled = false,
                                        )
                                    } else {
                                        FloatingActionButtonItem(
                                            icon = {},
                                            onClick = {},
                                            label = "Custom",
                                            labelContainerColor = customGreen,
                                        )
                                    },
                                ),
                            ) {}
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(1000)
        waitForIdle()
        // Main FAB + 1 child FAB = 2 caustic casters; the label pill keeps FloatButton shadow only.
        assertEquals(2, causticCalls, "only main and child FABs should cast Level6Fab caustic light")

        // Custom non-theme label color passes through getNonThemeFabColor without re-alpha'ing to 229/255.
        backdropSpecs.clear()
        useCustomLabel = 1
        waitForIdle()
        assertTrue(
            backdropSpecs.any { it.layer1 == customGreen },
            "custom labelContainerColor must keep its original alpha in backdropSpec",
        )

        // Without a backdrop, a disabled translucent label inside ExpandableFabItem's fading layer
        // must not produce a dark ColorDodge ring or black overflow pixels.
        useCustomLabel = 0
        withBackdrop = 0
        waitForIdle()
        val pixels = onRoot().captureToImage().toPixelMap()
        for (y in 200 until 450) {
            for (x in 40 until 320) {
                val p = pixels[x, y]
                val lum = (0.2126f * p.red + 0.7152f * p.green + 0.0722f * p.blue) * 255f
                assertTrue(lum >= 120f, "unexpected dark ColorDodge pixel on disabled FAB label at ($x, $y): $p")
            }
        }
    }

    private fun assertClose(expected: Int, actual: Int) {
        for (shift in intArrayOf(16, 8, 0)) {
            val e = (expected shr shift) and 0xFF
            val a = (actual shr shift) and 0xFF
            assertTrue(abs(e - a) <= 1, "expected #${expected.toUInt().toString(16)}, got #${actual.toUInt().toString(16)}")
        }
    }
}
