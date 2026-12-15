// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.effect

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.shader.RuntimeShader
import io.github.suqi8.coui.kmp.shader.asBrush
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The parameters `com.coui.appcompat.uiutil.ShadowUtils` hands `View.setElevation` and
 * `OplusView.setOverrideLightSourceGeometry(-1, lightY, lightZ, lightR, blurR)` for one scheme
 * (every `coui_shadow_blur_r_*` is 0dp).
 *
 * @property elevation `coui_shadow_elevation_*`.
 * @property colorAlpha The ambient and spot colour alpha, `coui_shadow_color_*` / 255.
 * @property lightY The light's height above the view's top edge, negative upwards.
 * @property lightZ The light's distance from the screen; 0 keeps the system light (500dp).
 * @property lightRadius The light's radius; 0 keeps the system light (800dp).
 */
@Immutable
internal class OplusShadowParams(
    val elevation: Dp,
    val colorAlpha: Float,
    val lightY: Dp,
    val lightZ: Dp,
    val lightRadius: Dp,
)

/** How far a shadow reaches past its caster above ([top]) and below ([bottom]). */
@Immutable
internal data class OplusShadowReach(val top: Dp, val bottom: Dp)

/**
 * A COUI shadow level with its [light] and [dark] (`values-night`) parameters.
 */
@Immutable
internal class OplusShadowLevel(val light: OplusShadowParams, val dark: OplusShadowParams = light) {
    fun params(isDark: Boolean): OplusShadowParams = if (isDark) dark else light

    /**
     * How far the shadow can reach past a caster up to 200dp across, in either scheme: the ambient
     * inset, or the spot blur plus its projection away from the light. A layer that renders the
     * caster offscreen grows by this much (`graphicsLayerWithOverflow`); the falloff is near 0 at
     * the outer edge.
     */
    fun layerOverflow(): Dp = max(reach(light).value, reach(dark).value).dp

    /**
     * How far the shadow reaches above and below a caster up to [casterHeight] tall, in either
     * scheme, at [density]: what a clipping parent must leave free for it.
     */
    fun verticalReach(density: Density, casterHeight: Dp = 200.dp): OplusShadowReach {
        var above = 0f
        var below = 0f
        for (p in arrayOf(light, dark)) {
            with(density) {
                val z = p.elevation.toPx()
                val lightZ = (if (p.lightZ > 0.dp) p.lightZ else OplusShadowShader.SystemLightZ).toPx()
                val radius = (if (p.lightRadius > 0.dp) p.lightRadius else OplusShadowShader.SystemLightRadius).toPx()
                val g = oplusShadowGeometry(casterHeight.toPx(), casterHeight.toPx(), 0f, z, p.lightY.toPx(), lightZ, radius)
                above = max(above, max(g.ambientInset, -g.spotTop))
                below = max(below, max(g.ambientInset, g.spotBottom - casterHeight.toPx()))
            }
        }
        return with(density) { OplusShadowReach(above.toDp(), below.toDp()) }
    }

    /**
     * How far the shadow visibly reaches past a [casterSize] square caster on its farthest side, in
     * either scheme, at [density]: past it neither the ambient nor the spot layer darkens a pixel by
     * half a step of 8-bit colour. The ambient layer of most levels never gets that dark.
     */
    fun visibleReach(density: Density, casterSize: Dp = 200.dp): Dp {
        var reach = 0f
        for (p in arrayOf(light, dark)) {
            with(density) {
                val size = casterSize.toPx()
                val lightZ = (if (p.lightZ > 0.dp) p.lightZ else OplusShadowShader.SystemLightZ).toPx()
                val radius = (if (p.lightRadius > 0.dp) p.lightRadius else OplusShadowShader.SystemLightRadius).toPx()
                val g = oplusShadowGeometry(size, size, 0f, p.elevation.toPx(), p.lightY.toPx(), lightZ, radius)
                val ambientAlpha = p.colorAlpha * OplusShadowShader.AMBIENT_ALPHA
                reach = max(reach, visibleOutset(g.ambientInset, g.ambientBlur, g.ambientUmbra, ambientAlpha))
                val spotOuter = max(max(-g.spotTop, g.spotBottom - size), max(-g.spotLeft, g.spotRight - size))
                reach = max(reach, visibleOutset(spotOuter, g.spotBlur, g.spotUmbra, p.colorAlpha))
            }
        }
        return with(density) { reach.toDp() }
    }

    private fun reach(p: OplusShadowParams): Dp {
        val z = p.elevation.value
        val lightZ = (if (p.lightZ > 0.dp) p.lightZ else OplusShadowShader.SystemLightZ).value
        val radius = (if (p.lightRadius > 0.dp) p.lightRadius else OplusShadowShader.SystemLightRadius).value
        val zRatio = (z / (lightZ - z)).coerceIn(0f, 0.95f)
        val ambientInset = min(z / 2f, 150f)
        val spotReach = radius * zRatio + zRatio * (kotlin.math.abs(p.lightY.value) + 200f)
        return max(ambientInset, spotReach).dp
    }

    companion object {
        private fun p(elevation: Int, color: Int, y: Int, z: Int, r: Int) = OplusShadowParams(elevation.dp, color / 255f, y.dp, z.dp, r.dp)

        /** `SHADOW_LV1` (0), level1. */
        val Level1 = OplusShadowLevel(p(50, 20, -600, 10000, 2000), p(40, 60, -1200, 10000, 2000))

        /** `SHADOW_LV2` (1), level2. */
        val Level2 = OplusShadowLevel(p(80, 10, -400, 10000, 2000), p(40, 50, -1200, 10000, 4000))

        /** `SHADOW_LV3_A` (5), level3a. */
        val Level3A = OplusShadowLevel(p(100, 34, -200, 10000, 2000), p(100, 68, -240, 10000, 2000))

        /** `SHADOW_LV3_B` / `SHADOW_LV3` (2), level3b. */
        val Level3B = OplusShadowLevel(p(350, 40, -160, 10000, 2000), p(350, 120, -160, 10000, 2000))

        /** `SHADOW_LV4` (3), level4. */
        val Level4 = OplusShadowLevel(p(180, 48, -200, 10000, 2000), p(36, 150, -1500, 10000, 12000))

        /** `SHADOW_LV5` (4), level5. */
        val Level5 = OplusShadowLevel(p(550, 46, -100, 10000, 2000), p(60, 140, -800, 10000, 16000))

        /** `SHADOW_CAUSTIC_UPPER` (6): z 0 keeps the system light. */
        val CausticUpper = OplusShadowLevel(p(16, 30, -160, 0, 800))

        /** `SHADOW_CAUSTIC_DOWN` (7). */
        val CausticDown = OplusShadowLevel(p(24, 45, -320, 0, 1600))

        /** `COUIFABShadowUtils` with the material: the caustic_fab resources. */
        val CausticFab = OplusShadowLevel(p(8, 30, -600, 0, 600))

        /**
         * `ShadowUtils.setElevationToFloatingActionButton`: coui_float_btn_shadow. Its colour is the
         * button's at `coui_shadow_color_float_btn` 86, which the caller passes as the shadow colour,
         * so the level itself is opaque.
         */
        val FloatButton = OplusShadowLevel(p(60, 255, -800, 10000, 2000))
    }
}

/**
 * The view shadow ColorOS 17 renders for a [OplusShadowLevel], ported from source:
 *
 * - libhwui `skiapipeline::tryDrawOverrideShadow` puts the light at the caster's horizontal centre
 *   and [OplusShadowParams.lightY] in the caster's own coordinates, keeps the system light z (500dp)
 *   and radius (800dp) for a level that leaves them 0, and calls `SkShadowUtils::DrawShadowClipped`;
 *   `OplusShadowClippingUtils` keeps the shadow off the caster.
 * - `EndReorderBarrierDrawable::computeShadowInfo` scales the ambient colour by the caster alpha
 *   and `ambient_shadow_alpha` 0.039 as a byte (9 / 255). The spot colour takes `spot_shadow_alpha`
 *   only without an override light: for a view with one (`isOverViewLight`, every COUI level) it
 *   is scaled by the caster alpha alone.
 * - Skia `SurfaceDrawContext::drawFastShadow`: the ambient rrect is the caster outset by
 *   `min(z / 2, 150)` and blurred over that times `1 + z / 128`; the spot rrect is the caster
 *   projected from the light (`GetSpotParams`: zRatio `clamp(z / (lightZ - z), 0, 0.95)`, scale
 *   `clamp(lightZ / (lightZ - z), 1, 1.95)`, offset `-zRatio * light`), outset by
 *   `lightRadius * zRatio` and blurred over twice that.
 * - `ShadowRRectOp`: coverage `exp(-4 (1 - x)^2) - 0.018`, x the depth inside the shadow rrect over
 *   the blur, capped at the umbra inset `max(cornerRadius, blur)` (at most half the rrect).
 */
internal object OplusShadowShader {

    /** `ambient_shadow_alpha` 0.039 as HWUI stores it, a byte: 9 / 255. */
    const val AMBIENT_ALPHA = 9f / 255f

    /** The system light z (`light_z`) a level with lightZ 0 keeps. */
    val SystemLightZ = 500.dp

    /** The system light radius (`light_radius`). */
    val SystemLightRadius = 800.dp

    val Source: String = """
        uniform float4 u_ambientRect;
        uniform float4 u_ambient;
        uniform float4 u_spotRect;
        uniform float4 u_spot;
        uniform float4 u_color;

        float rrectDepth(float2 p, float4 r, float radius) {
            float2 c = (r.xy + r.zw) * 0.5;
            float2 halfSize = (r.zw - r.xy) * 0.5;
            float2 q = abs(p - c) - halfSize + radius;
            float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
            return -d;
        }

        float falloff(float depth, float blur, float umbra) {
            if (depth <= 0.0 || blur <= 0.0) return 0.0;
            float x = clamp(min(depth, umbra) / blur, 0.0, 1.0);
            float d = 1.0 - x;
            return max(exp(-4.0 * d * d) - 0.018, 0.0);
        }

        half4 main(float2 p) {
            float a = u_ambient.w * falloff(rrectDepth(p, u_ambientRect, u_ambient.x), u_ambient.y, u_ambient.z);
            float s = u_spot.w * falloff(rrectDepth(p, u_spotRect, u_spot.x), u_spot.y, u_spot.z);
            float alpha = 1.0 - (1.0 - a) * (1.0 - s);
            return half4(u_color.rgb * alpha, alpha);
        }
    """.trimIndent()
}

/**
 * Draws the ColorOS view shadow of [level] (its [isDark] parameters) behind a [cornerRadius] rounded shape (a capsule when
 * larger than half the short side), outside the [shape]. [elevationScale] scales the elevation at
 * draw time (`setElevationToView(view, level, f)`, a chip tab's checked layer); [casterAlpha] is
 * the view alpha HWUI multiplies the colours by. The caster is the node's bounds less
 * [casterInsetX] / [casterInsetY] on each side (a tooltip body inside its arrow margin). Needs
 * runtime shaders; elsewhere draws nothing.
 */
@Suppress("ktlint:compose:modifier-composed-check")
internal fun Modifier.oplusShadow(
    level: OplusShadowLevel,
    shape: Shape,
    cornerRadius: Dp,
    isDark: Boolean,
    color: Color = Color.Black,
    elevationScale: () -> Float = { 1f },
    casterAlpha: () -> Float = { 1f },
    casterInsetX: Dp = 0.dp,
    casterInsetY: Dp = 0.dp,
): Modifier = composed {
    val shader = remember { if (isRuntimeShaderSupported()) RuntimeShader(OplusShadowShader.Source) else null }
    if (shader == null) return@composed this
    val currentElevationScale by rememberUpdatedState(elevationScale)
    val currentCasterAlpha by rememberUpdatedState(casterAlpha)
    val params = level.params(isDark)
    val colorAlpha = params.colorAlpha * color.alpha
    this.drawBehind {
        val z = params.elevation.toPx() * currentElevationScale()
        val alpha = currentCasterAlpha().coerceIn(0f, 1f)
        if (z <= 0f || alpha <= 0f) return@drawBehind
        val ix = casterInsetX.toPx()
        val iy = casterInsetY.toPx()
        val w = size.width - 2f * ix
        val h = size.height - 2f * iy
        if (w <= 0f || h <= 0f) return@drawBehind
        val g = oplusShadowGeometry(
            width = w,
            height = h,
            cornerRadius = cornerRadius.toPx(),
            elevation = z,
            lightY = params.lightY.toPx(),
            lightZ = if (params.lightZ > 0.dp) params.lightZ.toPx() else OplusShadowShader.SystemLightZ.toPx(),
            lightRadius = if (params.lightRadius > 0.dp) params.lightRadius.toPx() else OplusShadowShader.SystemLightRadius.toPx(),
        )
        // The caster's rect in this node: offset by the insets.
        val inset = g.ambientInset
        val spotLeft = g.spotLeft + ix
        val spotTop = g.spotTop + iy
        val spotRight = g.spotRight + ix
        val spotBottom = g.spotBottom + iy
        shader.setFloatUniform("u_ambientRect", ix - inset, iy - inset, ix + w + inset, iy + h + inset)
        shader.setFloatUniform("u_ambient", g.ambientRadius, g.ambientBlur, g.ambientUmbra, colorAlpha * OplusShadowShader.AMBIENT_ALPHA * alpha)
        shader.setFloatUniform("u_spotRect", spotLeft, spotTop, spotRight, spotBottom)
        shader.setFloatUniform("u_spot", g.spotRadius, g.spotBlur, g.spotUmbra, colorAlpha * alpha)
        shader.setFloatUniform("u_color", color.red, color.green, color.blue, 1f)

        val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
        val boundsLeft = min(ix - inset, spotLeft)
        val boundsTop = min(iy - inset, spotTop)
        val boundsRight = max(ix + w + inset, spotRight)
        val boundsBottom = max(iy + h + inset, spotBottom)
        clipPath(outline, clipOp = ClipOp.Difference) {
            drawRect(
                brush = shader.asBrush(),
                topLeft = Offset(boundsLeft, boundsTop),
                size = Size(boundsRight - boundsLeft, boundsBottom - boundsTop),
            )
        }
    }
}

/**
 * The geometry Skia's `SurfaceDrawContext::drawFastShadow` builds for a `width` x `height` caster
 * of [cornerRadius] at [elevation] under a light at ([width] / 2, [lightY], [lightZ]) of
 * [lightRadius], all in pixels and in the caster's coordinates.
 *
 * @property ambientInset The ambient rrect's outset, `min(z / 2, 150)`.
 * @property ambientRadius Its corner radius.
 * @property ambientBlur The depth over which it fades in, the outset times `1 + z / 128`.
 * @property ambientUmbra The depth past which it stops darkening (`ShadowRRectOp` umbra inset).
 * @property spotLeft The spot rrect, projected from the light and outset by the penumbra.
 * @property spotRadius Its corner radius.
 * @property spotBlur The depth over which it fades in, twice the penumbra.
 * @property spotUmbra The depth past which it stops darkening.
 */
@Immutable
internal data class OplusShadowGeometry(
    val ambientInset: Float,
    val ambientRadius: Float,
    val ambientBlur: Float,
    val ambientUmbra: Float,
    val spotLeft: Float,
    val spotTop: Float,
    val spotRight: Float,
    val spotBottom: Float,
    val spotRadius: Float,
    val spotBlur: Float,
    val spotUmbra: Float,
)

/** See [OplusShadowGeometry]. */
internal fun oplusShadowGeometry(
    width: Float,
    height: Float,
    cornerRadius: Float,
    elevation: Float,
    lightY: Float,
    lightZ: Float,
    lightRadius: Float,
): OplusShadowGeometry {
    val z = elevation
    val radius = min(cornerRadius, min(width, height) / 2f)
    // SkDrawShadowMetrics::AmbientBlurRadius / AmbientRecipAlpha.
    val inset = min(z * AMBIENT_HEIGHT_FACTOR * AMBIENT_GEOM_FACTOR, MAX_AMBIENT_RADIUS)
    val ambientBlur = inset * (1f + max(z * AMBIENT_HEIGHT_FACTOR, 0f))
    val ambientRadius = radius + inset
    val ambientUmbra = min(max(ambientRadius, ambientBlur), min(width, height) / 2f + inset)
    // SkDrawShadowMetrics::GetSpotParams, the light over the caster's centre.
    val zRatio = (z / (lightZ - z)).let { if (it.isFinite()) it.coerceIn(0f, 0.95f) else 0.95f }
    val scale = (lightZ / (lightZ - z)).let { if (it.isFinite()) it.coerceIn(1f, 1.95f) else 1.95f }
    val penumbra = lightRadius * zRatio
    val left = -zRatio * (width / 2f)
    val top = -zRatio * lightY
    val spotRadius = radius * scale + penumbra
    val spotBlur = 2f * penumbra
    val spotUmbra = min(max(spotRadius, spotBlur), min(width, height) * scale / 2f + penumbra)
    return OplusShadowGeometry(
        ambientInset = inset,
        ambientRadius = ambientRadius,
        ambientBlur = ambientBlur,
        ambientUmbra = ambientUmbra,
        spotLeft = left - penumbra,
        spotTop = top - penumbra,
        spotRight = left + width * scale + penumbra,
        spotBottom = top + height * scale + penumbra,
        spotRadius = spotRadius,
        spotBlur = spotBlur,
        spotUmbra = spotUmbra,
    )
}

/**
 * How far past the caster a shadow layer of [alpha] still darkens a pixel by [VISIBLE_ALPHA]: its
 * rrect reaches [outer] past the caster and fades in over [blur] (the `ShadowRRectOp` falloff),
 * capped at [umbra]. 0 when the layer never gets that dark.
 */
private fun visibleOutset(outer: Float, blur: Float, umbra: Float, alpha: Float): Float {
    if (outer <= 0f || blur <= 0f || alpha <= 0f) return 0f
    // alpha * (exp(-4 (1 - x)^2) - 0.018) = VISIBLE_ALPHA, solved for the depth x * blur.
    val target = VISIBLE_ALPHA / alpha + FALLOFF_BIAS
    if (target >= 1f) return 0f
    val depth = (1f - sqrt(-ln(target) / 4f)) * blur
    if (depth > umbra) return 0f
    return max(outer - depth, 0f)
}

/** Half a step of 8-bit colour, the faintest darkening that survives rounding. */
private const val VISIBLE_ALPHA = 0.5f / 255f

/** `ShadowRRectOp`'s falloff bias, `exp(-4 (1 - x)^2) - 0.018`. */
private const val FALLOFF_BIAS = 0.018f

// SkDrawShadowMetrics.
private const val AMBIENT_HEIGHT_FACTOR = 1f / 128f
private const val AMBIENT_GEOM_FACTOR = 64f
private const val MAX_AMBIENT_RADIUS = 300f * AMBIENT_HEIGHT_FACTOR * AMBIENT_GEOM_FACTOR
