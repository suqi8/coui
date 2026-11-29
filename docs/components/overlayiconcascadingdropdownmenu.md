---
title: OverlayIconCascadingDropdownMenu
requiresScaffoldHost: true
prerequisites:
  - Must be used within `Scaffold` to provide `COUIPopupHost`
  - Using outside `Scaffold` will cause popup content not to render
  - Multiple nested or side-by-side `Scaffold`s are supported without extra configuration
hostComponent: Scaffold
popupHost: COUIPopupHost
---

# OverlayIconCascadingDropdownMenu

`OverlayIconCascadingDropdownMenu` is an `IconButton` wrapper that opens an `OverlayCascadingListPopup` when clicked. It is intended for toolbar action slots — such as the actions area of `TopAppBar` — where a single icon needs to expand into a menu that contains submenus. Items whose `DropdownItem.children` is non-empty become submenu triggers; cascading depth is limited to **2**.

<div style="position: relative; height: 410px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../compose/index.html?id=overlayIconCascadingDropdownMenu" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

::: danger Prerequisite
This component depends on `Scaffold` providing `COUIPopupHost` to render popup content. It must be used within `Scaffold`, otherwise popup content will not render correctly.
:::

## Import

```kotlin
import io.github.suqi8.coui.kmp.menu.OverlayIconCascadingDropdownMenu
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
```

## Basic Usage

Place `OverlayIconCascadingDropdownMenu` in the `actions` slot of a `TopAppBar` (or `SmallTopAppBar`). Top-level items with non-empty `children` render a chevron and expand inline on click.

```kotlin
var sortIndex by remember { mutableStateOf(0) }
var viewIndex by remember { mutableStateOf(0) }
var filterIndex by remember { mutableStateOf(0) }

val sortLabels = listOf("Sort by capture date", "Sort by date added")
val viewLabels = listOf("Group by date", "Compact")
val filterLabels = listOf("All items", "Camera album")

val entries = listOf(
    DropdownEntry(
        items = sortLabels.mapIndexed { idx, label ->
            DropdownItem(
                text = label,
                selected = sortIndex == idx,
                onClick = { sortIndex = idx },
            )
        },
    ),
    DropdownEntry(
        items = listOf(
            DropdownItem(
                text = "View mode",
                children = viewLabels.mapIndexed { idx, label ->
                    DropdownItem(
                        text = label,
                        selected = viewIndex == idx,
                        onClick = { viewIndex = idx },
                    )
                },
            ),
            DropdownItem(
                text = "Filter",
                children = filterLabels.mapIndexed { idx, label ->
                    DropdownItem(
                        text = label,
                        selected = filterIndex == idx,
                        onClick = { filterIndex = idx },
                    )
                },
            ),
        ),
    ),
)

Scaffold(
    topBar = {
        SmallTopAppBar(
            title = "Library",
            actions = {
                OverlayIconCascadingDropdownMenu(entries = entries) {
                    Icon(imageVector = COUIIcons.Tune, contentDescription = "Adjust")
                }
            }
        )
    }
) { padding ->
    // page content
}
```

## Single Entry Overload

When you only need one group of items, use the entry overload to skip the surrounding `listOf(...)`.

```kotlin
val entry = DropdownEntry(
    items = listOf(
        DropdownItem(
            text = "View mode",
            children = listOf(
                DropdownItem(text = "Group by date", onClick = { /* ... */ }),
                DropdownItem(text = "Compact", onClick = { /* ... */ }),
            ),
        ),
        DropdownItem(text = "Refresh", onClick = { /* ... */ }),
    ),
)

Scaffold {
    OverlayIconCascadingDropdownMenu(entry = entry) {
        Icon(imageVector = COUIIcons.Tune, contentDescription = "Adjust")
    }
}
```

## Component States

### Disabled State

```kotlin
OverlayIconCascadingDropdownMenu(
    entry = DropdownEntry(items = listOf(DropdownItem(text = "Option 1"))),
    enabled = false,
) {
    Icon(imageVector = COUIIcons.MoreCircle, contentDescription = "More")
}
```

The menu is also implicitly disabled when no `DropdownEntry` contains any items.

### Disabled Items

Individual items can be disabled via `DropdownItem.enabled`, and an entire group via `DropdownEntry.enabled`. A disabled submenu trigger is grayed out and does not expand its `children`.

```kotlin
val entry = DropdownEntry(
    items = listOf(
        DropdownItem(
            text = "View mode",
            enabled = false,
            children = listOf(
                DropdownItem(text = "Group by date"),
                DropdownItem(text = "Compact"),
            ),
        ),
        DropdownItem(text = "Refresh", onClick = { /* handle action */ }),
    )
)

Scaffold {
    OverlayIconCascadingDropdownMenu(entry = entry) {
        Icon(imageVector = COUIIcons.Tune, contentDescription = "Adjust")
    }
}
```

::: tip Cascading Depth
Cascading depth is capped at 2. Items at the secondary level cannot have their own `children`; deeper trees are ignored, and a warning is logged once when such a submenu is expanded.
:::

## Interaction

Like the COUI 17 toolbar overflow button, the icon button plays its normal press and release when tapped and is not held while the menu is showing: `COUIPopupListWindow.setAnchorHoveredState` only locks list-row anchors.

## Properties

### OverlayIconCascadingDropdownMenu Properties (Entries Overload)

| Property Name        | Type                      | Description                                                                                                                                                                  | Default Value                       | Required |
| -------------------- | ------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------- | -------- |
| entries              | List\<DropdownEntry>      | Dropdown entry groups; top-level items with non-empty `children` become submenu triggers                                                                                     | -                                   | Yes      |
| modifier             | Modifier                  | Modifier applied to the wrapping `Box`                                                                                                                                       | Modifier                            | No       |
| enabled              | Boolean                   | Whether the icon button is interactive                                                                                                                                       | true                                | No       |
| maxHeight            | Dp?                       | Maximum height of either side of the cascading popup                                                                                                                         | null                                | No       |
| dropdownColors       | DropdownColors            | Color configuration for dropdown items                                                                                                                                       | DropdownDefaults.dropdownColors()   | No       |
| renderInRootScaffold | Boolean                   | Whether to render the popup in the root (outermost) Scaffold. When true, the popup covers the full screen. When false, it renders within the current Scaffold's bounds with position compensation | true | No |
| collapseOnSelection  | Boolean                   | Whether to close the popup after a leaf is selected                                                                                                                          | true                                | No       |
| onExpandedChange     | ((Boolean) -> Unit)?      | Callback when the expanded state changes                                                                                                                                     | null                                | No       |
| backgroundColor      | Color                     | Background color of the underlying `IconButton`                                                                                                                              | Color.Unspecified                   | No       |
| cornerRadius         | Dp                        | Corner radius of the underlying `IconButton`                                                                                                                                 | IconButtonDefaults.CornerRadius     | No       |
| minHeight            | Dp                        | Minimum height of the underlying `IconButton`                                                                                                                                | IconButtonDefaults.MinHeight        | No       |
| minWidth             | Dp                        | Minimum width of the underlying `IconButton`                                                                                                                                 | IconButtonDefaults.MinWidth         | No       |
| content              | @Composable () -> Unit    | The icon (or other composable) shown inside the button                                                                                                                       | -                                   | Yes      |

### Entry Overload Properties

| Property Name       | Type          | Description                                                          | Default Value | Required |
| ------------------- | ------------- | -------------------------------------------------------------------- | ------------- | -------- |
| entry               | DropdownEntry | Single dropdown entry group                                          | -             | Yes      |
| collapseOnSelection | Boolean       | Whether to close the popup after a leaf is selected                  | true          | No       |

All other parameters are identical to the entries overload above.

### DropdownEntry Properties

| Property Name | Type                | Description                                                                                            | Default Value | Required |
| ------------- | ------------------- | ------------------------------------------------------------------------------------------------------ | ------------- | -------- |
| items         | List\<DropdownItem> | Items shown in this dropdown group                                                                     | -             | Yes      |
| enabled       | Boolean             | Whether this group is enabled. False disables all items; true still respects each item's enabled state | true          | No       |
| title         | String?             | Optional non-clickable group header rendered above the items (12sp medium, secondary label, max 2 lines) | null          | No       |
| horizontal    | Boolean             | Render the group as the COUI 17 row of horizontal items (up to 5 icons, or 3 icons with labels); popup mode only, always followed by a divider | false | No |

### DropdownItem Properties

| Property Name | Type                              | Description                                                                                                                       | Default Value | Required |
| ------------- | --------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- | ------------- | -------- |
| text          | String                            | Text shown for the item                                                                                                           | -             | Yes      |
| enabled       | Boolean                           | Whether the item can be clicked. Disabled items are gray                                                                          | true          | No       |
| selected      | Boolean                           | Whether the item is selected                                                                                                      | false         | No       |
| onClick       | (() -> Unit)?                     | Callback invoked when the item is clicked. Ignored when `children` is non-empty (the click expands the submenu instead)            | null          | No       |
| icon          | @Composable ((Modifier) -> Unit)? | Icon shown before the item text                                                                                                   | null          | No       |
| summary       | String?                           | Summary text shown below the item text                                                                                            | null          | No       |
| children      | List\<DropdownItem>?              | Optional submenu items; only the cascading variants render these as a submenu (depth limited to 2)                                | null          | No       |
| hint          | @Composable (() -> Unit)?         | Optional trailing hint slot (badge, red dot, short count) shown before the selection indicator, width-capped at 40dp. Hidden entirely while the row is disabled | null          | No       |
| alert         | Boolean                           | Whether this is an alert (destructive) item; its title uses the error color | false         | No       |
| stateIcon | ImageVector? | Custom icon in the 24dp trailing state slot. Shown whether or not the item is selected and replaces the selection check; a submenu trigger keeps its indicator. Tinted like the check: `DropdownColors.selectedIndicatorColor` while selected, `submenuIndicatorColor` otherwise; popup mode only | null | No |
| dismissOnClick | Boolean? | Whether clicking this item dismisses the popup menu. `null` follows the menu's `collapseOnSelection`; `false` keeps the menu open (toggles), `true` closes it (commands). `onClick` runs first. Ignored by submenu triggers; popup mode only | null | No |
| leadingContent | @Composable (() -> Unit)? | Content between the icon and the text (a `TagView`, an avatar, a badge), measured at its own width up to `DropdownDefaults.CustomContentMaxWidth` (80dp) with an 8dp gap before the title; popup mode only | null | No |
| trailingContent | @Composable (() -> Unit)? | Content after the title and before the hint and state icon, measured like `leadingContent`; unlike `hint` it stays visible on a disabled row; popup mode only | null | No |

### DropdownColors Properties

| Property Name          | Type  | Description                             |
| ---------------------- | ----- | --------------------------------------- |
| contentColor           | Color | Color of the option title               |
| summaryColor           | Color | Color of the option summary             |
| containerColor         | Color | Background color of the option          |
| selectedContentColor   | Color | Title color of the selected option      |
| selectedSummaryColor   | Color | Summary color of the selected option    |
| selectedContainerColor | Color | Background color of the selected option |
| selectedIndicatorColor | Color | Color of the selected indicator icon    |
| disabledContentColor   | Color | Title color of a disabled option        |
| alertContentColor      | Color | Title color of an alert option          |
| headerColor            | Color | Title color of a group header row       |
| submenuIndicatorColor  | Color | Indicator color while the sub menu is closed |
