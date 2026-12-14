// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * The font family the default COUI text styles use, or `null` for the platform default.
 *
 * On ColorOS (and the other OPlus systems) the system views draw text with the OPlus UI variable font
 * at the exact `wght` of their weight. Compose's own `sans-serif` path lands on a different font for
 * Chinese there, which renders a step lighter (a 600 title looks like a system 500). Android returns
 * that UI font with one `wght` instance per weight, so Compose text matches the system views; every
 * other device and platform keeps its own default font.
 */
internal expect val PlatformDefaultFontFamily: FontFamily?
