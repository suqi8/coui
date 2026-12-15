// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import android.os.Build
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import java.io.File
import java.io.RandomAccessFile

/**
 * The OPlus UI font (`SysFont-Regular.ttf`, a link to the current OplusOSUI font), one `wght`
 * instance per weight step like the `sans-serif` family in the system `fonts.xml`.
 *
 * `null`, so Compose keeps its own default, on systems without that font, below API 26 (no font
 * variations) and when the linked font has no variation axes: a static font picked in the theme
 * store would render every weight regular through this family, while the default path still fakes
 * the bold weights.
 */
internal actual val PlatformDefaultFontFamily: FontFamily? by lazy {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@lazy null
    val file = File(OPLUS_UI_FONT_PATH)
    if (!runCatching { file.isFile && file.canRead() && file.isVariableFont() }.getOrDefault(false)) return@lazy null
    FontFamily(
        (100..1000 step 100).map { weight ->
            Font(
                file = file,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            )
        },
    )
}

/** Whether this OpenType file has an `fvar` table, read from its table directory. */
private fun File.isVariableFont(): Boolean = RandomAccessFile(this, "r").use { font ->
    font.skipBytes(4) // sfntVersion
    val tableCount = font.readUnsignedShort()
    font.skipBytes(6) // searchRange, entrySelector, rangeShift
    (0 until tableCount).any {
        val tag = font.readInt()
        font.skipBytes(12) // checksum, offset, length
        tag == FVAR_TAG
    }
}

private const val OPLUS_UI_FONT_PATH = "/system/fonts/SysFont-Regular.ttf"

/** The OpenType tag `fvar`. */
private const val FVAR_TAG = 0x66766172
