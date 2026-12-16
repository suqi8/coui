// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.suqi8.coui.kmp.squircle.addLegacySquircleRect
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.PlatformDefaultFontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos

/**
 * A [Badge] component with COUI style.
 *
 * A hint red dot mirroring COUIHintRedDot with its three forms:
 * - [count] <= 0: a plain 6dp dot (POINT_ONLY_MODE).
 * - [count] in 1..999: a 16dp-high capsule showing the number, widening with the digit count
 *   (16dp under 10, 20dp under 100, 26dp under 1000).
 * - [count] >= 1000: a 20dp-wide capsule showing a three-dot ellipsis (COUI red_dot_more).
 *
 * Count changes animate like the original: the capsule width eases over 517ms
 * (COUIMoveEaseInterpolator) while the old and new numbers crossfade over 150ms on the framework
 * default accelerate-decelerate curve.
 *
 * Toggling [visible] scales the badge from / to nothing over 520ms on COUIMoveEaseInterpolator
 * (COUIHintRedDot.executeScaleAnim); once hidden the badge takes no space (`View.GONE`).
 *
 * Use [BadgeBox] to anchor a badge at the top end corner of an icon.
 *
 * @param modifier The modifier to be applied to the [Badge].
 * @param count The number shown in the [Badge]; values <= 0 show a plain dot.
 * @param visible Whether the [Badge] is shown. Changes play the COUI show / hide scale animation.
 * @param stroke Whether to draw a white outline around the [Badge]
 *   (POINT_ONLY_MODE_STROKE / POINT_NUM_MODE_STROKE), for badges on colored surfaces.
 * @param colors The [BadgeColors] of the [Badge].
 * @param dotDiameter The diameter of the plain dot form.
 * @param height The height of the number capsule form.
 * @param navigation Whether the number capsule takes the bottom-navigation widths
 *   (`COUIHintRedDot` `POINT_NAVI_WITH_NUM`, `getNaviBgWidth`): 12dp under 10, 16dp under 100 and
 *   20dp otherwise, not widened to [height], instead of 16 / 20 / 26dp.
 */
@Composable
fun Badge(
    modifier: Modifier = Modifier,
    count: Int = 0,
    visible: Boolean = true,
    stroke: Boolean = false,
    colors: BadgeColors = BadgeDefaults.badgeColors(),
    dotDiameter: Dp = BadgeDefaults.DotDiameter,
    height: Dp = BadgeDefaults.Height,
    navigation: Boolean = false,
) {
    BadgeScaleVisibility(visible = visible) { scaleModifier ->
        if (count <= 0) {
            DotBadge(stroke = stroke, colors = colors, dotDiameter = dotDiameter, modifier = modifier.then(scaleModifier))
        } else {
            CapsuleBadge(
                label = count.toString(),
                ellipsis = count >= OverflowCount,
                targetWidth = if (navigation) naviBadgeWidth(count) else badgeWidth(count, height),
                stroke = stroke,
                colors = colors,
                height = height,
                modifier = modifier.then(scaleModifier),
            )
        }
    }
}

/**
 * A text [Badge], mirroring `COUIHintRedDot.setPointText(String)` in the number capsule modes.
 *
 * A numeric [text] behaves like the count badge. Any other text picks the capsule width by its
 * measured width (COUIHintRedDotHelper.getBgWidth(String)): narrower than "10" takes the 16dp
 * width, narrower than "100" 20dp, narrower than "1000" 26dp; anything wider falls back to the 20dp
 * capsule with the three-dot ellipsis (COUIHintRedDotHelper.drawText). Keep the text short, like
 * "N" or "Hot".
 *
 * @param text The text shown in the [Badge].
 * @param modifier The modifier to be applied to the [Badge].
 * @param visible Whether the [Badge] is shown. Changes play the COUI show / hide scale animation.
 * @param stroke Whether to draw a white outline around the [Badge] (POINT_NUM_MODE_STROKE).
 * @param colors The [BadgeColors] of the [Badge].
 * @param height The height of the capsule.
 * @param navigation Whether the capsule takes the bottom-navigation widths
 *   (`POINT_NAVI_WITH_NUM`, COUIHintRedDotHelper.getNaviBgWidth(String)): 12dp under the width of
 *   "10", 20dp under "100", 26dp under "1000" and 20dp otherwise.
 */
@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    stroke: Boolean = false,
    colors: BadgeColors = BadgeDefaults.badgeColors(),
    height: Dp = BadgeDefaults.Height,
    navigation: Boolean = false,
) {
    val numeric = remember(text) { text.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.toIntOrNull() }
    val density = LocalDensity.current
    val textStyle = TextStyle(fontFamily = PlatformDefaultFontFamily, fontSize = with(density) { BadgeDefaults.TextSize.toSp() }, fontWeight = FontWeight.Medium)
    val measurer = rememberTextMeasurer()
    // COUIHintRedDotHelper compares the text width with the widths of "10", "100" and "1000".
    val tier = remember(text, numeric, textStyle, measurer) {
        if (numeric != null || text.isEmpty()) {
            -1
        } else {
            val width = measurer.measure(text, textStyle).size.width
            when {
                width < measurer.measure("10", textStyle).size.width -> 0
                width < measurer.measure("100", textStyle).size.width -> 1
                width < measurer.measure("1000", textStyle).size.width -> 2
                else -> 3
            }
        }
    }
    val width = when {
        numeric != null -> if (navigation) naviBadgeWidth(numeric) else badgeWidth(numeric, height)

        text.isEmpty() -> if (navigation) BadgeDefaults.NaviSmallWidth else badgeWidth(0, height)

        navigation -> when (tier) {
            0 -> BadgeDefaults.NaviSmallWidth
            2 -> BadgeDefaults.LargeWidth
            else -> BadgeDefaults.MediumWidth
        }

        else -> when (tier) {
            0 -> maxOf(BadgeDefaults.SmallWidth, height)
            2 -> maxOf(BadgeDefaults.LargeWidth, height)
            else -> maxOf(BadgeDefaults.MediumWidth, height)
        }
    }
    BadgeScaleVisibility(visible = visible) { scaleModifier ->
        CapsuleBadge(
            label = text,
            ellipsis = if (numeric != null) numeric >= OverflowCount else tier == 3,
            targetWidth = width,
            stroke = stroke,
            colors = colors,
            height = height,
            modifier = modifier.then(scaleModifier),
        )
    }
}

/**
 * The COUIHintRedDot.executeScaleAnim show / hide animation: the badge scales 0 -> 1 or 1 -> 0
 * over [BadgeDefaults.ScaleAnimDurationMillis] on COUIMoveEaseInterpolator, and is removed from
 * the layout once hidden.
 */
@Composable
private fun BadgeScaleVisibility(
    visible: Boolean,
    content: @Composable (scaleModifier: Modifier) -> Unit,
) {
    val scale = animateOnChange(
        target = if (visible) 1f else 0f,
        converter = Float.VectorConverter,
        spec = BadgeScaleSpec,
    )
    // The scale is read in the layer only: composition just follows the ends of the animation.
    val atRest by remember(scale) { derivedStateOf { scale.value == 1f } }
    val gone by remember(scale) { derivedStateOf { scale.value == 0f } }
    if (!visible && gone) return
    content(
        if (atRest) {
            Modifier
        } else {
            Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
        },
    )
}

/**
 * A layout that anchors [badge] at the top end corner of [content], mirroring
 * COUIRedDotFrameLayout.
 *
 * A positive [overhang] lets the badge stick out of the content's top end corner by that amount
 * and grows the layout accordingly (COUI rectangular anchors); a negative [overhang] insets the
 * badge inside the corner instead (COUI circular anchors such as avatars).
 *
 * @param badge The badge to anchor, typically a [Badge].
 * @param modifier The modifier to be applied to the layout.
 * @param overhang How far the badge extends beyond the content's top end corner.
 * @param content The anchor content, typically an icon.
 */
@Composable
fun BadgeBox(
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    overhang: Dp = BadgeDefaults.DotOverhang,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box { content() }
            Box { badge() }
        },
    ) { measurables, constraints ->
        val overhangPx = overhang.roundToPx()
        val outsetPx = maxOf(overhangPx, 0)
        val insetPx = maxOf(-overhangPx, 0)
        val contentPlaceable = measurables[0].measure(constraints.offset(-outsetPx, -outsetPx))
        val badgePlaceable = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(contentPlaceable.width + outsetPx)
        val height = constraints.constrainHeight(contentPlaceable.height + outsetPx)
        layout(width, height) {
            contentPlaceable.placeRelative(0, outsetPx)
            badgePlaceable.placeRelative(width - badgePlaceable.width - insetPx, insetPx)
        }
    }
}

/** The plain dot form (COUIHintRedDotHelper.drawPointOnly / drawPointStroke). */
@Composable
private fun DotBadge(
    stroke: Boolean,
    colors: BadgeColors,
    dotDiameter: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(dotDiameter)
            .drawBehind {
                val radius = size.minDimension / 2f
                if (stroke) {
                    // The white ring eats into the dot: red radius = size / 2 - stroke width.
                    drawCircle(color = colors.strokeColor, radius = radius)
                    drawCircle(color = colors.containerColor, radius = radius - BadgeDefaults.StrokeWidth.toPx())
                } else {
                    drawCircle(color = colors.containerColor, radius = radius)
                }
            },
    )
}

/**
 * The number / text capsule form (COUIHintRedDotHelper.drawPointWithNumber / drawPointWithStroke),
 * showing [label], or the three-dot ellipsis when [ellipsis] is set.
 */
@Composable
private fun CapsuleBadge(
    label: String,
    ellipsis: Boolean,
    targetWidth: Dp,
    stroke: Boolean,
    colors: BadgeColors,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    // The width is read in the layout and draw phases only, so the 517ms resize does not recompose.
    val width = animateOnChange(target = targetWidth, converter = Dp.VectorConverter, spec = BadgeWidthSpec)
    val density = LocalDensity.current
    val fontSize = with(density) { BadgeDefaults.TextSize.toSp() }
    val containerColor = colors.containerColor
    val strokeColor = colors.strokeColor
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val w = constraints.constrainWidth(width.value.roundToPx())
                val h = constraints.constrainHeight(height.roundToPx())
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placeable.place(0, 0) }
            }
            .drawWithCache {
                // drawPointWithNumber clamps couiRoundCornerFULL (72dp) to min(width, height) / 2
                // and draws the capsule with the COUIRoundRectUtil Java path (COUIShapePath), not
                // the Oplus superellipse. drawPointWithStroke passes the unclamped 72dp to the outer
                // path, which folds over itself; the outer ring uses the clamped radius here, the
                // inner fill the same min / 2 rule as COUI. A navigation capsule can be narrower
                // than it is tall (12dp x 16dp): the radius clamps to min(width, height) / 2.
                val radius = minOf(size.width, size.height) / 2f
                val outline = Path().apply { addLegacySquircleRect(size.width, size.height, radius) }
                val fill = if (stroke) {
                    val inset = BadgeDefaults.StrokeWidth.toPx()
                    Path().apply {
                        addLegacySquircleRect(
                            width = size.width - 2 * inset,
                            height = size.height - 2 * inset,
                            cornerRadius = radius - inset,
                            left = inset,
                            top = inset,
                        )
                    }
                } else {
                    null
                }
                onDrawBehind {
                    if (fill != null) {
                        drawPath(outline, color = strokeColor)
                        drawPath(fill, color = containerColor)
                    } else {
                        drawPath(outline, color = containerColor)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BadgeLabelCrossfade(
            target = if (ellipsis) null else label,
            color = colors.contentColor,
            fontSize = fontSize,
        )
    }
}

/**
 * Cross-fades the capsule's label when it changes (the old one fades out while the new one fades
 * in), like a Crossfade, but a badge at rest composes only its label: no transition, no effect.
 */
@Composable
private fun BoxScope.BadgeLabelCrossfade(
    target: String?,
    color: Color,
    fontSize: TextUnit,
) {
    val scope = rememberCoroutineScope()
    val fade = remember { BadgeLabelFade(target) }
    if (target != fade.shown) SideEffect { fade.show(target, scope) }
    val outgoing = fade.outgoing
    if (outgoing != null) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - fade.progress.value },
            contentAlignment = Alignment.Center,
        ) {
            BadgeLabel(outgoing.label, color, fontSize)
        }
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .then(if (outgoing != null) Modifier.graphicsLayer { alpha = fade.progress.value } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        BadgeLabel(fade.shown, color, fontSize)
    }
}

@Composable
private fun BadgeLabel(label: String?, color: Color, fontSize: TextUnit) {
    if (label != null) {
        Text(text = label, color = color, fontSize = fontSize, fontWeight = FontWeight.Medium, maxLines = 1)
    } else {
        BadgeEllipsis(color)
    }
}

/** The label a fading-out capsule still shows; null itself means the ellipsis. */
private class OutgoingLabel(val label: String?)

private class BadgeLabelFade(initial: String?) {
    var shown by mutableStateOf(initial)
        private set
    var outgoing by mutableStateOf<OutgoingLabel?>(null)
        private set
    val progress = Animatable(1f)

    fun show(label: String?, scope: CoroutineScope) {
        if (label == shown) return
        outgoing = OutgoingLabel(shown)
        shown = label
        scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, BadgeLabelFadeSpec)
            outgoing = null
        }
    }
}

/**
 * The value of [target], animated with [spec] whenever it changes. Unlike `animate*AsState`, a
 * value that never changes starts no coroutine and composes no effect.
 */
@Composable
private fun <T, V : AnimationVector> animateOnChange(
    target: T,
    converter: TwoWayConverter<T, V>,
    spec: AnimationSpec<T>,
): State<T> {
    val scope = rememberCoroutineScope()
    val animation = remember { OnChangeAnimation(target, converter) }
    if (target != animation.target) SideEffect { animation.animateTo(target, spec, scope) }
    return animation.value
}

private class OnChangeAnimation<T, V : AnimationVector>(initial: T, converter: TwoWayConverter<T, V>) {
    private val animatable = Animatable(initial, converter)
    val value: State<T> get() = animatable.asState()
    var target: T = initial
        private set

    fun animateTo(target: T, spec: AnimationSpec<T>, scope: CoroutineScope) {
        if (target == this.target) return
        this.target = target
        scope.launch { animatable.animateTo(target, spec) }
    }
}

/** The three-dot ellipsis drawn for counts of 1000 and above (COUI red_dot_more). */
@Composable
private fun BadgeEllipsis(color: Color) {
    val diameter = BadgeDefaults.EllipsisDotDiameter
    val spacing = BadgeDefaults.EllipsisSpacing
    Canvas(modifier = Modifier.size(width = diameter * 3 + spacing * 2, height = diameter)) {
        val r = size.height / 2f
        val step = diameter.toPx() + spacing.toPx()
        val cy = size.height / 2f
        drawCircle(color = color, radius = r, center = Offset(r, cy))
        drawCircle(color = color, radius = r, center = Offset(r + step, cy))
        drawCircle(color = color, radius = r, center = Offset(r + 2 * step, cy))
    }
}

/**
 * The navigation capsule width for [count] (COUIHintRedDotHelper.getNaviBgWidth(int)):
 * coui_hint_red_dot_navi_small_width under 10, coui_small_width under 100, coui_medium_width otherwise.
 */
private fun naviBadgeWidth(count: Int): Dp = when {
    count < 10 -> BadgeDefaults.NaviSmallWidth
    count < 100 -> BadgeDefaults.SmallWidth
    else -> BadgeDefaults.MediumWidth
}

/**
 * The capsule width for [count] (COUIHintRedDotHelper.getBgWidth): small under 10, medium under
 * 100, large under 1000, and back to medium for the 1000+ ellipsis, never narrower than [height].
 */
private fun badgeWidth(count: Int, height: Dp): Dp {
    val base = when {
        count < 10 -> BadgeDefaults.SmallWidth
        count < 100 -> BadgeDefaults.MediumWidth
        count < OverflowCount -> BadgeDefaults.LargeWidth
        else -> BadgeDefaults.MediumWidth
    }
    return if (base > height) base else height
}

/** Contains default values used by [Badge] and [BadgeBox]. */
object BadgeDefaults {

    /** The diameter of the plain dot form (COUI coui_dot_diameter). */
    val DotDiameter = 6.dp

    /** The height of the number capsule form (COUI coui_height). */
    val Height = 16.dp

    /** The navigation capsule width for counts under 10 (COUI coui_hint_red_dot_navi_small_width). */
    val NaviSmallWidth = 12.dp

    /** The capsule width for counts under 10 (COUI coui_small_width). */
    val SmallWidth = 16.dp

    /** The capsule width for counts under 100 and the 1000+ ellipsis (COUI coui_medium_width). */
    val MediumWidth = 20.dp

    /** The capsule width for counts under 1000 (COUI coui_large_width). */
    val LargeWidth = 26.dp

    /**
     * The size of the count text (COUI coui_hint_text_size). Defined in dp like the original,
     * so the badge ignores the user font scale; converted with the current density.
     */
    val TextSize = 10.dp

    /** The width of the white outline in the stroke forms (COUI coui_dot_stroke_width). */
    val StrokeWidth = 1.dp

    /** The diameter of one ellipsis dot (COUI couiEllipsisDiameter). */
    val EllipsisDotDiameter = 2.dp

    /** The gap between two ellipsis dots (COUI coui_hint_red_dot_ellipsis_spacing). */
    val EllipsisSpacing = 2.dp

    /**
     * The default [BadgeBox] overhang for a plain dot on a rectangular icon
     * (COUI coui_hint_red_dot_medium_icon_topend_margin_rectangle).
     */
    val DotOverhang = 2.dp

    /**
     * The [BadgeBox] overhang for a count badge on a rectangular icon
     * (COUI coui_hint_red_dot_medium_number_topend_margin_rectangle).
     */
    val CountOverhang = 3.dp

    /**
     * The duration of the COUI badge show / hide scale animation
     * (COUIHintRedDot RED_POINT_ANIM_DURATION), played when the `visible` flag of [Badge] changes.
     */
    val ScaleAnimDurationMillis = 520

    /**
     * The default [BadgeColors]. COUIHintRedDot fills with couiColorAdditionalRed - a dedicated
     * badge red distinct from the error color - with white text and stroke.
     */
    @Composable
    fun badgeColors(
        containerColor: Color = COUITheme.colorScheme.red,
        contentColor: Color = Color.White,
        strokeColor: Color = Color.White,
    ): BadgeColors = remember(containerColor, contentColor, strokeColor) {
        BadgeColors(
            containerColor = containerColor,
            contentColor = contentColor,
            strokeColor = strokeColor,
        )
    }
}

@Immutable
data class BadgeColors(
    val containerColor: Color,
    val contentColor: Color,
    val strokeColor: Color,
)

/** Counts at or above this render the ellipsis instead of digits (COUIHintRedDotHelper). */
private val OverflowCount = 1000

/** COUIHintRedDot NUM_CHANGE_WIDTH_ANIM_DURATION. */
private val WidthAnimDurationMillis = 517

/** COUIHintRedDot NUM_CHANGE_ALPHA_ANIM_DURATION. */
private val CountFadeDurationMillis = 150

/**
 * The count cross-fade easing. COUIHintRedDot.executeAlphaAnim sets no interpolator on its
 * `ValueAnimator`, so it runs on the framework default AccelerateDecelerateInterpolator:
 * `cos((t + 1) * PI) / 2 + 0.5`.
 */
internal val CountFadeEasing = Easing { fraction -> (cos((fraction + 1) * PI) / 2.0 + 0.5).toFloat() }

/** COUIMoveEaseInterpolator, shared by the width and show / hide animations. */
private val WidthAnimEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

private val BadgeScaleSpec = tween<Float>(durationMillis = BadgeDefaults.ScaleAnimDurationMillis, easing = WidthAnimEasing)

private val BadgeWidthSpec = tween<Dp>(durationMillis = WidthAnimDurationMillis, easing = WidthAnimEasing)

private val BadgeLabelFadeSpec = tween<Float>(durationMillis = CountFadeDurationMillis, easing = CountFadeEasing)
