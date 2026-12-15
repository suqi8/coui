// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Builds Monet colors from a fixed seed for every palette style and spec, so a
 * material-color-utilities upgrade that moves a referenced type fails here instead of at runtime.
 */
class ColorsFromSeedTest {

    private val seed = Color(0xFF4285F4)

    @Test
    fun everyStyleAndSpecBuildsLightAndDarkColorsFromASeed() {
        for (style in ThemePaletteStyle.entries) {
            for (spec in ThemeColorSpec.entries) {
                val light = colorsFromSeed(seed = seed, colorSpec = spec, paletteStyle = style, dark = false)
                val dark = colorsFromSeed(seed = seed, colorSpec = spec, paletteStyle = style, dark = true)
                assertFalse(light.isDark, "$style $spec light")
                assertTrue(dark.isDark, "$style $spec dark")
                assertNotEquals(light.primary, dark.primary, "$style $spec primary")
            }
        }
    }
}
