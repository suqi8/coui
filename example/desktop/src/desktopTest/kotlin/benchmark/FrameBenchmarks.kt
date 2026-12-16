// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package benchmark

import kotlin.test.Test

/**
 * UI-thread frame cost of typical COUI screens. Run with
 * `./gradlew :example:desktop:desktopTest -Pbenchmark`; see the task in build.gradle.kts.
 */
class FrameBenchmarks {
    @Test
    fun homeScroll() {
        benchmark("homeScroll") { HomeScroll() }
    }

    @Test
    fun settingsScroll() {
        benchmark("settingsScroll") { SettingsScroll() }
    }

    @Test
    fun longListFling() {
        benchmark("longListFling") { LongListFling() }
    }

    @Test
    fun dialogToggle() {
        benchmark("dialogToggle") { DialogToggle() }
    }

    @Test
    fun bottomSheetToggle() {
        benchmark("bottomSheetToggle") { BottomSheetToggle() }
    }

    @Test
    fun listPopupToggle() {
        benchmark("listPopupToggle") { ListPopupToggle() }
    }
}
