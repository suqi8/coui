// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur.internal

import androidx.compose.ui.graphics.layer.GraphicsLayer

/**
 * The capture layers of the [io.github.suqi8.coui.kmp.blur.LayerBackdrop]s being recorded on the
 * current draw thread, innermost last. A consumer drawn while its own backdrop is recording would
 * sample the layer it is drawn into.
 */
internal expect val activeBackdropRecordings: ArrayList<GraphicsLayer>
