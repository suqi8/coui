// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package benchmark

import App
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.AppSettings
import app.LocalAppSettings
import catalog.DemoCatalog
import catalog.DemoHostPage
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.CheckboxPreference
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import ui.AppPage
import ui.AppPageList
import ui.AppPageScaffold
import ui.AppTheme
import ui.ColorMode

/** The example app's theme and settings around a page, with the material blur on. */
@Composable
private fun BenchApp(content: @Composable () -> Unit) {
    val settings = remember { AppSettings() }
    AppTheme(colorMode = ColorMode.Light) {
        CompositionLocalProvider(LocalAppSettings provides settings, content = content)
    }
}

/** Two drags up the page, each followed by its fling, then two back down. */
private fun Driver.scrollUpAndDown() {
    val x = widthDp / 2
    repeat(2) {
        drag(x, fromY = heightDp * 0.8f, toY = heightDp * 0.3f, frames = 12)
        frames(60)
    }
    repeat(2) {
        drag(x, fromY = heightDp * 0.3f, toY = heightDp * 0.8f, frames = 12)
        frames(60)
    }
}

/** The example app's home page (catalog, floating navigation bar, top bar glow), scrolled. */
class HomeScroll : Scenario() {
    override val settleFrames = 120

    @Composable
    override fun Content() = App()

    override fun Driver.script() = scrollUpAndDown()
}

/** A settings page of mixed preference rows in cards under a collapsing top bar, scrolled. */
class SettingsScroll : Scenario() {
    @Composable
    override fun Content() = BenchApp { SettingsPage() }

    override fun Driver.script() = scrollUpAndDown()
}

@Composable
private fun SettingsPage() {
    val switches = remember { mutableStateListOf(*Array(SECTIONS) { it % 2 == 0 }) }
    val sliders = remember { mutableStateListOf(*Array(SECTIONS) { 0.5f }) }
    val dropdowns = remember { mutableStateListOf(*Array(SECTIONS) { 0 }) }
    val checks = remember { mutableStateListOf(*Array(SECTIONS) { false }) }
    AppPage(title = "Settings") {
        repeat(SECTIONS) { section ->
            item(key = section) {
                PreferenceCategory(title = "Section ${section + 1}")
                Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item {
                            SwitchPreference(
                                checked = switches[section],
                                onCheckedChange = { switches[section] = it },
                                title = "Switch ${section + 1}",
                                summary = "A summary under the title",
                            )
                        }
                        item { ArrowPreference(title = "Arrow ${section + 1}", summary = "Opens another page", onClick = {}) }
                        item {
                            OverlayDropdownPreference(
                                items = DROPDOWN_ITEMS,
                                selectedIndex = dropdowns[section],
                                title = "Dropdown ${section + 1}",
                                onSelectedIndexChange = { dropdowns[section] = it },
                            )
                        }
                        item {
                            SliderPreference(
                                value = sliders[section],
                                onValueChange = { sliders[section] = it },
                                title = "Slider ${section + 1}",
                            )
                        }
                        item {
                            CheckboxPreference(
                                title = "Checkbox ${section + 1}",
                                checked = checks[section],
                                onCheckedChange = { checks[section] = it },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A long list of rows, each its own lazy item, flung fast three times. */
class LongListFling : Scenario() {
    @Composable
    override fun Content() = BenchApp {
        AppPage(title = "Long list") {
            repeat(LONG_LIST_ROWS) { index ->
                item(key = index) {
                    ArrowPreference(
                        title = "Row ${index + 1}",
                        summary = if (index % 3 == 0) "Every third row has a summary" else null,
                        cardListPosition = cardListPositionOf(index, LONG_LIST_ROWS),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onClick = {},
                    )
                }
            }
        }
    }

    override fun Driver.script() {
        repeat(3) {
            drag(widthDp / 2, fromY = heightDp * 0.85f, toY = heightDp * 0.25f, frames = 6)
            frames(90)
        }
    }
}

/** A page with a blurred dialog shown and hidden three times. */
class DialogToggle : Scenario() {
    private var show by mutableStateOf(false)

    @Composable
    override fun Content() = BenchApp {
        AppPageScaffold(title = "Dialog") { scope ->
            AppPageList(scope) { filler() }
            OverlayDialog(
                show = show,
                title = "Delete 3 photos?",
                summary = "They stay in Recently deleted for 30 days.",
                onDismissRequest = { show = false },
            ) {
                DialogButtonBar(
                    negative = DialogButtonBarAction("Cancel") { show = false },
                    positive = DialogButtonBarAction("Delete") { show = false },
                )
            }
        }
    }

    override fun Driver.script() = toggle { show = it }
}

/** A page with a blurred bottom sheet of preference rows shown and hidden three times. */
class BottomSheetToggle : Scenario() {
    private var show by mutableStateOf(false)

    @Composable
    override fun Content() = BenchApp {
        AppPageScaffold(title = "Bottom sheet") { scope ->
            AppPageList(scope) { filler() }
            OverlayBottomSheet(show = show, title = "Options", onDismissRequest = { show = false }) {
                Card {
                    CardListGroup {
                        repeat(6) { index ->
                            item { SwitchPreference(checked = index % 2 == 0, onCheckedChange = {}, title = "Option ${index + 1}") }
                        }
                    }
                }
            }
        }
    }

    override fun Driver.script() = toggle { show = it }
}

/** A page with a blurred list popup opened and closed four times. */
class ListPopupToggle : Scenario() {
    private var show by mutableStateOf(false)

    @Composable
    override fun Content() = BenchApp {
        AppPageScaffold(title = "List popup") { scope ->
            AppPageList(scope) {
                item(key = "anchor") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TextButton(text = "Sort", onClick = { show = true })
                        OverlayListPopup(show = show, onDismissRequest = { show = false }) {
                            var selected by remember { mutableIntStateOf(0) }
                            ListPopupColumn {
                                repeat(POPUP_ROWS) { index ->
                                    DropdownImpl(
                                        item = remember(index) { DropdownItem(text = "Option ${index + 1}") },
                                        optionSize = POPUP_ROWS,
                                        isSelected = selected == index,
                                        index = index,
                                        onSelectedIndexChange = { selected = it },
                                    )
                                }
                            }
                        }
                    }
                }
                filler()
            }
        }
    }

    override fun Driver.script() = toggle(times = 4) { show = it }
}

/**
 * Composes [page] from nothing [PAGE_OPENS] times. Only the frame that first composes, measures and
 * draws the page is measured; closing it and the frames after are not.
 */
class PageOpen(private val page: @Composable () -> Unit) : Scenario() {
    private var shown by mutableStateOf(false)

    @Composable
    override fun Content() = BenchApp { if (shown) page() }

    override fun Driver.script() = repeat(PAGE_OPENS) {
        step { shown = true }
        unmeasured {
            frames(2)
            step { shown = false }
            frames(2)
        }
    }
}

/** A demo page of the example catalog, the way the catalog pushes it. */
@Composable
fun DemoPage(id: String) = DemoHostPage(demo = checkNotNull(DemoCatalog.byId(id)) { "No demo $id" }, onBack = {})

/** Shows ([set] true) and hides an overlay [times] times, letting each animation finish. */
private fun Driver.toggle(times: Int = 3, set: (Boolean) -> Unit) {
    repeat(times) {
        step { set(true) }
        frames(45)
        step { set(false) }
        frames(45)
    }
}

/** Page content behind an overlay, so the blur has something to sample. */
private fun LazyListScope.filler() {
    repeat(4) { section ->
        item(key = "filler$section") {
            PreferenceCategory(title = "Section ${section + 1}")
            Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                CardListGroup {
                    repeat(4) { index ->
                        item { ArrowPreference(title = "Row ${index + 1}", summary = "Summary", onClick = {}) }
                    }
                }
            }
        }
    }
}

private const val SECTIONS = 12
private const val LONG_LIST_ROWS = 400
private const val POPUP_ROWS = 6
private const val PAGE_OPENS = 4
private val DROPDOWN_ITEMS = listOf("Small", "Medium", "Large")
