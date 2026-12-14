// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0

package io.github.suqi8.coui.kmp.icon.extended

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.icon.COUIIcons

/** SettingsFill: the selected, filled form of [Settings] (the gear filled, the centre circle cut out). */
val COUIIcons.SettingsFill: ImageVector
    get() {
        _settingsFill?.let { return it }
        return ImageVector.Builder(
            name = "SettingsFill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = addPathNodes("M4.874,4.952L5.94,5.258C6.543,5.431 7.234,5.284 7.893,4.901C8.558,4.516 9.041,3.985 9.192,3.378L9.46,2.303C9.573,1.85 9.947,1.485 10.435,1.414C10.946,1.339 11.469,1.3 12,1.3C12.532,1.3 13.054,1.339 13.566,1.414C14.054,1.485 14.428,1.85 14.541,2.303L14.808,3.378C14.959,3.985 15.443,4.516 16.107,4.901C16.767,5.284 17.458,5.431 18.061,5.258L19.127,4.952C19.576,4.823 20.077,4.964 20.383,5.35C21.031,6.165 21.563,7.078 21.952,8.062C22.134,8.521 22.005,9.026 21.669,9.351L20.871,10.121C20.419,10.557 20.2,11.235 20.2,12C20.2,12.765 20.419,13.443 20.871,13.879L21.669,14.649C22.005,14.974 22.134,15.479 21.952,15.938C21.563,16.922 21.031,17.835 20.383,18.65C20.077,19.036 19.576,19.177 19.127,19.048L18.061,18.742C17.458,18.569 16.767,18.716 16.107,19.099C15.443,19.484 14.959,20.015 14.808,20.622L14.541,21.697C14.428,22.15 14.054,22.515 13.565,22.586C13.054,22.661 12.532,22.7 12,22.7C11.469,22.7 10.946,22.661 10.435,22.586C9.947,22.515 9.573,22.15 9.46,21.697L9.192,20.622C9.041,20.015 8.558,19.484 7.893,19.099C7.234,18.716 6.543,18.569 5.94,18.742L4.874,19.048C4.425,19.177 3.924,19.036 3.617,18.65C2.97,17.835 2.438,16.922 2.048,15.938C1.867,15.479 1.995,14.974 2.331,14.649L3.13,13.878C3.581,13.443 3.8,12.765 3.8,12C3.8,11.235 3.581,10.557 3.13,10.122L2.331,9.351C1.995,9.026 1.867,8.521 2.048,8.062C2.438,7.078 2.97,6.165 3.617,5.35C3.924,4.964 4.425,4.823 4.874,4.952ZM7.3,12C7.3,9.404 9.405,7.3 12,7.3C14.596,7.3 16.7,9.404 16.7,12C16.7,14.596 14.596,16.7 12,16.7C9.405,16.7 7.3,14.596 7.3,12Z"),
                pathFillType = PathFillType.EvenOdd,
                fill = SolidColor(Color.Black),
            )
        }.build().also { _settingsFill = it }
    }

private var _settingsFill: ImageVector? = null
