// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun platformDarkBackgroundLightness(): Float? {
    val resolver = LocalContext.current.contentResolver
    var lightness by remember(resolver) { mutableStateOf(resolver.readDarkBackgroundLightness()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                lightness = resolver.readDarkBackgroundLightness()
            }
        }
        runCatching { resolver.registerContentObserver(Settings.System.getUriFor(DARK_BACKGROUND_MAX_L_KEY), false, observer) }
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return lightness
}

/** The ColorOS dark style background lightness for system apps; `null` on other systems. */
private fun ContentResolver.readDarkBackgroundLightness(): Float? = runCatching { Settings.System.getString(this, DARK_BACKGROUND_MAX_L_KEY) }
    .getOrNull()
    ?.toFloatOrNull()
    ?.coerceIn(0f, MAX_DARK_BACKGROUND_LIGHTNESS)

private const val DARK_BACKGROUND_MAX_L_KEY = "DarkMode_BackgroundMaxL_System"

/** A dark page never goes past mid gray, whatever the setting holds. */
private const val MAX_DARK_BACKGROUND_LIGHTNESS = 50f
