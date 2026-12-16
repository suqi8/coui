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

    /** First frame of pages that dropped the most frames when opened on a phone. */
    @Test
    fun pageOpen() {
        DEMO_PAGES.forEach { id -> benchmark("open_$id") { PageOpen { DemoPage(id) } } }
    }

    private companion object {
        val DEMO_PAGES = listOf(
            "date_time_picker",
            "context_menu",
            "badge",
            "marquee_text",
            "loading_button",
            "install_load_progress",
            "camera_lens_bar",
            "empty_state",
            "color_picker",
        )
    }
}
