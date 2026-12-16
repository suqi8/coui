// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.overlay

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.rememberPanelMaterial
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.layout.SecurityDialogColors
import io.github.suqi8.coui.kmp.layout.SecurityDialogContentLayout
import io.github.suqi8.coui.kmp.layout.SecurityDialogDefaults
import io.github.suqi8.coui.kmp.utils.COUIPopupUtils.Companion.DialogLayout

/**
 * A security statement dialog matching the COUI security alert dialog
 * (COUISecurityAlertDialogBuilder): a regular dialog extended with a statement paragraph
 * (with an optional tappable link), a "don't remind me again" checkbox row and a
 * cancel / confirm button bar.
 *
 * @param show Whether the [OverlaySecurityDialog] is shown.
 * @param onConfirm Invoked when the confirm button is clicked, with the current checkbox state.
 * @param onCancel Invoked when the cancel button is clicked or the user presses the back button.
 *   A tap outside the panel does nothing, as COUI makes the dialog non-cancelable once a selection
 *   listener is set (`COUISecurityAlertDialogBuilder.configureDefaultPredictiveBack`).
 * @param modifier The modifier to be applied to the [OverlaySecurityDialog].
 * @param title The title of the dialog.
 * @param summary The summary (message) of the dialog.
 * @param statement The statement paragraph shown below the summary. Hidden when null.
 * @param statementLinkText The substring of [statement] rendered as a tappable link.
 * @param onLinkClick Invoked when the statement link is clicked.
 * @param checkboxText The label of the checkbox row. Hidden when null.
 * @param initialChecked The initial checkbox state, re-applied each time the dialog is shown.
 * @param onCheckedChange Invoked each time the checkbox is toggled, like the
 *   `onSelected(0, isChecked)` report of `COUISecurityAlertDialogBuilder`.
 * @param confirmText The label of the confirm (positive) button.
 * @param cancelText The label of the cancel (negative) button.
 * @param titleColor The color of the title.
 * @param summaryColor The color of the summary.
 * @param backgroundColor The background color of the dialog.
 * @param colors The [SecurityDialogColors] of the statement, link and checkbox texts.
 * @param enableWindowDim Whether to enable window dimming when the dialog is shown.
 * @param onDismissFinished The callback when the [OverlaySecurityDialog] is completely dismissed.
 * @param renderInRootScaffold Whether to render the dialog in the root (outermost) Scaffold.
 * @param backgroundModifier A [Modifier] applied inside the panel's corner clip, under the content
 *   and over [backgroundColor]. Use it to paint the COUI 17 blurred window background
 *   (`COUIAlertDialogBuilder.setBlurBackgroundDrawable`), e.g. with coui-blur's
 *   `Modifier.couiMaterialBlur(backdrop, MaterialBlurDefaults.dialog(isDark))`, and pass a
 *   transparent [backgroundColor] alongside it.
 * @param materialBlur Whether the panel takes the COUI 17 blurred window background (and its material
 *   stroke) from [io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur] when one is provided and
 *   [backgroundModifier] is left at its default. Defaults to
 *   [io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled].
 * @param materialStroke Whether to draw the COUI 17 material stroke (edge lighting + inner shadow)
 *   `COUIAlertDialogRootLayout` adds once the window background is blurred. Needs runtime shaders.
 *   The cancel / confirm buttons then turn material too
 *   (`COUIButtonBarLayout.setBlurBackgroundWindow`).
 */
@Composable
fun OverlaySecurityDialog(
    show: Boolean,
    onConfirm: (dontRemind: Boolean) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundModifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    statement: String? = null,
    statementLinkText: String? = null,
    onLinkClick: (() -> Unit)? = null,
    checkboxText: String? = SecurityDialogDefaults.CheckboxText,
    initialChecked: Boolean = false,
    onCheckedChange: ((checked: Boolean) -> Unit)? = null,
    confirmText: String = SecurityDialogDefaults.ConfirmText,
    cancelText: String = SecurityDialogDefaults.CancelText,
    titleColor: Color = DialogDefaults.titleColor(),
    summaryColor: Color = DialogDefaults.summaryColor(),
    backgroundColor: Color = DialogDefaults.backgroundColor(),
    colors: SecurityDialogColors = SecurityDialogDefaults.securityDialogColors(),
    enableWindowDim: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    renderInRootScaffold: Boolean = true,
    materialStroke: Boolean = false,
    materialBlur: Boolean = LocalCOUIMaterialEffectEnabled.current,
) {
    val panel = rememberPanelMaterial(
        materialBlur = materialBlur,
        spec = DialogDefaults::materialBlurSpec,
        backgroundModifier = backgroundModifier,
        backgroundColor = backgroundColor,
        materialStroke = materialStroke,
    )
    SecurityDialogContentLayout(
        show = show,
        popupHost = { visible, hostContent ->
            val visibleState = remember { mutableStateOf(false) }
            SideEffect { visibleState.value = visible }
            DialogLayout(
                visible = visibleState,
                enableWindowDim = false,
                enterTransition = EnterTransition.None,
                exitTransition = ExitTransition.None,
                enableAutoLargeScreen = false,
                renderInRootScaffold = renderInRootScaffold,
            ) {
                hostContent()
            }
        },
        onConfirm = onConfirm,
        onCancel = onCancel,
        modifier = modifier,
        backgroundModifier = panel.backgroundModifier,
        title = title,
        summary = summary,
        statement = statement,
        statementLinkText = statementLinkText,
        onLinkClick = onLinkClick,
        checkboxText = checkboxText,
        initialChecked = initialChecked,
        onCheckedChange = onCheckedChange,
        confirmText = confirmText,
        cancelText = cancelText,
        titleColor = titleColor,
        summaryColor = summaryColor,
        backgroundColor = panel.backgroundColor,
        colors = colors,
        enableWindowDim = enableWindowDim,
        onDismissFinished = onDismissFinished,
        materialStroke = panel.materialStroke,
    )
}
