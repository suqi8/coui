// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.blur

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.traverseAncestors
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.blur.internal.recordLayer
import io.github.suqi8.coui.kmp.blur.internal.runtimeShaderEffect
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * The geometry, shaping, and luminance-damping parameters of a ColorOS 17 caustic light
 * (`OplusCausticShadowEffect`) drawn by [couiCausticShadow].
 *
 * @param left Left layout offset of the caustic field relative to the control.
 * @param top Top layout offset of the caustic field relative to the control.
 * @param right Right layout offset of the caustic field relative to the control.
 * @param bottom Bottom layout offset of the caustic field relative to the control.
 * @param sdfWidth Distance over which the caustic field fades from its inner rect to its edge.
 * @param factor0 Shaping exponent (`factor0`).
 * @param factor1 Shaping blend weight (`factor1`).
 * @param speed Vertical bottom-weighting exponent (`speed`).
 * @param luminanceThreshold Backdrop luminance above which damping begins.
 * @param luminanceIntensity Strength of the light-background damping.
 * @param shadowAttenuation Transmittance of the view's drop shadow directly under the caustic band,
 *   applied to the sampled backdrop before luminance damping.
 */
@Immutable
data class CausticShadowStyle(
    val left: Dp = 0.dp,
    val top: Dp = 0.dp,
    val right: Dp = 0.dp,
    val bottom: Dp,
    val sdfWidth: Dp,
    val factor0: Float = 0.6f,
    val factor1: Float = 0.6f,
    val speed: Float = 18f,
    val luminanceThreshold: Float = 0.45f,
    val luminanceIntensity: Float = 0.6f,
    val shadowAttenuation: Float = 1f,
)

/**
 * Draws a ColorOS 17 caustic light behind this node while sampling [backdrop] per pixel for
 * luminance damping, matching libhwui's `OplusCausticShadowEffect`: dark or saturated regions
 * behind the bar receive full caustic glow while bright areas damp smoothly by `(1 - gray)^2`.
 *
 * Only the additive caustic contribution is composited onto the canvas (`BlendMode.Plus`), so the
 * page and any outer drop shadow already drawn beneath the node remain untouched. Where [backdrop]
 * is transparent or not yet recorded, [fallbackLuminance] is used instead.
 *
 * @param backdrop The [Backdrop] recording the page content behind this node.
 * @param style The geometry, shaping, and luminance-damping parameters.
 * @param color The caustic tint and base alpha.
 * @param cornerRadius The caster's corner radius.
 * @param fallbackLuminance The already-attenuated luminance used where the backdrop has no alpha.
 * @param oval Whether the caustic silhouette is an oval rather than a rounded rectangle.
 * @param alphaScale Dynamic alpha multiplier read at draw time.
 * @param enabled Whether the caustic light is drawn.
 */
fun Modifier.couiCausticShadow(
    backdrop: Backdrop,
    style: CausticShadowStyle,
    color: Color,
    cornerRadius: Dp,
    fallbackLuminance: Float,
    oval: Boolean = false,
    alphaScale: () -> Float = { 1f },
    enabled: Boolean = true,
): Modifier {
    if (!enabled || !isRuntimeShaderSupported()) return this
    return this then CausticShadowElement(
        backdrop = backdrop,
        style = style,
        color = color,
        cornerRadius = cornerRadius,
        fallbackLuminance = fallbackLuminance,
        oval = oval,
        alphaScale = alphaScale,
    )
}

private class CausticShadowElement(
    val backdrop: Backdrop,
    val style: CausticShadowStyle,
    val color: Color,
    val cornerRadius: Dp,
    val fallbackLuminance: Float,
    val oval: Boolean,
    val alphaScale: () -> Float,
) : ModifierNodeElement<CausticShadowNode>() {

    override fun create(): CausticShadowNode = CausticShadowNode(
        backdrop = backdrop,
        style = style,
        color = color,
        cornerRadius = cornerRadius,
        fallbackLuminance = fallbackLuminance,
        oval = oval,
        alphaScale = alphaScale,
    )

    override fun update(node: CausticShadowNode) {
        val backdropChanged = node.backdrop != backdrop
        node.backdrop = backdrop
        node.style = style
        node.color = color
        node.cornerRadius = cornerRadius
        node.fallbackLuminance = fallbackLuminance
        node.oval = oval
        node.alphaScale = alphaScale
        if (backdropChanged) node.invalidateBackdropAncestors()
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "couiCausticShadow"
        properties["backdrop"] = backdrop
        properties["style"] = style
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CausticShadowElement) return false
        return backdrop == other.backdrop &&
            style == other.style &&
            color == other.color &&
            cornerRadius == other.cornerRadius &&
            fallbackLuminance == other.fallbackLuminance &&
            oval == other.oval &&
            alphaScale == other.alphaScale
    }

    override fun hashCode(): Int {
        var result = backdrop.hashCode()
        result = 31 * result + style.hashCode()
        result = 31 * result + color.hashCode()
        result = 31 * result + cornerRadius.hashCode()
        result = 31 * result + fallbackLuminance.hashCode()
        result = 31 * result + oval.hashCode()
        result = 31 * result + alphaScale.hashCode()
        return result
    }
}

private class CausticShadowNode(
    var backdrop: Backdrop,
    var style: CausticShadowStyle,
    var color: Color,
    var cornerRadius: Dp,
    var fallbackLuminance: Float,
    var oval: Boolean,
    var alphaScale: () -> Float,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode,
    BackdropCaptureObserver {

    private var backdropAncestorsDirty = true
    private var backdropAncestors: MutableList<GraphicsLayer>? = null
    private var drawVersion by mutableIntStateOf(0)
    private var layoutCoordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
    private var runtimeShaderCache: RuntimeShaderCache = RuntimeShaderCacheImpl()
    private var causticLayer: GraphicsLayer? = null

    private var cachedEffect: RenderEffect? = null
    private var cachedW = Float.NaN
    private var cachedH = Float.NaN
    private var cachedCorner = Float.NaN
    private var cachedL = Float.NaN
    private var cachedT = Float.NaN
    private var cachedR = Float.NaN
    private var cachedB = Float.NaN
    private var cachedSdf = Float.NaN
    private var cachedOriginX = Float.NaN
    private var cachedOriginY = Float.NaN
    private var cachedFactor0 = Float.NaN
    private var cachedFactor1 = Float.NaN
    private var cachedSpeed = Float.NaN
    private var cachedRed = Float.NaN
    private var cachedGreen = Float.NaN
    private var cachedBlue = Float.NaN
    private var cachedAlpha = Float.NaN
    private var cachedThreshold = Float.NaN
    private var cachedIntensity = Float.NaN
    private var cachedAttenuation = Float.NaN
    private var cachedFallbackLum = Float.NaN
    private var cachedOval = false

    override fun onAttach() {
        runtimeShaderCache = currentValueOf(LocalRuntimeShaderCache)
        backdropAncestorsDirty = true
    }

    override fun onDetach() {
        causticLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        causticLayer = null
        cachedEffect = null
        backdropAncestors = null
        backdropAncestorsDirty = true
    }

    override fun invalidateBackdropAncestors() {
        backdropAncestorsDirty = true
        if (isAttached) drawVersion++
    }

    private fun isCapturedByAncestor(source: LayerBackdrop): Boolean {
        if (backdropAncestorsDirty) {
            backdropAncestorsDirty = false
            backdropAncestors?.clear()
            traverseAncestors(LayerBackdropNode.Key) { ancestor ->
                val captures = backdropAncestors ?: ArrayList<GraphicsLayer>().also { backdropAncestors = it }
                captures.add((ancestor as LayerBackdropNode).graphicsLayer)
                true
            }
        }
        val captures = backdropAncestors ?: return false
        for (index in captures.indices) {
            if (captures[index] === source.graphicsLayer) return true
        }
        return false
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) {
            layoutCoordinates = if (backdrop.isCoordinatesDependent) coordinates else null
        }
    }

    override fun ContentDrawScope.draw() {
        @Suppress("UNUSED_EXPRESSION")
        drawVersion
        val scale = alphaScale().coerceIn(0f, 1f)
        val srgb = color.convert(ColorSpaces.Srgb)
        val effectiveAlpha = srgb.alpha * scale
        if (effectiveAlpha <= 0.001f || size.width <= 0f || size.height <= 0f) {
            drawContent()
            return
        }
        val layerBackdrop = backdrop as? LayerBackdrop
        if (layerBackdrop != null && layerBackdrop.shouldSkipSampling(isCapturedByAncestor(layerBackdrop))) {
            drawContent()
            return
        }

        val l = style.left.toPx()
        val t = style.top.toPx()
        val r = style.right.toPx()
        val b = style.bottom.toPx()
        val leftPx = floor(l).toInt()
        val topPx = floor(t).toInt()
        val rightPx = ceil(size.width + r).toInt()
        val bottomPx = ceil(size.height + b).toInt()
        val cw = rightPx - leftPx
        val ch = bottomPx - topPx
        if (cw <= 0 || ch <= 0) {
            drawContent()
            return
        }

        val cornerPx = min(cornerRadius.toPx(), min(size.width, size.height) / 2f)
        val sdfPx = style.sdfWidth.toPx()
        val originX = leftPx.toFloat()
        val originY = topPx.toFloat()
        val effect = obtainCausticEffect(
            w = size.width,
            h = size.height,
            corner = cornerPx,
            l = l,
            t = t,
            r = r,
            b = b,
            sdf = sdfPx,
            originX = originX,
            originY = originY,
            red = srgb.red,
            green = srgb.green,
            blue = srgb.blue,
            alpha = effectiveAlpha,
        )

        val layer = causticLayer ?: requireGraphicsContext().createGraphicsLayer().also { causticLayer = it }
        recordLayer(layer, size = IntSize(cw, ch)) {
            translate(-originX, -originY) {
                with(backdrop) {
                    drawBackdrop(
                        density = this@draw,
                        coordinates = layoutCoordinates,
                        layerBlock = null,
                        downscaleFactor = 1,
                    )
                }
            }
        }
        layer.renderEffect = effect
        layer.blendMode = BlendMode.Plus
        layer.topLeft = IntOffset(leftPx, topPx)
        drawLayer(layer)
        drawContent()
    }

    private fun obtainCausticEffect(
        w: Float,
        h: Float,
        corner: Float,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        sdf: Float,
        originX: Float,
        originY: Float,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float,
    ): RenderEffect {
        val current = cachedEffect
        if (current != null &&
            cachedW == w &&
            cachedH == h &&
            cachedCorner == corner &&
            cachedL == l &&
            cachedT == t &&
            cachedR == r &&
            cachedB == b &&
            cachedSdf == sdf &&
            cachedOriginX == originX &&
            cachedOriginY == originY &&
            cachedFactor0 == style.factor0 &&
            cachedFactor1 == style.factor1 &&
            cachedSpeed == style.speed &&
            cachedRed == red &&
            cachedGreen == green &&
            cachedBlue == blue &&
            cachedAlpha == alpha &&
            cachedThreshold == style.luminanceThreshold &&
            cachedIntensity == style.luminanceIntensity &&
            cachedAttenuation == style.shadowAttenuation &&
            cachedFallbackLum == fallbackLuminance &&
            cachedOval == oval
        ) {
            return current
        }

        val shader = runtimeShaderCache.obtainRuntimeShader("CausticShadowBackdrop", CAUSTIC_SHADOW_BACKDROP_SHADER)
        shader.setFloatUniform("u_rect", 0f, 0f, w, h)
        shader.setFloatUniform("u_corner", corner)
        shader.setFloatUniform("u_layout", l, t, r, b)
        shader.setFloatUniform("u_sdf", sdf)
        shader.setFloatUniform("u_origin", originX, originY)
        shader.setFloatUniform("u_factors", style.factor0, style.factor1, style.speed)
        shader.setFloatUniform("u_color", red, green, blue, alpha)
        shader.setFloatUniform("u_lumParams", style.luminanceThreshold, style.luminanceIntensity, style.shadowAttenuation, fallbackLuminance)
        shader.setFloatUniform("u_oval", if (oval) 1f else 0f)
        return runtimeShaderEffect(shader, "child").also {
            cachedEffect = it
            cachedW = w
            cachedH = h
            cachedCorner = corner
            cachedL = l
            cachedT = t
            cachedR = r
            cachedB = b
            cachedSdf = sdf
            cachedOriginX = originX
            cachedOriginY = originY
            cachedFactor0 = style.factor0
            cachedFactor1 = style.factor1
            cachedSpeed = style.speed
            cachedRed = red
            cachedGreen = green
            cachedBlue = blue
            cachedAlpha = alpha
            cachedThreshold = style.luminanceThreshold
            cachedIntensity = style.luminanceIntensity
            cachedAttenuation = style.shadowAttenuation
            cachedFallbackLum = fallbackLuminance
            cachedOval = oval
        }
    }
}

private const val CAUSTIC_SHADOW_BACKDROP_SHADER = """
uniform shader child;
uniform float4 u_rect;
uniform float u_corner;
uniform float4 u_layout;
uniform float u_sdf;
uniform float2 u_origin;
uniform float3 u_factors;
uniform float4 u_color;
uniform float4 u_lumParams;
uniform float u_oval;

float RBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float Oval(float2 p, float2 b) {
    float k0 = length(p / b);
    float k1 = length(p / (b * b));
    return k0 * (k0 - 1.0) / k1;
}

half4 main(float2 coord) {
    float2 pos = coord + u_origin;
    float2 halfRecSize = u_rect.zw * 0.5;
    float2 recCenter = u_rect.xy + halfRecSize;
    float2 opticsOffset = float2(u_layout.x + u_layout.z, u_layout.y + u_layout.w) * 0.5;
    float2 posOptics = pos - recCenter - opticsOffset;
    float2 halfSizeOptics = halfRecSize + float2(u_layout.z - u_layout.x, u_layout.w - u_layout.y) * 0.5;
    float sdf = min(u_sdf, min(halfRecSize.x, halfRecSize.y));
    if (sdf <= 0.0 || any(greaterThan(abs(posOptics), halfSizeOptics))) {
        return half4(0.0);
    }
    float2 inner = max(halfSizeOptics - sdf, float2(0.0));
    float corner = min(u_corner, min(inner.x, inner.y));
    float opticsSdf = u_oval > 0.5 ? Oval(posOptics, inner) : RBox(posOptics, inner, corner);
    float value = 1.0 - smoothstep(0.0, sdf, opticsSdf);
    value *= pow(smoothstep(-inner.y - sdf, inner.y + sdf, posOptics.y), u_factors.z);
    if (u_factors.y > 0.001) {
        value = pow(value, u_factors.x) * u_factors.y + (1.0 - u_factors.y) * value;
    }
    half4 base = child.eval(coord);
    float lum = base.a > 0.001
        ? dot(float3(0.2126, 0.7152, 0.0722), float3(base.rgb) / float(base.a)) * u_lumParams.z
        : u_lumParams.w;
    float gray = clamp((lum - u_lumParams.x) * u_lumParams.y, 0.0, 1.0);
    float a = u_color.a * value * (1.0 - gray) * (1.0 - gray);
    return half4(u_color.rgb * a, a);
}
"""
