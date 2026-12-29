// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Density
import io.github.suqi8.coui.kmp.blur.internal.InverseLayerScope
import io.github.suqi8.coui.kmp.blur.internal.activeBackdropRecordings

private val DefaultOnDraw: ContentDrawScope.() -> Unit = { drawContent() }

/**
 * Creates and remembers a [LayerBackdrop] that captures content from a [GraphicsLayer].
 *
 * Use [Modifier.layerBackdrop][layerBackdrop] on the content container to capture its
 * rendered output, then pass this [LayerBackdrop] to blur modifiers.
 *
 * The instance is keyed only on [graphicsLayer]; [backgroundColor] and [onDraw] are read via
 * [rememberUpdatedState] so a fresh lambda each frame does not rebuild the backdrop and reset its
 * layer coordinates.
 *
 * With the default [onDraw] the content is recorded once per frame and that recording is both
 * drawn to the screen and used as the capture. A custom [onDraw] draws the content to the screen
 * and records it a second time for the capture, which doubles the draw work of the whole subtree.
 *
 * @param graphicsLayer The graphics layer to record content into.
 * @param backgroundColor An opaque fill painted behind the captured content in the capture only;
 *   the screen keeps showing what lies behind the container. A page capture needs one, so the blur
 *   never samples transparent pixels. Prefer it to painting the fill in [onDraw], which would
 *   record the content twice.
 * @param onDraw Custom draw logic for the layer content.
 */
@Composable
fun rememberLayerBackdrop(
    graphicsLayer: GraphicsLayer = rememberGraphicsLayer(),
    backgroundColor: Color = Color.Unspecified,
    onDraw: ContentDrawScope.() -> Unit = DefaultOnDraw,
): LayerBackdrop {
    val currentOnDraw by rememberUpdatedState(onDraw)
    val currentBackgroundColor by rememberUpdatedState(backgroundColor)
    return remember(graphicsLayer) {
        LayerBackdrop(
            graphicsLayer = graphicsLayer,
            onDraw = { currentOnDraw() },
            backgroundColor = { currentBackgroundColor },
            recordsContentOnce = { currentOnDraw === DefaultOnDraw },
        )
    }
}

/**
 * A [Backdrop] that draws from a captured [GraphicsLayer].
 * The layer content is captured via [Modifier.layerBackdrop][layerBackdrop].
 *
 * @property graphicsLayer The [GraphicsLayer] holding the captured content drawn as the backdrop.
 */
@Stable
class LayerBackdrop internal constructor(
    val graphicsLayer: GraphicsLayer,
    internal val onDraw: ContentDrawScope.() -> Unit,
    internal val backgroundColor: () -> Color = { Color.Unspecified },
    internal val recordsContentOnce: () -> Boolean = { false },
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    internal var layerCoordinates: LayoutCoordinates? by mutableStateOf(null)

    override var offsetResidualX: Float = 0f
        internal set
    override var offsetResidualY: Float = 0f
        internal set

    private var inverseLayerScope: InverseLayerScope? = null
    private var reportedSelfSampling = false

    /**
     * Whether a consumer must not sample this backdrop: it is drawn while this backdrop records,
     * or it sits inside the content this backdrop captures. Either way it would sample a layer that
     * contains itself (a feedback loop), so it draws without the backdrop instead.
     */
    internal fun shouldSkipSampling(scope: BackdropEffectScopeImpl?): Boolean = shouldSkipSampling(scope?.isCapturedByAncestor(this) == true)

    internal fun shouldSkipSampling(capturedByAncestor: Boolean): Boolean {
        // The cached ancestor check settles nearly every case: whatever records into this layer is
        // a descendant of its capture node. The recording stack only backs up a custom onDraw.
        if (!capturedByAncestor && !isRecording()) return false
        if (!reportedSelfSampling) {
            reportedSelfSampling = true
            println("COUI: Skipping backdrop self-sampling. Place consumers outside the layerBackdrop capture.")
        }
        return true
    }

    private fun isRecording(): Boolean {
        val recordings = activeBackdropRecordings
        for (index in recordings.lastIndex downTo 0) {
            if (recordings[index] === graphicsLayer) return true
        }
        return false
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        val coordinates = coordinates ?: return
        val layerCoordinates = layerCoordinates ?: return
        if (shouldSkipSampling(density as? BackdropEffectScopeImpl)) return

        val offset = try {
            layerCoordinates.localPositionOf(coordinates)
        } catch (_: Exception) {
            coordinates.positionInWindow() - layerCoordinates.positionInWindow()
        }

        val consumerSize = (density as? BackdropEffectScope)?.size ?: size

        withTransform({
            if (layerBlock != null) {
                with(obtainInverseLayerScope()) { inverseTransform(density, consumerSize, layerBlock) }
            }
            if (downscaleFactor > 1) {
                val inv = 1f / downscaleFactor
                val scaledX = offset.x * inv
                val scaledY = offset.y * inv
                val roundedX = kotlin.math.round(scaledX * 0.5f).toInt().toFloat() * 2f
                val roundedY = kotlin.math.round(scaledY * 0.5f).toInt().toFloat() * 2f
                offsetResidualX = (scaledX - roundedX) * downscaleFactor
                offsetResidualY = (scaledY - roundedY) * downscaleFactor
                translate(-roundedX, -roundedY)
                scale(inv, inv, Offset.Zero)
            } else {
                offsetResidualX = 0f
                offsetResidualY = 0f
                translate(-offset.x, -offset.y)
            }
        }) {
            drawLayer(graphicsLayer)
        }
    }

    private fun obtainInverseLayerScope(): InverseLayerScope = inverseLayerScope?.apply { reset() }
        ?: InverseLayerScope().also { inverseLayerScope = it }
}
