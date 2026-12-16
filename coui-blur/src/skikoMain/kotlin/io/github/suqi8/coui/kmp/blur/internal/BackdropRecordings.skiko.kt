// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur.internal

import androidx.compose.ui.graphics.layer.GraphicsLayer

// Skiko targets draw every window on the single UI thread.
internal actual val activeBackdropRecordings: ArrayList<GraphicsLayer> = ArrayList()
