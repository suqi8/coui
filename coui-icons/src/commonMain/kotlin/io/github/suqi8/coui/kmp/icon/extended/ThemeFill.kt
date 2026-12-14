// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0

package io.github.suqi8.coui.kmp.icon.extended

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.icon.COUIIcons

/** ThemeFill: the selected, filled form of [Theme] (its outline filled). */
val COUIIcons.ThemeFill: ImageVector
    get() {
        _themeFill?.let { return it }
        return ImageVector.Builder(
            name = "ThemeFill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24.375f,
            viewportHeight = 24.375f,
        ).apply {
            group(translationX = 0.0625f, translationY = 0.1875f) {
                addPath(
                    pathData = addPathNodes("M8.954,3.865C9.318,3.989 9.63,4.233 9.837,4.557C10.091,4.935 10.434,5.245 10.836,5.46C11.241,5.676 11.693,5.79 12.152,5.79C12.611,5.79 13.063,5.676 13.467,5.46C13.869,5.245 14.212,4.935 14.467,4.557C14.674,4.233 14.985,3.989 15.35,3.865C15.719,3.74 16.12,3.746 16.486,3.882L16.49,3.884L18.228,4.545C18.707,4.724 19.138,5.01 19.489,5.382C19.841,5.754 20.102,6.203 20.253,6.692L20.254,6.698L21.654,11.374L21.905,12.21L21.048,12.373L17.313,13.088L17.313,18.562C17.313,19.003 17.137,19.425 16.826,19.737C16.514,20.049 16.091,20.224 15.65,20.224L8.65,20.224C8.209,20.224 7.786,20.049 7.475,19.737C7.163,19.425 6.988,19.003 6.988,18.562L6.988,13.088L3.252,12.373L2.396,12.21L2.646,11.374L4.046,6.698L4.048,6.691C4.199,6.202 4.461,5.755 4.812,5.383C5.163,5.013 5.594,4.727 6.072,4.549L7.813,3.884L7.818,3.882C8.183,3.746 8.585,3.74 8.954,3.865Z"),
                    pathFillType = PathFillType.EvenOdd,
                    fill = SolidColor(Color.Black),
                )
            }
        }.build().also { _themeFill = it }
    }

private var _themeFill: ImageVector? = null
