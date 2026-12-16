// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.effect

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch

/** Defaults for [couiFocusStroke]. */
object COUIFocusStrokeDefaults {
    /**
     * The visible ring width, `default_focus_stroke_radius` (3dp). `COUIStrokeDrawable` strokes
     * the outline with a paint twice as wide and clips one half away.
     */
    val StrokeWidth: Dp = 3.dp
}

// COUIStrokeDrawable focus animator: COUISpringForce response 0.3 / bounce 0 -> stiffness 438.65.
private val FocusStrokeSpring = spring<Float>(dampingRatio = 1f, stiffness = 438.65f)

/**
 * The COUI keyboard-focus ring, after `COUIStrokeDrawable`, which `COUIButton`, `COUISwitch`,
 * `COUIFloatingButton`, `COUISegmentButtonLayout`, `COUIStepperView` and the chips layer over
 * their background.
 *
 * While [interactionSource] reports focus, the outline of [shape] is stroked [strokeWidth] wide in
 * [color] (`?couiColorFocusOutline`), outside the shape by default (`TYPE_OUTER`, a clip with
 * `Region.Op.DIFFERENCE`) or inside it when [inner] is `true` (`TYPE_INNER`, the segment button
 * items). The ring fades in and out on a response 0.3 / bounce 0 spring, and is cleared at once
 * when [enabled] turns `false`. `COUIStrokeDrawable` interpolates the paint colour from fully
 * transparent; here the ring's alpha is animated instead.
 *
 * An outer ring is drawn past the bounds of the node, so the ring must not be clipped by the node
 * or a parent layer.
 *
 * @param interactionSource The interaction source that reports the focus state.
 * @param shape The outline the ring follows, the same shape the component's background uses.
 * @param enabled Whether the component is enabled; a disabled component never shows the ring.
 * @param inner Whether the ring is drawn inside the outline instead of around it.
 * @param color The ring colour.
 * @param strokeWidth The visible ring width.
 */
@Composable
fun Modifier.couiFocusStroke(
    interactionSource: InteractionSource,
    shape: Shape,
    enabled: Boolean = true,
    inner: Boolean = false,
    color: Color = COUITheme.colorScheme.focusOutline,
    strokeWidth: Dp = COUIFocusStrokeDefaults.StrokeWidth,
): Modifier = this then FocusStrokeElement(interactionSource, shape, enabled, inner, color, strokeWidth)

private data class FocusStrokeElement(
    val interactionSource: InteractionSource,
    val shape: Shape,
    val enabled: Boolean,
    val inner: Boolean,
    val color: Color,
    val strokeWidth: Dp,
) : ModifierNodeElement<FocusStrokeNode>() {
    override fun create() = FocusStrokeNode(interactionSource, shape, enabled, inner, color, strokeWidth)

    override fun update(node: FocusStrokeNode) = node.update(interactionSource, shape, enabled, inner, color, strokeWidth)

    override fun InspectorInfo.inspectableProperties() {
        name = "couiFocusStroke"
        properties["interactionSource"] = interactionSource
        properties["shape"] = shape
        properties["enabled"] = enabled
        properties["inner"] = inner
        properties["color"] = color
        properties["strokeWidth"] = strokeWidth
    }
}

/**
 * Follows the focus interactions of its source and draws the ring. A node rather than composed
 * state, so a component that is never focused costs no composition and no animation.
 */
private class FocusStrokeNode(
    private var interactionSource: InteractionSource,
    private var shape: Shape,
    private var enabled: Boolean,
    private var inner: Boolean,
    private var color: Color,
    private var strokeWidth: Dp,
) : Modifier.Node(),
    DrawModifierNode {
    private var focused = false
    private var alpha = 0f
    private var velocity = 0f
    private var animation: Job? = null

    private var outline: Path? = null
    private var outlineSize = Size.Unspecified
    private var outlineDirection: LayoutDirection? = null
    private var outlineDensity = 0f

    override fun onAttach() {
        collectFocus()
    }

    override fun onDetach() {
        // The node scope cancels the collector and the animation.
        animation = null
        focused = false
        alpha = 0f
        velocity = 0f
    }

    fun update(
        interactionSource: InteractionSource,
        shape: Shape,
        enabled: Boolean,
        inner: Boolean,
        color: Color,
        strokeWidth: Dp,
    ) {
        if (this.shape != shape || this.inner != inner) outline = null
        this.shape = shape
        this.inner = inner
        this.color = color
        this.strokeWidth = strokeWidth
        if (this.interactionSource != interactionSource) {
            this.interactionSource = interactionSource
            focused = false
            if (isAttached) {
                coroutineScope.coroutineContext.cancelChildren()
                animation = null
                collectFocus()
            }
        }
        this.enabled = enabled
        retarget()
        invalidateDraw()
    }

    private fun collectFocus() {
        val source = interactionSource
        coroutineScope.launch {
            val focuses = ArrayList<FocusInteraction.Focus>()
            source.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focuses += interaction
                    is FocusInteraction.Unfocus -> focuses -= interaction.focus
                    else -> return@collect
                }
                focused = focuses.isNotEmpty()
                retarget()
            }
        }
    }

    // The ring fades on the spring, and is cleared at once when the component is disabled.
    private fun retarget() {
        if (!isAttached) return
        if (!enabled) {
            animation?.cancel()
            animation = null
            if (alpha != 0f) {
                alpha = 0f
                velocity = 0f
                invalidateDraw()
            }
            return
        }
        val target = if (focused) 1f else 0f
        if (alpha == target && animation?.isActive != true) return
        animation?.cancel()
        animation = coroutineScope.launch {
            animate(alpha, target, velocity, FocusStrokeSpring) { value, speed ->
                alpha = value
                velocity = speed
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val ringAlpha = alpha.coerceIn(0f, 1f)
        if (ringAlpha <= 0f) return
        val path = outline?.takeIf { outlineSize == size && outlineDirection == layoutDirection && outlineDensity == density }
            ?: Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@draw)) }.also {
                outline = it
                outlineSize = size
                outlineDirection = layoutDirection
                outlineDensity = density
            }
        clipPath(path, if (inner) ClipOp.Intersect else ClipOp.Difference) {
            drawPath(path = path, color = color, alpha = ringAlpha, style = Stroke(width = strokeWidth.toPx() * 2f))
        }
    }
}
