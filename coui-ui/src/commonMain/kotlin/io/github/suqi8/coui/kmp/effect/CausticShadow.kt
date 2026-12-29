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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.shader.RuntimeShader
import io.github.suqi8.coui.kmp.shader.asBrush
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported
import kotlin.math.min

/**
 * The ColorOS 17 caustic shadow: the light a glass control throws onto the page just under its
 * bottom edge, drawn behind the control and added to the page.
 *
 * Ported from libhwui's `OplusCausticShadowEffect` (the GLSL its `emitCode` assembles): the shape,
 * grown by [CausticShadowSpec.left] / top / right / bottom, fades over [CausticShadowSpec.sdfWidth]
 * from its inner rect to its edge, is weighted towards the bottom by
 * `pow(smoothstep(h, -h, -y), speed)`, shaped by `pow(v, factor0) * factor1 + (1 - factor1) * v`,
 * damped on light pages by `(1 - gray)^2` with `gray = clamp((lum - threshold) * intensity)`, and
 * added (`performBlend`: `base.rgb + color.rgb * color.a`).
 */
internal object CausticShadowShader {

    val Source: String = """
        uniform float4 u_rect;
        uniform float u_corner;
        uniform float4 u_layout;
        uniform float u_sdf;
        uniform float3 u_factors;
        uniform float4 u_color;
        uniform float u_oval;

        float RBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return min(max(q.x, q.y), 0.) + length(max(q, 0.)) - r;
        }

        float Oval(float2 p, float2 b) {
            float k0 = length(p / b);
            float k1 = length(p / (b * b));
            return k0 * (k0 - 1.0) / k1;
        }

        half4 main(float2 pos) {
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
            float a = u_color.a * value;
            return half4(u_color.rgb * a, a);
        }
    """.trimIndent()
}

/**
 * The geometry and shaping of a caustic shadow: COUI `coui_caustic_layout_*` and the
 * `setOutlineCausticShadowParams` factors (defaults 0.6 / 0.6 / 18).
 */
@Immutable
internal data class CausticShadowSpec(
    val left: Dp = 0.dp,
    val top: Dp = 0.dp,
    val right: Dp = 0.dp,
    val bottom: Dp,
    val sdfWidth: Dp,
    val factor0: Float = 0.6f,
    val factor1: Float = 0.6f,
    val speed: Float = 18f,
) {
    companion object {
        /** `coui_caustic_layout_*_level1` (ChipTab). */
        val Level1 = CausticShadowSpec(bottom = 4.3f.dp, sdfWidth = 9.23f.dp)

        /** `coui_caustic_layout_*_level2` (top-bar buttons, search bar). */
        val Level2 = CausticShadowSpec(bottom = 4.9f.dp, sdfWidth = 9.23f.dp)

        /** `coui_caustic_layout_*_level3` (floating toolbar, COUIButton). */
        val Level3 = CausticShadowSpec(bottom = 4.9f.dp, sdfWidth = 10.4f.dp)

        /** `coui_caustic_layout_*_level4` (floating navigation bar). */
        val Level4 = CausticShadowSpec(bottom = 4.9f.dp, sdfWidth = 10.4f.dp)

        /** `coui_caustic_layout_*_level5` (floating accessory navigation bar). */
        val Level5 = CausticShadowSpec(bottom = 11.2f.dp, sdfWidth = 20.dp)

        /**
         * `coui_caustic_layout_*_level6` with `COUIFABShadowUtils`' factors (0.3, 0.2) and
         * `FAB_SPEED` 1.4 (floating action button).
         */
        val Level6Fab = CausticShadowSpec(
            left = 4.dp,
            right = (-4).dp,
            bottom = 11.2f.dp,
            sdfWidth = 14.dp,
            factor0 = 0.3f,
            factor1 = 0.2f,
            speed = 1.4f,
        )
    }
}

/** The sRGB luminance the native shader damps the light with (`dot(0.2126, 0.7152, 0.0722)`). */
internal fun causticLuminance(color: Color): Float = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue

/** `coui_caustic_color_1`: light `#2EFFFFFF`, dark `#33FFFFFF`. */
internal fun causticColor1(isDark: Boolean): Color = if (isDark) Color(0x33FFFFFF) else Color(0x2EFFFFFF)

/** `coui_caustic_color_2`: `#42FFFFFF` (no night override). */
internal val CausticColor2 = Color(0x42FFFFFF)

/** `coui_caustic_color_3`: light `#CCFFFFFF`, dark `#33FFFFFF` (ChipTab). */
internal fun causticColor3(isDark: Boolean): Color = if (isDark) Color(0x33FFFFFF) else Color(0xCCFFFFFF)

/**
 * `COUICausticShadowEffect.convertCausticShadowColor`: [color] rescaled to a Rec.601 luma of 80/255
 * (black becomes `#828282`, white `#0B0B0B`), at [alpha]. A coloured control throws light of its
 * own hue.
 */
internal fun convertCausticShadowColor(color: Color, alpha: Float): Color {
    val r = color.red * 255f
    val g = color.green * 255f
    val b = color.blue * 255f
    val luma = 0.299f * r + 0.587f * g + 0.114f * b
    return when (luma) {
        0f -> Color(0x82 / 255f, 0x82 / 255f, 0x82 / 255f, alpha)

        255f -> Color(0x0B / 255f, 0x0B / 255f, 0x0B / 255f, alpha)

        else -> Color(
            red = (r * 80f / luma).coerceIn(0f, 255f).toInt() / 255f,
            green = (g * 80f / luma).coerceIn(0f, 255f).toInt() / 255f,
            blue = (b * 80f / luma).coerceIn(0f, 255f).toInt() / 255f,
            alpha = alpha,
        )
    }
}

/**
 * Transmittance of `OplusShadowLevel.CausticDown` right below a floating bar (`dy = 0.3..3dp`).
 * libhwui renders the drop shadow before `OplusCausticShadowEffect` reads the framebuffer, so the
 * caustic damping sees the already-shadowed surface rather than raw page brightness.
 */
internal const val CAUSTIC_DOWN_SHADOW_ATTENUATION = 0.904f

/**
 * Transmittance of `OplusShadowLevel.CausticFab` right below a 56dp FAB (`dy = 0.5..3dp`).
 * Matches libhwui reading the already-shadowed framebuffer in `OplusCausticShadowEffect`.
 */
internal const val CAUSTIC_FAB_SHADOW_ATTENUATION = 0.885f

/**
 * Draws the caustic shadow of a [cornerRadius] rounded shape (an oval when [oval]) behind the
 * content, over a page of [pageLuminance], its alpha scaled by [alphaScale] at draw time (ChipTab
 * fades it in with the checked layer). When [LocalMaterialBackdrop] provides a backdrop-sampling
 * caustic implementation, delegates to it for per-pixel luminance damping; otherwise falls back to
 * uniform damping using [pageLuminance] * [shadowAttenuation]. Needs runtime shaders; elsewhere it
 * draws nothing.
 */
@Suppress("ktlint:compose:modifier-composed-check")
internal fun Modifier.causticShadow(
    spec: CausticShadowSpec,
    color: Color,
    cornerRadius: Dp,
    pageLuminance: Float,
    oval: Boolean = false,
    luminanceThreshold: Float = 0.45f,
    luminanceIntensity: Float = 0.6f,
    shadowAttenuation: Float = 1f,
    alphaScale: () -> Float = { 1f },
): Modifier = composed {
    if (!isRuntimeShaderSupported()) return@composed this
    val effectiveLuminance = (pageLuminance * shadowAttenuation).coerceIn(0f, 1f)
    val backdropProvider = LocalMaterialBackdrop.current
    if (backdropProvider != null) {
        val materialSpec = remember(spec, luminanceThreshold, luminanceIntensity, shadowAttenuation) {
            MaterialCausticSpec(
                left = spec.left,
                top = spec.top,
                right = spec.right,
                bottom = spec.bottom,
                sdfWidth = spec.sdfWidth,
                factor0 = spec.factor0,
                factor1 = spec.factor1,
                speed = spec.speed,
                luminanceThreshold = luminanceThreshold,
                luminanceIntensity = luminanceIntensity,
                shadowAttenuation = shadowAttenuation,
            )
        }
        val backdropCaustic = backdropProvider.causticShadow(
            spec = materialSpec,
            color = color,
            cornerRadius = cornerRadius,
            fallbackLuminance = effectiveLuminance,
            oval = oval,
            alphaScale = alphaScale,
        )
        if (backdropCaustic != null) return@composed this.then(backdropCaustic)
    }
    val shader = remember { RuntimeShader(CausticShadowShader.Source) }
    // The native shader damps the light by the gray of the page it falls on.
    val gray = ((effectiveLuminance - luminanceThreshold) * luminanceIntensity).coerceIn(0f, 1f)
    val alpha = color.alpha * (1f - gray) * (1f - gray)
    val currentAlphaScale by rememberUpdatedState(alphaScale)
    this.drawBehind {
        val a = alpha * currentAlphaScale()
        if (a <= 0.001f) return@drawBehind
        val l = spec.left.toPx()
        val t = spec.top.toPx()
        val r = spec.right.toPx()
        val b = spec.bottom.toPx()
        shader.setFloatUniform("u_rect", 0f, 0f, size.width, size.height)
        shader.setFloatUniform("u_corner", min(cornerRadius.toPx(), min(size.width, size.height) / 2f))
        shader.setFloatUniform("u_layout", l, t, r, b)
        shader.setFloatUniform("u_sdf", spec.sdfWidth.toPx())
        shader.setFloatUniform("u_factors", spec.factor0, spec.factor1, spec.speed)
        shader.setFloatUniform("u_color", color.red, color.green, color.blue, a)
        shader.setFloatUniform("u_oval", if (oval) 1f else 0f)
        drawRect(
            brush = shader.asBrush(),
            topLeft = Offset(l, t),
            size = Size(size.width + r - l, size.height + b - t),
            blendMode = BlendMode.Plus,
        )
    }
}
