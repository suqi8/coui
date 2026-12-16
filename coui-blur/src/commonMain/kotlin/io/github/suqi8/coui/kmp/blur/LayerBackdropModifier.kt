// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.TraversableNode.Companion.TraverseDescendantsAction
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.platform.InspectorInfo
import io.github.suqi8.coui.kmp.blur.internal.activeBackdropRecordings
import io.github.suqi8.coui.kmp.blur.internal.recordLayer

/**
 * Captures the content of this composable into the given [LayerBackdrop]'s graphics layer.
 * Place this modifier on the container whose content should appear as the blurred background.
 *
 * @param backdrop The [LayerBackdrop] whose graphics layer records this composable's content.
 */
fun Modifier.layerBackdrop(backdrop: LayerBackdrop): Modifier = this then LayerBackdropElement(backdrop)

private class LayerBackdropElement(
    val backdrop: LayerBackdrop,
) : ModifierNodeElement<LayerBackdropNode>() {

    override fun create(): LayerBackdropNode = LayerBackdropNode(backdrop)

    override fun update(node: LayerBackdropNode) {
        node.updateBackdrop(backdrop)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "layerBackdrop"
        properties["backdrop"] = backdrop
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LayerBackdropElement) return false
        return backdrop == other.backdrop
    }

    override fun hashCode(): Int = backdrop.hashCode()
}

/**
 * A backdrop consumer that remembers which capture layers enclose it; a capture node above it tells
 * it to look again when it attaches or changes its layer.
 */
internal interface BackdropCaptureObserver : TraversableNode {
    override val traverseKey: Any get() = Key

    fun invalidateBackdropAncestors()

    companion object {
        val Key = Any()
    }
}

internal class LayerBackdropNode(
    backdrop: LayerBackdrop,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    TraversableNode {

    override val traverseKey: Any get() = Key

    private var backdrop: LayerBackdrop = backdrop

    val graphicsLayer: GraphicsLayer get() = backdrop.graphicsLayer

    fun updateBackdrop(backdrop: LayerBackdrop) {
        if (this.backdrop !== backdrop) {
            val layerChanged = graphicsLayer !== backdrop.graphicsLayer
            this.backdrop.layerCoordinates = null
            this.backdrop = backdrop
            if (layerChanged) invalidateBackdropDescendants()
        }
        invalidateDraw()
    }

    override fun onAttach() {
        sideEffect { invalidateBackdropDescendants() }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        // Consumers drawn during the recording see that their backdrop is the one being recorded.
        val recordings = activeBackdropRecordings
        recordings.add(graphicsLayer)
        try {
            recordLayer(graphicsLayer) { backdrop.onDraw(this@draw) }
        } finally {
            recordings.removeAt(recordings.lastIndex)
        }
    }

    private fun invalidateBackdropDescendants() {
        // A queued side effect may run after the node has left the tree.
        if (!isAttached) return
        traverseDescendants(BackdropCaptureObserver.Key) { observer ->
            (observer as BackdropCaptureObserver).invalidateBackdropAncestors()
            TraverseDescendantsAction.ContinueTraversal
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) {
            backdrop.layerCoordinates = coordinates
        }
    }

    override fun onDetach() {
        // The consumers below are no longer captured by this layer.
        invalidateBackdropDescendants()
        backdrop.layerCoordinates = null
    }

    companion object {
        val Key = Any()
    }
}
