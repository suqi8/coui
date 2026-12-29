// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.basic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.effect.CAUSTIC_FAB_SHADOW_ATTENUATION
import io.github.suqi8.coui.kmp.effect.CausticShadowSpec
import io.github.suqi8.coui.kmp.effect.ContentButtonMaterialType
import io.github.suqi8.coui.kmp.effect.FrameworkEdgeBlendMode
import io.github.suqi8.coui.kmp.effect.FrameworkShadowBlendMode
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialPageColor
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.OplusShadowLevel
import io.github.suqi8.coui.kmp.effect.ShadowEdgePresets
import io.github.suqi8.coui.kmp.effect.ShadowEdgeShader
import io.github.suqi8.coui.kmp.effect.SpotLightShader
import io.github.suqi8.coui.kmp.effect.SpotLightState
import io.github.suqi8.coui.kmp.effect.SpotLightType
import io.github.suqi8.coui.kmp.effect.StrokeEffectParams
import io.github.suqi8.coui.kmp.effect.causticLuminance
import io.github.suqi8.coui.kmp.effect.causticShadow
import io.github.suqi8.coui.kmp.effect.convertCausticShadowColor
import io.github.suqi8.coui.kmp.effect.couiFocusStroke
import io.github.suqi8.coui.kmp.effect.couiTouchMotion
import io.github.suqi8.coui.kmp.effect.flatten
import io.github.suqi8.coui.kmp.effect.frameworkContentLuminance
import io.github.suqi8.coui.kmp.effect.oplusShadow
import io.github.suqi8.coui.kmp.effect.splitFrameworkStroke
import io.github.suqi8.coui.kmp.interfaces.HoldDownObserver
import io.github.suqi8.coui.kmp.shader.RuntimeShader
import io.github.suqi8.coui.kmp.shader.asBrush
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.squircle.squircleSurface
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.utils.CouiHapticEffect
import io.github.suqi8.coui.kmp.utils.graphicsLayerWithOverflow
import io.github.suqi8.coui.kmp.utils.rememberCouiHaptic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * A [FloatingActionButton] component with COUI style, after the main button of COUI 17
 * `COUIFloatingButton`.
 *
 * - **Touch**: the `COUITouchMotionAnimator` the FAB wrapper is driven by, with press scale,
 *   rubber-band drag-follow and drag deformation all on (a 56dp button presses to ~0.91 and
 *   springs back under-damped). A touch down plays the OPLUS 302 haptic (`fabNeedVibrate`).
 * - **Shadow**: the OPlus light-source elevation `ShadowUtils.setElevationToFloatingActionButton`
 *   requests: a soft glow in the button's own colour (see [FloatingActionButtonDefaults]).
 * - **Material**: with [material] on (the ColorOS 17 default, the system material switches), the
 *   `TYPE_FRAMEWORK_CIRCLE_2` edge lighting + inner shadow is drawn over the fill and the
 *   `COUIMaskEffectDrawable` press mask is turned off; when a [LocalMaterialBackdrop] provider is
 *   present the fill is replaced by the `TYPE_FRAMEWORK_FAB` backdrop blur. A touch lights the
 *   `TYPE_OPAQUE_SMALL_1` spotlight under the finger, over the fill and the icon and clipped to the
 *   button (`FloatingButtonWrapper`). With [material] off the opaque fill takes the `couiColorPress`
 *   mask while pressed.
 * - **Disabled**: the fill turns to [disabledContainerColor], touches are ignored and the material
 *   switches to its disabled presets.
 * - **Show / hide**: toggling [visible] plays `animationFloatingButtonEnlarge` /
 *   `animationFloatingButtonShrink` (alpha 0 <-> 1, scale 0.6 <-> 1 over 350ms on
 *   COUIMoveEaseInterpolator); once hidden the button leaves the layout (`View.GONE`). Drive it
 *   from [rememberFloatingActionButtonScrollState] for the COUI hide-on-scroll behavior.
 *
 * The COUI color presets are in [FloatingActionButtonDefaults]: the theme primary (`Main`), the
 * neutral [FloatingActionButtonDefaults.secondaryContainerColor] (`Secondary`) and the translucent
 * [FloatingActionButtonDefaults.translateContainerColor] (`Translate`), each at the 56dp or the
 * 48dp [FloatingActionButtonDefaults.TinySize] size. The `FloatingButton.Icon.*` styles carrying
 * those presets also turn the shadow off (`fabNeedElevation = false`): pass `shadowElevation = 0.dp`
 * with them.
 *
 * @param onClick The callback when the [FloatingActionButton] is clicked.
 * @param modifier The modifier to be applied to the [FloatingActionButton].
 * @param enabled Whether the [FloatingActionButton] is enabled.
 * @param visible Whether the [FloatingActionButton] is shown. Changes play the COUI enlarge / shrink
 *   animation; a hidden button ignores touches.
 * @param material Whether the COUI 17 material (edge lighting, touch spotlight and, with a backdrop
 *   provider, the backdrop blur) is drawn, as on ColorOS 17 with its system material switches on.
 *   Defaults to [LocalCOUIMaterialEffectEnabled].
 * @param hapticFeedbackEnabled Whether a touch down plays the press haptic (COUI `fabNeedVibrate`).
 * @param shape The shape of the [FloatingActionButton].
 * @param containerColor The color of the [FloatingActionButton].
 * @param disabledContainerColor The color of the [FloatingActionButton] when disabled.
 * @param contentColor The [LocalContentColor] provided to [content] (COUI draws the icon in
 *   `couiColorLabelOnColor`).
 * @param shadowElevation The OPlus shadow elevation of the [FloatingActionButton]; 0dp removes the
 *   shadow (COUI `fabNeedElevation = false`). With the material effect on, COUI 17 swaps the glow
 *   for a small black shadow and the caustic light (`COUIFABShadowUtils.setOuterShadowEffect`), and
 *   only 0dp still matters.
 * @param shadowColor The color of the shadow glow without the material effect. Defaults to
 *   [containerColor] at the COUI shadow alpha.
 * @param minWidth The minimum width of the [FloatingActionButton].
 * @param minHeight The minimum height of the [FloatingActionButton].
 * @param interactionSource The [MutableInteractionSource] to be used for the [FloatingActionButton].
 * @param content The [Composable] content of the [FloatingActionButton].
 */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visible: Boolean = true,
    material: Boolean = LocalCOUIMaterialEffectEnabled.current,
    hapticFeedbackEnabled: Boolean = true,
    shape: Shape = CircleShape,
    containerColor: Color = COUITheme.colorScheme.primary,
    disabledContainerColor: Color = FloatingActionButtonDefaults.disabledContainerColor(),
    contentColor: Color = COUITheme.colorScheme.onPrimary,
    shadowElevation: Dp = FloatingActionButtonDefaults.ShadowElevation,
    shadowColor: Color = containerColor.copy(alpha = FloatingActionButtonDefaults.ShadowAlpha),
    minWidth: Dp = FloatingActionButtonDefaults.MinWidth,
    minHeight: Dp = FloatingActionButtonDefaults.MinHeight,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    // animationFloatingButtonEnlarge / animationFloatingButtonShrink: 1 = shown, 0 = hidden.
    val shown = remember { Animatable(if (visible) 1f else 0f) }
    val showHideMillis = LocalFabShowHideMillis.current
    LaunchedEffect(visible) {
        shown.animateTo(if (visible) 1f else 0f, tween(showHideMillis, easing = FabCollapseEasing))
    }
    // Derived so that the running animation only redraws the layer instead of recomposing.
    val gone by remember { derivedStateOf { shown.value == 0f && shown.targetValue == 0f } }
    val atRest by remember { derivedStateOf { shown.value == 1f } }
    if (!visible && gone) return
    val showHideModifier = if (!atRest) {
        Modifier.graphicsLayerWithOverflow(FabItemLayerOverflow) {
            val progress = shown.value
            alpha = progress
            val scale = FAB_HIDDEN_SCALE + (1f - FAB_HIDDEN_SCALE) * progress
            scaleX = scale
            scaleY = scale
        }
    } else {
        Modifier
    }
    // A hiding button keeps its colors but ignores touches.
    val interactive = enabled && visible

    @Suppress("NAME_SHADOWING")
    val interactionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isDark = COUITheme.colorScheme.isDark
    val themeFill = COUITheme.colorScheme.primary

    // The material layer needs runtime shaders; without them COUI keeps the plain mask.
    val shadersSupported = remember { isRuntimeShaderSupported() }
    val materialActive = material && shadersSupported

    // COUIFloatingButton.ensureBlurEffect: the filtered backdrop replaces the fill when a backdrop
    // is available; otherwise the opaque fill of the non-blur path stays.
    val pageColor = LocalMaterialPageColor.current.takeOrElse { COUITheme.colorScheme.background }
    val backdropProvider = LocalMaterialBackdrop.current
    val backdropSpec = if (materialActive && backdropProvider != null) {
        remember(isDark, enabled, containerColor, disabledContainerColor, themeFill) {
            fabBackdropSpec(
                isDark = isDark,
                enabled = enabled,
                fill = containerColor,
                disabledFill = disabledContainerColor,
                themeFill = containerColor == themeFill,
            )
        }
    } else {
        null
    }
    val backdropModifier = if (backdropProvider != null && backdropSpec != null) {
        // The enclosing offscreen surface carves the final shape after the ColorDodge edge pass;
        // keeping the backdrop full-rect avoids dark fringes along anti-aliased edges.
        remember(backdropProvider, backdropSpec) { backdropProvider.materialBackdrop(backdropSpec, RectangleShape) }
    } else {
        null
    }
    val baseFillColor = if (enabled) containerColor else disabledContainerColor
    val fillColor = if (backdropModifier != null) Color.Transparent else baseFillColor
    val strokeContent = remember(backdropSpec, baseFillColor, pageColor) {
        backdropSpec?.flatten(pageColor) ?: baseFillColor
    }
    val strokeLuminance = frameworkContentLuminance(strokeContent, pageColor)
    // Without a backdrop, a translucent fill (Secondary / Translate) keeps da < 1 inside offscreen
    // layers (show/hide fade, speed-dial fade): ColorDodge inflates alpha to 1 into a dark ring and
    // alpha-0 Plus pushes rgb > a, which wraps in Skia's premultiplied SrcOver on bright pages. Use
    // the premultiplied SrcOver stroke path instead so rgb <= a always holds.
    val translucentLayer = backdropModifier == null && fillColor.alpha < 1f
    val surfaceModifier = when {
        !materialActive -> Modifier.clip(shape).background(fillColor)

        shape == CircleShape -> Modifier.squircleSurface(
            color = fillColor,
            cornerRadius = COUIRoundCorner.Full,
            weight = COUIRoundCorner.CircularWeight,
        )

        else ->
            Modifier
                .graphicsLayer {
                    clip = true
                    this.shape = shape
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .background(fillColor)
    }

    // COUIFABShadowUtils.setOuterShadowEffect: with the material the caustic_fab shadow in black,
    // without it ShadowUtils.setElevationToFloatingActionButton's float_btn shadow in the button's
    // own colour, both drawn as libhwui renders a view shadow (light over the button's centre).
    val shadowModifier = when {
        shadowElevation <= 0.dp -> Modifier

        materialActive -> Modifier.oplusShadow(OplusShadowLevel.CausticFab, shape, FloatingActionButtonDefaults.CausticCornerRadius, isDark)

        else -> Modifier.oplusShadow(
            level = OplusShadowLevel.FloatButton,
            shape = shape,
            cornerRadius = FloatingActionButtonDefaults.CausticCornerRadius,
            isDark = isDark,
            color = shadowColor,
            elevationScale = { shadowElevation / FloatingActionButtonDefaults.ShadowElevation },
        )
    }

    // FloatingButtonWrapper: the TYPE_OPAQUE_SMALL_1 touch spotlight, on while the material
    // spotlight switch is on and the button is enabled (setSpotLightEnabled / setEnabled).
    val spotLightActive = materialActive && enabled
    val spotLight = rememberPopupSpotLight()
    val spotLightShader = remember(materialActive) { if (materialActive) RuntimeShader(SpotLightShader.Source) else null }

    val haptic = rememberCouiHaptic()
    val currentHaptic by rememberUpdatedState(haptic)
    val hapticModifier = if (interactive && hapticFeedbackEnabled) {
        // COUIFloatingButton.animatePress: performHapticFeedback(302) on ACTION_DOWN.
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                currentHaptic(CouiHapticEffect.Switch)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(showHideModifier)
            // The wrapper carries the shadow, the material and the button, and the touch motion
            // scales and moves them all together.
            .couiTouchMotion(interactionSource = interactionSource, enabled = interactive)
            // COUIFloatingButton's TYPE_OUTER COUIStrokeDrawable, a capsule around the main button.
            .couiFocusStroke(interactionSource = interactionSource, shape = shape, enabled = interactive)
            .then(shadowModifier)
            // COUIFABShadowUtils: the caustic light (level 6) in the button's own hue,
            // convertCausticShadowColor(color) at coui_caustic_shadow_color_alpha_caustic_fab.
            .then(
                if (materialActive && shadowElevation > 0.dp) {
                    Modifier.causticShadow(
                        spec = CausticShadowSpec.Level6Fab,
                        // getMainFloatingButtonBackgroundColorInt: the button colour, not the transparent
                        // fill a material backdrop leaves.
                        color = convertCausticShadowColor(
                            baseFillColor,
                            FloatingActionButtonDefaults.CausticAlpha,
                        ),
                        cornerRadius = FloatingActionButtonDefaults.CausticCornerRadius,
                        pageLuminance = causticLuminance(pageColor),
                        shadowAttenuation = CAUSTIC_FAB_SHADOW_ATTENUATION,
                    )
                } else {
                    Modifier
                },
            )
            .then(surfaceModifier)
            .then(backdropModifier ?: Modifier)
            .then(
                if (spotLightActive && spotLightShader != null) {
                    Modifier
                        .popupSpotLightInput(spotLight, enabled = true)
                        .fabSpotLight(spotLightShader, spotLight, isDark)
                } else {
                    Modifier
                },
            )
            .then(if (materialActive) Modifier.fabMaterialStroke(isDark, enabled, strokeLuminance, translucentLayer) else Modifier)
            .then(hapticModifier)
            .clickable(
                interactionSource = interactionSource,
                // COUIFloatingButton.ensureBlurEffect turns the press mask off with the material.
                indication = if (materialActive) null else LocalIndication.current,
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

/**
 * The COUI 17 `TYPE_FRAMEWORK_CIRCLE_2` stroke (`TYPE_FRAMEWORK_CIRCLE_DISABLED_2` when disabled):
 * circle edge and inner-shadow styles, corner weight 2.0 (`OplusMaterialCornerParams(r, 2.0f)`).
 * Drawn over the fill and below the icon.
 */
@Composable
private fun Modifier.fabMaterialStroke(
    isDark: Boolean,
    enabled: Boolean,
    contentLuminance: Float,
    translucentLayer: Boolean,
): Modifier {
    val shader = remember { RuntimeShader(ShadowEdgeShader.Source) }
    // The edge-light pass of the framework stroke (see FrameworkEdgeBlendMode).
    val edgePass = remember { RuntimeShader(ShadowEdgeShader.Source) }
    val params = fabStrokeParams(isDark, enabled)
    return this.drawWithCache {
        val radius = min(size.width, size.height) / 2f
        val shadowGain = if (translucentLayer) {
            val lum = contentLuminance.coerceIn(0.01f, 1f)
            val shadowGray = ((lum - 0.6f) * 1.6f).coerceIn(0f, 1f)
            (1f - shadowGray) * (1f - shadowGray)
        } else {
            1f
        }
        val passes = if (translucentLayer) listOf(shader) else listOf(shader, edgePass)
        for (pass in passes) {
            pass.setFloatUniform(
                "u_commonArray",
                ShadowEdgeShader.commonArray(size.width, size.height, radius, weight = FabCornerWeight),
            )
            pass.setFloatUniform("u_shadow", 1f)
            pass.setFloatUniform(
                "u_shadowArray",
                ShadowEdgeShader.shadowArray(
                    spec = ShadowEdgePresets.FrameworkCircleShadow,
                    width = size.width,
                    height = size.height,
                    fadeWidthScale = params.shadowFadeScale,
                    fadeAlphaInScale = params.shadowFadeIn * shadowGain,
                    fadeAlphaOutScale = params.shadowFadeOut * shadowGain,
                    density = density,
                ),
            )
            pass.setFloatUniform("u_edge", 1f)
            pass.setFloatUniform(
                "u_edgeArray",
                ShadowEdgeShader.edgeArray(
                    spec = ShadowEdgePresets.FrameworkCircleEdge,
                    width = size.width,
                    height = size.height,
                    lineWidth = params.edgeWidth.dp.toPx(),
                    lineAlpha = params.edgeAlpha,
                    lineAngle = params.edgeAngle,
                    density = density,
                ),
            )
        }
        if (translucentLayer) {
            shader.setFloatUniform("u_framework", 0f)
        } else {
            splitFrameworkStroke(shadowPass = shader, edgePass = edgePass, contentLuminance = contentLuminance)
        }
        val shadowBrush = shader.asBrush()
        val edgeBrush = if (translucentLayer) null else edgePass.asBrush()
        onDrawWithContent {
            // The edge shader carries its own SDF mask.
            if (edgeBrush != null) {
                drawRect(edgeBrush, blendMode = FrameworkEdgeBlendMode)
                drawRect(shadowBrush, blendMode = FrameworkShadowBlendMode)
            } else {
                drawRect(shadowBrush, blendMode = BlendMode.SrcOver)
            }
            drawContent()
        }
    }
}

/**
 * The `TYPE_OPAQUE_SMALL_1` touch spotlight of `FloatingButtonWrapper.draw`: drawn after the
 * button and its icon, clipped to the button outline (the oval `mDrawPath`; here the clip of the
 * shape this modifier follows). Only reads animation state while drawing, so it allocates nothing
 * per frame beyond the shader brush.
 */
private fun Modifier.fabSpotLight(shader: RuntimeShader, spotLight: SpotLightState, isDark: Boolean): Modifier = drawWithContent {
    drawContent()
    val glow = spotLight.progress.value
    if (glow <= 0f) return@drawWithContent
    val light = spotLight.position.value
    val type = SpotLightType.OpaqueSmall1
    SpotLightShader.setUniforms(
        shader = shader,
        lightX = light.x,
        lightY = light.y,
        radius = SpotLightShader.radius(glow, spotLight.extinguishing, type.endRadius),
        intensity = type.endIntensity(isDark) * glow,
    )
    drawRect(brush = shader.asBrush(), blendMode = type.blendMode(isDark))
}

/** `COUIMaterialStrokeEffect.FRAMEWORK_CIRCLE_PARAMS_2[_DISABLED]_{LIGHT,DARK}`. */
internal fun fabStrokeParams(isDark: Boolean, enabled: Boolean): StrokeEffectParams = when {
    enabled -> FabStroke
    isDark -> FabStrokeDisabledDark
    else -> FabStrokeDisabledLight
}

/**
 * The `COUIMaterialThemeBlurEffect` view blur of the FAB (10px):
 * - theme colour enabled (`FRAMEWORK_FAB_PARAMS`): the fill re-alpha'd to 229 (light) / 230 (dark)
 *   SRC_OVER, then `#1AFFFFFF` (light) / `#19FFFFFF` (dark) OVERLAY;
 * - theme colour disabled (`FRAMEWORK_DISABLED_FAB`): the fill at alpha 77, then `#19FFFFFF`
 *   OVERLAY;
 * - a custom colour (`getNonThemeFabColor`): the colour (or its disabled colour) at full alpha,
 *   then the same second layer.
 */
internal fun fabBackdropSpec(
    isDark: Boolean,
    enabled: Boolean,
    fill: Color,
    disabledFill: Color,
    themeFill: Boolean,
): MaterialBackdropSpec {
    val layer2 = if (enabled && !isDark) Color(0x1AFFFFFF) else Color(0x19FFFFFF)
    val layer1 = when {
        !themeFill -> if (enabled) fill else disabledFill
        enabled -> fill.copy(alpha = (if (isDark) 230f else 229f) / 255f)
        else -> fill.copy(alpha = 77f / 255f)
    }
    return MaterialBackdropSpec(
        blurRadiusPx = 10f,
        layer1 = layer1,
        mode1 = BlendMode.SrcOver,
        layer2 = layer2,
        mode2 = BlendMode.Overlay,
    )
}

private val FabCornerWeight = 2f

private val FabStroke = StrokeEffectParams(0.25f, 2.5f, 0f, 0.3f, 1f, 1f)
private val FabStrokeDisabledLight = StrokeEffectParams(0.075f, 2.5f, 0f, 0.09f, 0.3f, 2f)
private val FabStrokeDisabledDark = StrokeEffectParams(0.12f, 2.5f, 0f, 0.09f, 0.3f, 2f)

/** Contains default values used by [FloatingActionButton]. */
object FloatingActionButtonDefaults {
    /** The caustic light alpha, coui_caustic_shadow_color_alpha_caustic_fab (153). */
    internal val CausticAlpha = 153f / 255f

    /** The caustic shape's corner radius: the button's capsule (clamped to half its height). */
    internal val CausticCornerRadius = 1000.dp

    /** The default minimum width of the [FloatingActionButton] (COUI coui_floating_button_size). */
    val MinWidth = 56.dp

    /** The default minimum height of the [FloatingActionButton] (COUI coui_floating_button_size). */
    val MinHeight = 56.dp

    /**
     * The rotation of the [ExpandableFloatingActionButton] main button content while expanded
     * (COUIFloatingButton `DEFAULT_ROTATE_ANGLE`).
     */
    val ExpandedRotation = 45f

    /** The OPlus shadow elevation of the [FloatingActionButton] (COUI coui_float_btn_shadow_elevation). */
    val ShadowElevation = 60.dp

    /** The alpha of the shadow colour, applied to the button colour (COUI coui_shadow_color_float_btn, 86/255). */
    val ShadowAlpha = 86f / 255f

    /** The y of the shadow light source, above the window top (COUI coui_float_btn_shadow_light_y). */
    val ShadowLightY = (-800).dp

    /** The height of the shadow light source (COUI coui_float_btn_shadow_light_z). */
    val ShadowLightZ = 10000.dp

    /** The radius of the shadow light source (COUI coui_float_btn_shadow_light_r). */
    val ShadowLightRadius = 2000.dp

    /**
     * The blur of the spot shadow for [elevation]: the penumbra width of a light of
     * [ShadowLightRadius] at [ShadowLightZ], `radius * elevation / (z - elevation)` (~12dp at 60dp).
     */
    fun shadowPenumbra(elevation: Dp): Dp {
        if (elevation <= 0.dp || ShadowLightZ <= elevation) return 0.dp
        return ShadowLightRadius * (elevation / (ShadowLightZ - elevation))
    }

    /**
     * The disabled fill: `couiColorDisable` composited over `coui_floating_button_disabled_base_color`
     * (#4D0080FF over #FFFFFF = #B2D9FF light, #4D1A8CFF over #4D4D4D = #3E6083 dark).
     */
    @Composable
    fun disabledContainerColor(): Color {
        val scheme = COUITheme.colorScheme
        return scheme.disable.compositeOver(if (scheme.isDark) DisabledBaseDark else DisabledBaseLight)
    }

    private val DisabledBaseLight = Color(0xFFFFFFFF)
    private val DisabledBaseDark = Color(0xFF4D4D4D)

    /** The size of the tiny tier (COUI `FloatingButton.Icon.Tiny` `fabButtonSize`). */
    val TinySize = 48.dp

    /**
     * How long a button hidden by [rememberFloatingActionButtonScrollState] waits before it shows
     * itself again (COUIFloatingButton `DELAY_TIME_NO_ACTION_SLIDE_OUT`, `AutoDismissRunnable`).
     */
    val AutoShowDelayMillis = 5000L

    /**
     * The fill of the secondary preset (`FloatingButton.Icon.*.Secondary`,
     * `coui_floating_button_secondary_button_color_selector`: `coui_button_neutral_color`
     * #0F000000 / #4CFFFFFF).
     */
    @Composable
    fun secondaryContainerColor(): Color = COUITheme.colorScheme.neutralButton

    /**
     * The disabled fill of the secondary preset: couiColorPressBackground (#14000000 /
     * #26FFFFFF).
     */
    @Composable
    fun secondaryDisabledContainerColor(): Color = COUITheme.colorScheme.pressBackground

    /**
     * The fill of the translucent preset laid over images (`FloatingButton.Icon.*.Translate`,
     * `coui_floating_button_translate_button_color_selector`: #33FFFFFF in every state).
     */
    @Composable
    fun translateContainerColor(): Color = COUITheme.colorScheme.transparentButton
}

/**
 * The hide-on-scroll state of a [FloatingActionButton], after COUI
 * `COUIFloatingButton.ScrollViewBehavior`: a scroll step of more than 10px towards the end of the
 * content hides the button (`animationFloatingButtonSlideOut`, the shrink animation), a step of more
 * than 10px back towards the start shows it, and a hidden button shows itself again
 * [autoShowDelayMillis] after it was hidden (`AutoDismissRunnable`).
 *
 * Attach [nestedScrollConnection] to the scrolling container's parent with `Modifier.nestedScroll`
 * and pass [visible] to the button.
 */
@Stable
class FloatingActionButtonScrollState internal constructor(
    private val scope: CoroutineScope,
    private val autoShowDelayMillis: Long,
) {
    /** Whether the button should be shown. */
    var visible: Boolean by mutableStateOf(true)
        private set

    private var autoShowJob: Job? = null

    /** The connection that hides and shows the button while the content scrolls. */
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            when {
                available.y < -FAB_SCROLL_THRESHOLD_PX -> hide()
                available.y > FAB_SCROLL_THRESHOLD_PX -> show()
            }
            return Offset.Zero
        }
    }

    /** Shows the button (`COUIFloatingButton.show`). */
    fun show() {
        autoShowJob?.cancel()
        autoShowJob = null
        visible = true
    }

    /** Hides the button (`COUIFloatingButton.hide`), and schedules it to show again when enabled. */
    fun hide() {
        visible = false
        autoShowJob?.cancel()
        autoShowJob = if (autoShowDelayMillis > 0) {
            scope.launch {
                delay(autoShowDelayMillis)
                visible = true
            }
        } else {
            null
        }
    }
}

/**
 * Creates and remembers a [FloatingActionButtonScrollState].
 *
 * @param autoShowDelayMillis How long a hidden button waits before it shows itself again; 0 or less
 *   keeps it hidden until the content scrolls back (`setAutoSlideInDisable`).
 */
@Composable
fun rememberFloatingActionButtonScrollState(
    autoShowDelayMillis: Long = FloatingActionButtonDefaults.AutoShowDelayMillis,
): FloatingActionButtonScrollState {
    val scope = rememberCoroutineScope()
    return remember(scope, autoShowDelayMillis) { FloatingActionButtonScrollState(scope, autoShowDelayMillis) }
}

/**
 * One child action of an [ExpandableFloatingActionButton], after COUI `COUIFloatingButtonItem`:
 * a child floating action button with an optional label capsule before it.
 *
 * @param icon The icon of the child button, drawn in its content color.
 * @param onClick Called when the child button or its label is clicked (COUI `onActionSelected`).
 *   The menu then collapses, as COUI closes it after an action its listener does not consume; see
 *   [ExpandableFloatingActionButton]'s `collapseOnItemClick`.
 * @param label The text of the label capsule, or null for a bare child button.
 * @param enabled Whether the child button and its label are enabled.
 * @param containerColor The fill of the child button; [Color.Unspecified] takes the theme primary
 *   color (COUI `couiColorPrimary`). A specified color also tints the label's shadow
 *   (`COUIFloatingButtonLabel.setShadowColor`).
 * @param labelContainerColor The fill of the label capsule; [Color.Unspecified] takes the theme
 *   primary color (COUI `couiColorPrimary`).
 * @param labelColor The label text color; [Color.Unspecified] takes white
 *   (`coui_floating_button_label_text_color_enable`).
 */
@Stable
class FloatingActionButtonItem(
    val icon: @Composable () -> Unit,
    val onClick: () -> Unit,
    val label: String? = null,
    val enabled: Boolean = true,
    val containerColor: Color = Color.Unspecified,
    val labelContainerColor: Color = Color.Unspecified,
    val labelColor: Color = Color.Unspecified,
)

/**
 * An expandable floating action button (speed dial) with COUI style, after COUI 17
 * `COUIFloatingButton` with `COUIFloatingButtonItem` / `COUIFloatingButtonLabel` children.
 *
 * Clicking the main button toggles [expanded]. While expanded the [items] stand in a column above
 * the main button, [items] index 0 nearest to it: 32dp above the main button
 * (`coui_floating_button_item_first_bottom_margin`) and 16dp apart
 * (`coui_floating_button_item_normal_bottom_margin`), each child button 56dp
 * (`coui_floating_button_size`) with its label capsule 12dp before it
 * (`coui_floating_button_fab_side_margin`).
 *
 * - **Expand** (`animationFloatingButtonMenuExpand`): the farthest item starts first, each next one
 *   50ms later. An item springs up from the main button (stiffness 500, damping ratio 0.8) while its
 *   child button and label scale from 0.6 and the child button fades in over 300ms and the label
 *   over 350ms, all on `PathInterpolator(0.25, 0.1, 0.25, 1)`; the label grows from its top end
 *   corner.
 * - **Collapse** (`animationFloatingButtonMenuClose` / `narrowFloatingButton`): the nearest item
 *   starts first, each next one 50ms later; it slides back into the main button over 300ms on
 *   COUIMoveEaseInterpolator while scaling to 0.6 and fading out, the label over 200ms from its
 *   bottom end corner.
 * - **While it runs** (`mCOUIFloatingButtonAnimationIsRun`): clicks on the main button and on the
 *   items are ignored until the last item has arrived; `toggle` and the action listener are off.
 * - **Main button**: the content rotates by [rotation] (45 degrees) over 300ms
 *   (`rotateForward` / `rotateBackward`). Without the material, the main button keeps its press
 *   mask while the menu is open (`setTouchEnterStateLocked`).
 * - **Items**: a click on a child button or its label runs the item's action and collapses the
 *   menu ([collapseOnItemClick]). The child buttons take the [FloatingActionButton] touch motion,
 *   material and shadow but play no haptic (COUI never calls the label's press feedback). The
 *   labels have no touch motion or press tint (a `MaterialCardView` with a transparent ripple);
 *   they are capsules with circular ends drawn with the primary-button material
 *   (`TYPE_CONTENT_PRIMARY_BUTTON` blur from a [LocalMaterialBackdrop] provider,
 *   `TYPE_CONTENT_CAPSULE_1` stroke) and the floating-button light-source shadow, white unless
 *   the item has its own [FloatingActionButtonItem.containerColor].
 * - **Hiding** (`ScrollViewBehavior.behaviorAnimate`): hiding an open menu through [visible]
 *   collapses it on the slide-out timing: the items slide 56dp further, behind the main button,
 *   over 250ms, while the main button shrinks and turns back in 150ms.
 *
 * The component measures as the main button alone and places the items above it, outside its own
 * bounds, the way the collapsed COUI menu keeps its labels hidden behind the main button: in a
 * [Scaffold] `floatingActionButton` slot the main button keeps its place (with any [FabPosition])
 * and the snack bar does not jump when the menu opens. Leave room above the button and do not clip
 * its parent there. Like COUI, the menu has no scrim and does not close on an outside touch.
 *
 * @param expanded Whether the items are shown.
 * @param onExpandedChange Called with the new expanded state when the main button is clicked, when
 *   an item collapses the menu, or when hiding the button closes it.
 * @param items The child actions, index 0 nearest to the main button.
 * @param modifier The modifier to be applied to the [ExpandableFloatingActionButton].
 * @param enabled Whether the main button is enabled.
 * @param visible Whether the main button is shown, see [FloatingActionButton]. Hiding an expanded
 *   menu also collapses it through [onExpandedChange].
 * @param material Whether the buttons draw the COUI 17 material, see [FloatingActionButton].
 * @param hapticFeedbackEnabled Whether a touch down on the main button plays the press haptic
 *   (COUI `fabNeedVibrate`).
 * @param collapseOnItemClick Whether an item click also collapses the menu. COUI closes the menu
 *   unless the action listener consumes the click; pass `false` for actions that keep it open.
 * @param containerColor The fill of the main button.
 * @param disabledContainerColor The fill of the main button when disabled.
 * @param contentColor The content color of the main button.
 * @param rotation The rotation of the main button content while expanded, in degrees.
 * @param content The content of the main button, typically an add icon.
 */
@Composable
fun ExpandableFloatingActionButton(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<FloatingActionButtonItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visible: Boolean = true,
    material: Boolean = LocalCOUIMaterialEffectEnabled.current,
    hapticFeedbackEnabled: Boolean = true,
    collapseOnItemClick: Boolean = true,
    containerColor: Color = COUITheme.colorScheme.primary,
    disabledContainerColor: Color = FloatingActionButtonDefaults.disabledContainerColor(),
    contentColor: Color = COUITheme.colorScheme.onPrimary,
    rotation: Float = FloatingActionButtonDefaults.ExpandedRotation,
    content: @Composable () -> Unit,
) {
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
    val currentExpanded by rememberUpdatedState(expanded)
    val currentCollapseOnItemClick by rememberUpdatedState(collapseOnItemClick)

    // ScrollViewBehavior.behaviorAnimate: an open menu that hides closes on the slide-out timing
    // (closeFloatingButtonMenu(true, 250, true)).
    var slideOut by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible && currentExpanded) {
            slideOut = true
            currentOnExpandedChange(false)
        }
    }

    // The items stay composed until the last one has slid back into the main button, and
    // mCOUIFloatingButtonAnimationIsRun keeps the clicks off while the menu moves.
    var itemsComposed by remember { mutableStateOf(expanded) }
    var menuAnimating by remember { mutableStateOf(false) }
    var settledExpanded by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded, items.size) {
        if (expanded) {
            itemsComposed = true
            slideOut = false
        }
        val changed = expanded != settledExpanded
        if (changed || !expanded) {
            menuAnimating = changed
            delay(fabMenuDurationMillis(items.size, slideOut && !expanded))
            settledExpanded = expanded
        }
        menuAnimating = false
        if (!expanded) itemsComposed = false
    }
    val contentRotation by animateFloatAsState(
        targetValue = if (expanded) rotation else 0f,
        animationSpec = tween(
            // The slide-out AnimatorSet runs rotateBackward in 150ms.
            durationMillis = if (slideOut && !expanded) FAB_SLIDE_OUT_MAIN_MILLIS else FAB_MENU_DURATION_MILLIS.toInt(),
            easing = FabExpandEasing,
        ),
        label = "fabRotation",
    )
    // COUIFloatingButton.animatePress / visibilitySetup: without the material blur the main
    // button's mask stays pressed while the menu is open.
    val mainInteractionSource = remember { MutableInteractionSource() }
    HoldDownObserver(holdDownState = expanded && items.isNotEmpty(), interactionSource = mainInteractionSource)
    val onItemClick: (FloatingActionButtonItem) -> Unit = remember {
        { item ->
            // COUIFloatingButton drops the action listener while the menu moves.
            if (currentExpanded && !menuAnimating) {
                item.onClick()
                if (currentCollapseOnItemClick) currentOnExpandedChange(false)
            }
        }
    }

    Layout(
        content = {
            // Composed first so they draw below the main button they slide out of.
            if (expanded || itemsComposed) {
                for (index in items.indices) {
                    ExpandableFabItem(
                        item = items[index],
                        index = index,
                        count = items.size,
                        expanded = expanded,
                        slideOut = slideOut && !expanded,
                        material = material,
                        onItemClick = onItemClick,
                    )
                }
            }
            // Wrapped so the layout always has a main measurable, also once the button is hidden.
            Box {
                // The slide-out AnimatorSet shrinks the main button in 150ms.
                val showHideMillis = if (!visible && expanded) FAB_SLIDE_OUT_MAIN_MILLIS else FAB_SHOW_HIDE_MILLIS
                CompositionLocalProvider(LocalFabShowHideMillis provides showHideMillis) {
                    FloatingActionButton(
                        onClick = { if (!menuAnimating) currentOnExpandedChange(!currentExpanded) },
                        enabled = enabled,
                        visible = visible,
                        material = material,
                        hapticFeedbackEnabled = hapticFeedbackEnabled,
                        containerColor = containerColor,
                        disabledContainerColor = disabledContainerColor,
                        contentColor = contentColor,
                        interactionSource = mainInteractionSource,
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer { rotationZ = contentRotation },
                            contentAlignment = Alignment.Center,
                        ) {
                            content()
                        }
                    }
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        // The main button is measured on its own with loose constraints so it keeps its 56dp
        // circle whatever the items take: the items never share its height and a stretching
        // parent (fillMaxSize, a tight slot) cannot flatten or widen it.
        val main = measurables.last().measure(constraints.copy(minWidth = 0, minHeight = 0))
        // The items may be wider than the main button: only the available width bounds them.
        val itemConstraints = Constraints(maxWidth = constraints.maxWidth)
        val itemPlaceables = List(measurables.size - 1) { measurables[it].measure(itemConstraints) }
        val width = main.width.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = main.height.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            // The main button sits in the bottom end corner of a larger forced size.
            val mainX = width - main.width
            val mainY = height - main.height
            // Item 0 right above the main button, each next one above the previous; all end
            // aligned with the main button (placeRelative mirrors this in RTL).
            var bottom = mainY
            itemPlaceables.forEach { placeable ->
                bottom -= placeable.height
                placeable.placeRelative(mainX + main.width - placeable.width, bottom)
            }
            main.placeRelative(mainX, mainY)
        }
    }
}

/** How long the menu moves for: the stagger of every item but the first, plus one item's run. */
private fun fabMenuDurationMillis(count: Int, slideOut: Boolean): Long {
    val itemMillis = if (slideOut) FAB_SLIDE_OUT_ITEM_MILLIS.toLong() else FAB_MENU_DURATION_MILLIS
    return (count - 1).coerceAtLeast(0) * FAB_ITEM_STAGGER_MILLIS + itemMillis
}

/** One label + child button row of an [ExpandableFloatingActionButton] (`COUIFloatingButtonLabel`). */
@Composable
private fun ExpandableFabItem(
    item: FloatingActionButtonItem,
    index: Int,
    count: Int,
    expanded: Boolean,
    slideOut: Boolean,
    material: Boolean,
    onItemClick: (FloatingActionButtonItem) -> Unit,
) {
    val density = LocalDensity.current
    // getTotalLabelHeight: 88dp for the first item, 72dp more for each next one.
    val collapsedOffset = with(density) { (FabFirstItemTravel + FabItemTravel * index).toPx() }
    // animationFloatingButtonMenuClose(..., true): sliding out, the items also pass the main button.
    val slideOutOffset = collapsedOffset + with(density) { FloatingActionButtonDefaults.MinHeight.toPx() }
    val translation = remember { Animatable(collapsedOffset) }
    val scale = remember { Animatable(FAB_ITEM_COLLAPSED_SCALE) }
    val buttonAlpha = remember { Animatable(0f) }
    val labelAlpha = remember { Animatable(0f) }
    var growing by remember { mutableStateOf(true) }
    LaunchedEffect(expanded, collapsedOffset) {
        if (expanded) {
            growing = true
            delay((count - 1 - index) * FAB_ITEM_STAGGER_MILLIS)
            launch { translation.animateTo(0f, FabItemSpring) }
            launch { labelAlpha.animateTo(1f, tween(FAB_LABEL_FADE_IN_MILLIS, easing = FabExpandEasing)) }
            launch { buttonAlpha.animateTo(1f, tween(FAB_MENU_DURATION_MILLIS.toInt(), easing = FabExpandEasing)) }
            scale.animateTo(1f, tween(FAB_MENU_DURATION_MILLIS.toInt(), easing = FabExpandEasing))
        } else {
            growing = false
            val duration = if (slideOut) FAB_SLIDE_OUT_ITEM_MILLIS else FAB_MENU_DURATION_MILLIS.toInt()
            delay(index * FAB_ITEM_STAGGER_MILLIS)
            launch { translation.animateTo(if (slideOut) slideOutOffset else collapsedOffset, tween(duration, easing = FabCollapseEasing)) }
            launch { labelAlpha.animateTo(0f, tween(FAB_LABEL_FADE_OUT_MILLIS, easing = FabExpandEasing)) }
            launch { buttonAlpha.animateTo(0f, tween(duration, easing = FabCollapseEasing)) }
            scale.animateTo(FAB_ITEM_COLLAPSED_SCALE, tween(duration, easing = FabCollapseEasing))
        }
    }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val primary = COUITheme.colorScheme.primary
    val isDark = COUITheme.colorScheme.isDark
    val buttonColor = item.containerColor.takeOrElse { primary }
    val labelFill = item.labelContainerColor.takeOrElse { primary }
    val labelText = item.labelColor.takeOrElse { Color.White }
    // setElevationToFloatingActionButton(label, ..., mShadowColor): white unless the item sets
    // its own button colour (setShadowColor).
    val labelShadow = item.containerColor.takeOrElse { Color.White }
    val currentItem by rememberUpdatedState(item)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val onClick = remember { { currentOnItemClick(currentItem) } }

    Row(
        modifier = Modifier
            .graphicsLayer { translationY = translation.value }
            .padding(bottom = if (index == 0) FabFirstItemBottomMargin else FabItemBottomMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!item.label.isNullOrEmpty()) {
            ExpandableFabLabel(
                text = item.label,
                onClick = onClick,
                enabled = item.enabled,
                fill = if (item.enabled) labelFill else labelFill.copy(alpha = labelFill.alpha * FAB_LABEL_DISABLED_ALPHA),
                themeFill = item.labelContainerColor == Color.Unspecified || item.labelContainerColor == primary,
                textColor = when {
                    item.enabled -> labelText
                    isDark -> FabLabelDisabledTextColorDark
                    else -> FabLabelDisabledTextColorLight
                },
                shadowColor = labelShadow,
                material = material,
                modifier = Modifier
                    // The fade renders offscreen at the layer bounds: the overflow keeps the
                    // shadow from being cut off while the label fades.
                    .graphicsLayerWithOverflow(FabItemLayerOverflow) {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = labelAlpha.value
                        // The label grows from its top end corner and shrinks to its bottom end one.
                        transformOrigin = TransformOrigin(if (isRtl) 0f else 1f, if (growing) 0f else 1f)
                    },
            )
            Spacer(modifier = Modifier.width(FabLabelSpacing))
        }
        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier.graphicsLayerWithOverflow(FabItemLayerOverflow) {
                scaleX = scale.value
                scaleY = scale.value
                alpha = buttonAlpha.value
            },
            enabled = item.enabled,
            material = material,
            // COUIFloatingButtonLabel.animatePress, the only caller of its performHapticFeedback,
            // is never invoked: the child buttons stay silent.
            hapticFeedbackEnabled = false,
            containerColor = buttonColor,
        ) {
            item.icon()
        }
    }
}

/**
 * The label of an [ExpandableFloatingActionButton] item (`COUIFloatingButtonLabel`'s
 * `MaterialCardView`): no touch motion, press tint or spotlight (its ripple colour is
 * transparent and it has no touch animator), a capsule with circular ends (the outline
 * `setRoundRect(..., min / 2)`, material corner weight 2.0), the primary-button material
 * (`TYPE_CONTENT_PRIMARY_BUTTON` blur from a [LocalMaterialBackdrop] provider, else [fill];
 * `TYPE_CONTENT_CAPSULE_1` stroke, enabled or not) and the floating-button light-source shadow in
 * [shadowColor] (`setElevationToFloatingActionButton`, 60dp at alpha 86).
 */
@Composable
private fun ExpandableFabLabel(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    fill: Color,
    themeFill: Boolean,
    textColor: Color,
    shadowColor: Color,
    material: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = COUITheme.colorScheme.isDark
    val pageColor = LocalMaterialPageColor.current.takeOrElse { COUITheme.colorScheme.background }
    val shadersSupported = remember { isRuntimeShaderSupported() }
    val materialActive = material && shadersSupported
    val backdropProvider = LocalMaterialBackdrop.current
    val backdropSpec = if (materialActive && backdropProvider != null) {
        val base = ContentButtonMaterialType.Primary.backdropSpec(isDark, enabled, fill)
        // COUIFloatingButtonLabel.ensureBlurEffect: custom label colors pass through
        // getNonThemeFabColor, keeping the custom fill alpha instead of 229/230/77.
        if (themeFill) base else base?.copy(layer1 = fill)
    } else {
        null
    }
    val backdropModifier = if (backdropProvider != null && backdropSpec != null) {
        // squircleSurface carves the capsule after the ColorDodge edge pass; keeping the backdrop
        // full-rect avoids dark fringes along anti-aliased edges.
        remember(backdropProvider, backdropSpec) { backdropProvider.materialBackdrop(backdropSpec, RectangleShape) }
    } else {
        null
    }
    val fillColor = if (backdropModifier != null) Color.Transparent else fill
    val strokeContent = remember(backdropSpec, fill, pageColor) { backdropSpec?.flatten(pageColor) ?: fill }
    val strokeLuminance = frameworkContentLuminance(strokeContent, pageColor)
    val translucentLayer = backdropModifier == null && fillColor.alpha < 1f
    Box(
        modifier = modifier
            // COUIFloatingButtonLabel always uses ShadowUtils.setElevationToFloatingActionButton
            // on mLabelBackground (only mChildFloatingButton switches to CausticFab + Level6Fab).
            .oplusShadow(
                level = OplusShadowLevel.FloatButton,
                shape = CircleShape,
                cornerRadius = FloatingActionButtonDefaults.CausticCornerRadius,
                isDark = isDark,
                color = shadowColor.copy(alpha = FloatingActionButtonDefaults.ShadowAlpha),
            )
            .then(
                if (materialActive) {
                    Modifier.squircleSurface(
                        color = fillColor,
                        cornerRadius = COUIRoundCorner.Full,
                        weight = COUIRoundCorner.CircularWeight,
                    )
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(fillColor)
                },
            )
            .then(backdropModifier ?: Modifier)
            .then(if (materialActive) Modifier.fabLabelMaterialStroke(isDark, strokeLuminance, translucentLayer) else Modifier)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(FabLabelInsideMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = Modifier.widthIn(max = FabLabelMaxWidth),
            color = textColor,
            fontSize = FabLabelTextSize,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The `TYPE_CONTENT_CAPSULE_1` stroke of a FAB label: the capsule edge light and inner shadow of
 * the framework stroke, traced with circular ends (`OplusMaterialCornerParams(min / 2, 2.0f)`).
 * `COUIFloatingButtonLabel.ensureStrokeEffect` keeps the enabled preset when the label is disabled.
 */
@Composable
private fun Modifier.fabLabelMaterialStroke(
    isDark: Boolean,
    contentLuminance: Float,
    translucentLayer: Boolean,
): Modifier {
    val shadowPass = remember { RuntimeShader(ShadowEdgeShader.Source) }
    val edgePass = remember { RuntimeShader(ShadowEdgeShader.Source) }
    val params = if (isDark) ShadowEdgePresets.ContentCapsule1Dark else ShadowEdgePresets.ContentCapsule1Light
    return this.drawWithCache {
        val radius = min(size.width, size.height) / 2f
        val effectiveParams = if (translucentLayer) {
            val lum = contentLuminance.coerceIn(0.01f, 1f)
            val shadowGray = ((lum - 0.6f) * 1.6f).coerceIn(0f, 1f)
            val gain = (1f - shadowGray) * (1f - shadowGray)
            StrokeEffectParams(
                edgeAlpha = params.edgeAlpha,
                edgeWidth = params.edgeWidth,
                edgeAngle = params.edgeAngle,
                shadowFadeIn = params.shadowFadeIn * gain,
                shadowFadeOut = params.shadowFadeOut * gain,
                shadowFadeScale = params.shadowFadeScale,
            )
        } else {
            params
        }
        configureFloatingNavigationBarEdge(shadowPass, size.width, size.height, radius, effectiveParams)
        val common = ShadowEdgeShader.commonArray(size.width, size.height, radius, weight = FabCornerWeight)
        shadowPass.setFloatUniform("u_commonArray", common)
        if (translucentLayer) {
            shadowPass.setFloatUniform("u_framework", 0f)
        } else {
            configureFloatingNavigationBarEdge(edgePass, size.width, size.height, radius, params)
            edgePass.setFloatUniform("u_commonArray", common)
            splitFrameworkStroke(shadowPass = shadowPass, edgePass = edgePass, contentLuminance = contentLuminance)
        }
        val shadowBrush = shadowPass.asBrush()
        val edgeBrush = if (translucentLayer) null else edgePass.asBrush()
        onDrawWithContent {
            // The edge shader carries its own SDF mask.
            if (edgeBrush != null) {
                drawRect(edgeBrush, blendMode = FrameworkEdgeBlendMode)
                drawRect(shadowBrush, blendMode = FrameworkShadowBlendMode)
            } else {
                drawRect(shadowBrush, blendMode = BlendMode.SrcOver)
            }
            drawContent()
        }
    }
}

/**
 * How long the floating action button's show / hide runs. [ExpandableFloatingActionButton]
 * shortens it for the slide-out of an open menu.
 */
private val LocalFabShowHideMillis = compositionLocalOf { FAB_SHOW_HIDE_MILLIS }

/** COUIFloatingButton `ACTION_ANIM_DELAY`: the stagger between two items. */
private const val FAB_ITEM_STAGGER_MILLIS = 50L

/** The expand / collapse duration of an item and the main button rotation. */
private const val FAB_MENU_DURATION_MILLIS = 300L

/** `ScrollViewBehavior.behaviorAnimate`: an item's collapse when an open menu slides out. */
private const val FAB_SLIDE_OUT_ITEM_MILLIS = 250

/** `ScrollViewBehavior.behaviorAnimate`: the main button's shrink and turn when an open menu slides out. */
private const val FAB_SLIDE_OUT_MAIN_MILLIS = 150

/** COUIFloatingButton `DEFAULT_ENLARGE_ANIMATION_DURATION`: the label fade-in. */
private const val FAB_LABEL_FADE_IN_MILLIS = 350

/** `narrowFloatingButton`: the label fade-out. */
private const val FAB_LABEL_FADE_OUT_MILLIS = 200

/** COUIFloatingButton `DEFAULT_SCALE_ANIMATION_MIN_VALUE`. */
private const val FAB_ITEM_COLLAPSED_SCALE = 0.6f

/** The label fill alpha when disabled (`TYPE_CONTENT_DISABLED_PRIMARY_BUTTON`, 77/255). */
private const val FAB_LABEL_DISABLED_ALPHA = 0.3f

/** COUIFloatingButton `DEFAULT_ENLARGE_ANIMATION_DURATION`: the show / hide animation. */
private const val FAB_SHOW_HIDE_MILLIS = 350

/** `animationFloatingButtonShrink`: the scale of a hidden button. */
private const val FAB_HIDDEN_SCALE = 0.6f

/** `ScrollViewBehavior.behaviorAnimate`: a scroll step must exceed 10px to show or hide the button. */
private const val FAB_SCROLL_THRESHOLD_PX = 10f

/** `PathInterpolator(0.25, 0.1, 0.25, 1)`: expand, label and rotation curve. */
private val FabExpandEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/** COUIMoveEaseInterpolator: the collapse curve. */
private val FabCollapseEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

/** The item rise spring: stiffness 500, damping ratio 0.8. */
private val FabItemSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 500f)

/** `getTotalLabelHeight` for the first item: 56dp button + 32dp margin. */
private val FabFirstItemTravel = 88.dp

/** `getTotalLabelHeight` step: 56dp button + 16dp margin. */
private val FabItemTravel = 72.dp

/** COUI coui_floating_button_item_first_bottom_margin. */
private val FabFirstItemBottomMargin = 32.dp

/** COUI coui_floating_button_item_normal_bottom_margin. */
private val FabItemBottomMargin = 16.dp

/** COUI coui_floating_button_fab_side_margin. */
private val FabLabelSpacing = 12.dp

/** COUI coui_floating_button_item_label_label_text_margin_start/end/top/bottom. */
private val FabLabelInsideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp)

/** COUI coui_floating_button_item_label_label_text_size. */
private val FabLabelTextSize = 12.sp

/** COUI coui_floating_button_item_label_label_text_max_width. */
private val FabLabelMaxWidth = 220.dp

/** COUI coui_floating_button_label_text_color_disable. */
private val FabLabelDisabledTextColorLight = Color(0x26000000)

/** COUI coui_floating_button_label_text_color_disable (values-night). */
private val FabLabelDisabledTextColorDark = Color(0x26FFFFFF)

/**
 * How far a child button or label shadow reaches past it: the ~12dp penumbra of the 60dp
 * elevation over its Gaussian reach, plus the light-source offset (about 10dp at the screen bottom).
 */
private val FabItemLayerOverflow = 32.dp
