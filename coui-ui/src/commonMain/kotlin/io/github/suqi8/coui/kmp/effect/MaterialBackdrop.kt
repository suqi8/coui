// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * A COUI 17 view backdrop blur, the parameters `COUIMaterialBlurEffect.setViewBlurEffect(view,
 * radius, c1, m1, c2, m2)` hands the Oplus framework: the content behind the view is blurred by
 * [blurRadiusPx], then [layer1] and [layer2] are blended over it in order with Android
 * `BlendModeColorFilter` semantics (the constant colour is the source, the blurred backdrop the
 * destination).
 *
 * @param blurRadiusPx The blur radius in raw pixels, as COUI passes it (no dp conversion). The
 *   framework turns it into a Gaussian sigma of `0.57735 * r + 0.5` (HWUI
 *   `Blur::convertRadiusToSigma`).
 * @param layer1 The first colour blended over the blurred backdrop.
 * @param mode1 How [layer1] is blended.
 * @param layer2 The second colour, blended over the result of [layer1].
 * @param mode2 How [layer2] is blended.
 */
@Immutable
data class MaterialBackdropSpec(
    val blurRadiusPx: Float,
    val layer1: Color,
    val mode1: BlendMode,
    val layer2: Color,
    val mode2: BlendMode,
)

/**
 * The colour this spec gives over a backdrop of the single colour [base]: a blur leaves a flat
 * colour unchanged, so only the two layers apply, each mixed in by its alpha with Android
 * `BlendModeColorFilter` semantics. Components use it when the material is on but no backdrop is
 * provided: on a plain page the COUI 17 material looks exactly like this.
 */
internal fun MaterialBackdropSpec.flatten(base: Color): Color {
    val opaque = base.copy(alpha = 1f)
    return applyLayer(applyLayer(opaque, layer1, mode1), layer2, mode2)
}

private fun applyLayer(dst: Color, src: Color, mode: BlendMode): Color {
    val a = src.alpha
    if (a <= 0f) return dst
    val d = floatArrayOf(dst.red, dst.green, dst.blue)
    val s = floatArrayOf(src.red, src.green, src.blue)
    val blended = when (mode) {
        BlendMode.ColorDodge -> FloatArray(3) { i ->
            when {
                d[i] <= 0f -> 0f
                s[i] >= 1f -> 1f
                else -> (d[i] / (1f - s[i])).coerceAtMost(1f)
            }
        }

        BlendMode.Overlay -> FloatArray(3) { i -> if (d[i] <= 0.5f) 2f * d[i] * s[i] else 1f - 2f * (1f - d[i]) * (1f - s[i]) }

        BlendMode.Luminosity -> setLuminosity(d, luminosity(s))

        BlendMode.Color -> setLuminosity(s, luminosity(d))

        else -> s
    }
    return Color(
        red = d[0] + (blended[0] - d[0]) * a,
        green = d[1] + (blended[1] - d[1]) * a,
        blue = d[2] + (blended[2] - d[2]) * a,
    )
}

private fun luminosity(c: FloatArray): Float = 0.3f * c[0] + 0.59f * c[1] + 0.11f * c[2]

/** The W3C compositing SetLum with ClipColor. */
private fun setLuminosity(c: FloatArray, lum: Float): FloatArray {
    val delta = lum - luminosity(c)
    val r = FloatArray(3) { c[it] + delta }
    val l = luminosity(r)
    val n = minOf(r[0], r[1], r[2])
    val x = maxOf(r[0], r[1], r[2])
    for (i in 0..2) {
        if (n < 0f) r[i] = l + (r[i] - l) * l / (l - n)
        if (x > 1f) r[i] = l + (r[i] - l) * (1f - l) / (x - l)
    }
    return r
}

/**
 * Draws a [MaterialBackdropSpec] behind a component, the COUI 17 view backdrop blur
 * (`OplusViewBackgroundRenderEffect`). coui-ui has no backdrop capture of its own, so an app that
 * records its content (for example with coui-blur `layerBackdrop` + `couiViewBlur`) provides one
 * through [LocalMaterialBackdrop].
 *
 * The backdrop a provider samples must not contain the component that draws it: a component inside
 * the recorded content would sample itself. Provide it around content that sits on top of the
 * recorded layer (a sibling), not inside it.
 */
@Stable
fun interface MaterialBackdropProvider {
    /**
     * Returns a modifier that paints [spec] behind the modified element, clipped to [shape], or
     * [Modifier] when the backdrop cannot be drawn.
     *
     * @param spec The blur radius and colour layers.
     * @param shape The outline the backdrop is clipped to, the component's own shape.
     */
    fun materialBackdrop(spec: MaterialBackdropSpec, shape: Shape): Modifier

    /**
     * Like [materialBackdrop], for a spec that animates (a chip cross-fading between its unselected
     * and selected materials): [spec] is read while drawing, so the backdrop follows it frame by
     * frame without recomposing the component or rebuilding the modifier. The default reads it in
     * composition and delegates to [materialBackdrop]; a provider that can read it at draw time
     * should override this.
     *
     * @param spec Returns the current blur radius and colour layers.
     * @param shape The outline the backdrop is clipped to, the component's own shape.
     */
    fun animatedMaterialBackdrop(spec: () -> MaterialBackdropSpec, shape: Shape): Modifier = Modifier.composed {
        materialBackdrop(spec(), shape)
    }

    /**
     * Returns a modifier that draws the COUI 17 caustic light behind the modified element while
     * sampling the recorded backdrop per pixel for luminance damping (matching libhwui's
     * `OplusCausticShadowEffect`), or `null` to fall back to uniform page-luminance damping.
     *
     * @param spec The geometry, shaping, and luminance-damping parameters.
     * @param color The caustic tint and base alpha.
     * @param cornerRadius The caster's corner radius.
     * @param fallbackLuminance The already-attenuated luminance used where the backdrop is unrecorded.
     * @param oval Whether the caustic silhouette is an oval rather than a rounded rectangle.
     * @param alphaScale Dynamic alpha multiplier read at draw time.
     */
    fun causticShadow(
        spec: MaterialCausticSpec,
        color: Color,
        cornerRadius: Dp,
        fallbackLuminance: Float,
        oval: Boolean = false,
        alphaScale: () -> Float = { 1f },
    ): Modifier? = null
}

/**
 * The parameters of a ColorOS 17 caustic light (`OplusCausticShadowEffect`), passed to
 * [MaterialBackdropProvider.causticShadow] so a backdrop provider can damp the light per pixel
 * against the recorded page content behind the control.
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
 *   applied to the sampled backdrop before luminance damping because libhwui reads the already-shadowed
 *   framebuffer.
 */
@Immutable
data class MaterialCausticSpec(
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
 * The [MaterialBackdropProvider] components such as [io.github.suqi8.coui.kmp.basic.Button] use for
 * their COUI 17 backdrop blur. Null (the default) means no backdrop is available, and the
 * components keep their opaque fill, which is COUI's own non-blur fallback.
 *
 * The coui-ui overlays (dialogs, bottom sheets, popups) provide null for their content: a button
 * on a panel would otherwise sample the page behind the panel. COUI's own dialog buttons never
 * use the backdrop either (`drawableMaterialEffect`).
 */
val LocalMaterialBackdrop = staticCompositionLocalOf<MaterialBackdropProvider?> { null }

/**
 * The opaque colour right behind the content. Materials with no backdrop to blur
 * ([LocalMaterialBackdrop] is null) flatten their layers over it instead, as
 * [io.github.suqi8.coui.kmp.basic.ChipTab] does on a plain page.
 *
 * [io.github.suqi8.coui.kmp.basic.Scaffold] provides its `containerColor` and
 * [io.github.suqi8.coui.kmp.basic.Card] its fill, when they are opaque. [Color.Unspecified], the
 * default, stands for `COUITheme.colorScheme.background`. Provide it yourself for content drawn on
 * a surface of your own.
 */
val LocalMaterialPageColor = compositionLocalOf { Color.Unspecified }

/**
 * How [MaterialBlurSpec.blendColor] is blended over the blurred backdrop: the `OplusBlurParam`
 * material blend modes a COUI 17 window background blur hands the renderer. Mirrors coui-blur's
 * `MaterialBlendMode`.
 */
enum class MaterialBlurBlendMode {
    /** `BLUR_BLEND_MODE_OVERLAY` (2). */
    Overlay,

    /** `BLUR_BLEND_MODE_COLORDODGE` (3). */
    ColorDodge,

    /** `BLUR_BLEND_MODE_GLOW_OVERLAY` (4): a luminosity mix, then the overlay blend. */
    GlowOverlay,

    /** `BLUR_BLEND_MODE_GLOW_COLORDODGE` (5): a luminosity mix, then the color dodge blend. */
    GlowColorDodge,
}

/**
 * A COUI 17 material (window background) blur: `OplusBlurParam.setMaterialParams(mode, blendColor,
 * mixColor)` plus a blur radius. Mirrors coui-blur's `MaterialBlurStyle`, which an app maps it to.
 *
 * @param blurRadiusPx The blur radius in raw pixels, as COUI passes it.
 * @param mixColor The color mixed over the blurred backdrop first, weighted by its alpha.
 * @param blendColor The color then blended with [blendMode], weighted by its alpha.
 * @param blendMode How [blendColor] is blended.
 */
@Immutable
data class MaterialBlurSpec(
    val blurRadiusPx: Float,
    val mixColor: Color,
    val blendColor: Color,
    val blendMode: MaterialBlurBlendMode,
)

/**
 * Paints a [MaterialBlurSpec] behind a surface, the COUI 17 material blur of the popup menus.
 * coui-ui has no backdrop capture of its own; an app that records its content (for example with
 * coui-blur `layerBackdrop` + `couiMaterialBlur`) provides one through [LocalPopupMaterialBlur].
 */
@Stable
fun interface MaterialBlurProvider {
    /**
     * Returns a modifier that paints [spec] behind the modified element, clipped to [shape], or
     * `null` when the blur cannot be drawn (no runtime shaders, blur turned off): the surface then
     * keeps its opaque fill, COUI's non-blur fallback.
     *
     * @param spec The blur radius and colour layers.
     * @param shape The outline the blur is clipped to.
     */
    fun materialBlur(spec: MaterialBlurSpec, shape: Shape): Modifier?
}

/**
 * The [MaterialBlurProvider] the list popups, cascading menus and dropdown popups blur by default,
 * as ColorOS 17 shows its menus. Null (the default) leaves every popup on its opaque surface.
 *
 * The popups read it where they are called, so provide it once around the app's `Scaffold` (or
 * higher), recording the page content the menus open over. The backdrop must not contain the
 * popups themselves: the overlay popups render in the `Scaffold` popup host and the window popups
 * in their own window, both outside a page recording. Dialogs, bottom sheets and popups reset it to
 * null for their content, so a menu opened inside one of them keeps the opaque surface rather than
 * showing the page beneath the panel.
 */
val LocalPopupMaterialBlur = staticCompositionLocalOf<MaterialBlurProvider?> { null }

/**
 * The [MaterialBlurProvider] the Overlay dialogs and bottom sheets blur their panel with by default,
 * the COUI 17 blurred window background (`COUIAlertDialogBuilder.operateBlur`,
 * `COUIBottomSheetDialog.applyBlurParams`), with the material stroke the blurred panel adds. Null (the
 * default) leaves every panel on its opaque surface. It covers the dialogs the library opens itself
 * (list and edit-text preferences, the dropdown and spinner dialogs) as well as your own.
 *
 * Provide it once around the app's `Scaffold` (or each page's content), recording the page the
 * panels open over; it can be the same provider as [LocalPopupMaterialBlur]. The Window dialogs and
 * sheets render in their own platform window and ignore it. A panel given its own
 * `backgroundModifier` keeps it instead, and `materialBlur = false` keeps the opaque surface.
 * Dialogs, bottom sheets and popups reset it to null for their content.
 */
val LocalPanelMaterialBlur = staticCompositionLocalOf<MaterialBlurProvider?> { null }

/** The panel surface an Overlay dialog or sheet resolves from [LocalPanelMaterialBlur]. */
@Immutable
internal class PanelMaterial(
    val backgroundModifier: Modifier,
    val backgroundColor: Color,
    val materialStroke: Boolean,
)

/**
 * Resolves the panel surface of an Overlay dialog or sheet: the [LocalPanelMaterialBlur] blur of
 * [spec] with a transparent fill and the material stroke when [materialBlur] is on, a provider is in
 * scope and the caller left [backgroundModifier] at its default; otherwise the caller's values.
 */
@Composable
internal fun rememberPanelMaterial(
    materialBlur: Boolean,
    spec: (isDark: Boolean) -> MaterialBlurSpec,
    backgroundColor: Color,
    materialStroke: Boolean,
    backgroundModifier: Modifier = Modifier,
): PanelMaterial {
    val provider = if (materialBlur && backgroundModifier === Modifier) LocalPanelMaterialBlur.current else null
    val blurSpec = spec(COUITheme.colorScheme.isDark)
    val blur = remember(provider, blurSpec) { provider?.materialBlur(blurSpec, RectangleShape) }
    return remember(blur, backgroundModifier, backgroundColor, materialStroke) {
        if (blur != null) {
            PanelMaterial(backgroundModifier = blur, backgroundColor = Color.Transparent, materialStroke = true)
        } else {
            PanelMaterial(backgroundModifier = backgroundModifier, backgroundColor = backgroundColor, materialStroke = materialStroke)
        }
    }
}
