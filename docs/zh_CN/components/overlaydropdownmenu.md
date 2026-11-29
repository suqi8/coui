---
title: OverlayDropdownMenu
requiresScaffoldHost: true
prerequisites:
  - 必须在 `Scaffold` 中使用以提供 `COUIPopupHost`
  - 未在 `Scaffold` 中使用将导致弹出内容无法渲染
  - 支持多个嵌套或并列的 `Scaffold`，无需额外配置
hostComponent: Scaffold
popupHost: COUIPopupHost
---

# OverlayDropdownMenu

`OverlayDropdownMenu` 是基于 `BasicComponent` 的封装，点击后会展开 `OverlayDropdownPopup`。与 `OverlayDropdownPreference` 不同，它不再持有单一的选中索引——选中状态完全保存在每个 `DropdownItem` 的 `selected` 与 `onClick` 上。适用于动作菜单、多选菜单，或弹出项之间不构成单选互斥关系的场景。

<div style="position: relative; height: 410px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../../compose/index.html?id=overlayDropdownMenu" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

::: danger 使用前提
此组件依赖 `Scaffold` 提供的 `COUIPopupHost` 以显示弹出内容。必须在 `Scaffold` 中使用，否则弹出内容无法正常渲染。
:::

## 引入

```kotlin
import io.github.suqi8.coui.kmp.menu.OverlayDropdownMenu
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
```

## 基本用法

传入单个 `DropdownEntry` 即可显示一个基础下拉菜单行：

```kotlin
var selectedIndex by remember { mutableStateOf(0) }
val entry = DropdownEntry(
    items = listOf("Option 1", "Option 2", "Option 3").mapIndexed { index, text ->
        DropdownItem(
            text = text,
            selected = selectedIndex == index,
            onClick = { selectedIndex = index },
        )
    }
)

Scaffold {
    OverlayDropdownMenu(
        title = "Dropdown Menu",
        entry = entry
    )
}
```

## 分组菜单

传入 `List<DropdownEntry>` 即可显示由分割线隔开的多个分组。`collapseOnSelection` 默认为 `entries.size <= 1`，多分组场景下选中后弹出框保持打开以便连续选择。

```kotlin
var sizeIndex by remember { mutableStateOf(0) }
var colorIndex by remember { mutableStateOf(0) }
val entries = listOf(
    DropdownEntry(
        items = listOf("Small", "Medium").mapIndexed { index, text ->
            DropdownItem(text = text, selected = sizeIndex == index, onClick = { sizeIndex = index })
        }
    ),
    DropdownEntry(
        items = listOf("Red", "Green", "Blue").mapIndexed { index, text ->
            DropdownItem(text = text, selected = colorIndex == index, onClick = { colorIndex = index })
        }
    )
)

Scaffold {
    OverlayDropdownMenu(
        title = "Grouped Menu",
        entries = entries,
        collapseOnSelection = false
    )
}
```

## 多选

选中状态保存在 `DropdownItem.selected` 上，可以同时选中多个条目，在每个条目的 `onClick` 中切换选中状态即可。

```kotlin
var selected by remember { mutableStateOf(setOf("A1", "B2")) }
val entries = listOf(
    DropdownEntry(
        items = listOf("A1", "A2").map { text ->
            DropdownItem(
                text = text,
                selected = text in selected,
                onClick = {
                    selected = if (text in selected) selected - text else selected + text
                }
            )
        }
    ),
    DropdownEntry(
        items = listOf("B1", "B2", "B3").map { text ->
            DropdownItem(
                text = text,
                selected = text in selected,
                onClick = {
                    selected = if (text in selected) selected - text else selected + text
                }
            )
        }
    )
)

Scaffold {
    OverlayDropdownMenu(
        title = "Multi Select Menu",
        entries = entries,
        collapseOnSelection = false
    )
}
```

## 带图标与摘要的选项

每个 `DropdownItem` 都可以在文本前显示图标，并在文本下方显示一行摘要。`icon` lambda 会收到一个预设尺寸的 `Modifier`，应将其应用到图标组件上。

```kotlin
val entry = DropdownEntry(
    items = listOf(
        DropdownItem(
            text = "Rename",
            summary = "Change the display name",
            icon = { modifier ->
                Icon(
                    modifier = modifier,
                    imageVector = COUIIcons.Rename,
                    contentDescription = null,
                )
            },
            onClick = { /* handle action */ },
        ),
        DropdownItem(text = "Delete", onClick = { /* handle action */ }),
    )
)

Scaffold {
    OverlayDropdownMenu(
        title = "Item Icons",
        entry = entry
    )
}
```

## 监听展开状态

```kotlin
var expanded by remember { mutableStateOf(false) }
val entry = DropdownEntry(
    items = listOf("Option 1", "Option 2", "Option 3").map { DropdownItem(text = it) }
)

Scaffold {
    OverlayDropdownMenu(
        title = "Observe Expanded",
        summary = if (expanded) "Expanded" else "Collapsed",
        entry = entry,
        onExpandedChange = { expanded = it }
    )
}
```

## 带提示槽的选项

`hint` 槽渲染在标题区块与选中指示图标之间，最大宽度 40dp，适合放红点、计数徽标或极短标签。与
ColorOS 一致，行被禁用时提示槽整体隐藏。

```kotlin
val entry = DropdownEntry(
    items = listOf(
        DropdownItem(text = "Inbox", hint = { Badge(count = 12) }),
        DropdownItem(text = "Updates", hint = { Badge() }),
        // 该行被禁用，因此徽标不会显示。
        DropdownItem(text = "Archive", hint = { Badge(count = 3) }, enabled = false),
    )
)

Scaffold {
    OverlayDropdownMenu(title = "Hints", entry = entry)
}
```

## 带自定义前置或后置内容的选项

`leadingContent` 位于图标与标题之间，`trailingContent` 位于标题之后、提示与状态图标之前。与固定 20dp 的 `icon` 槽不同，它们按自身宽度测量，上限 `DropdownDefaults.CustomContentMaxWidth`（80dp），并在行内垂直居中。内部的长文本请自行设置 `maxLines` 与 `overflow`。与 `hint` 不同，禁用行上它们仍会显示。

```kotlin
OverlayDropdownMenu(
    entry = DropdownEntry(
        items = listOf(
            DropdownItem(text = "Main", leadingContent = { TagView(text = "Default") }),
            DropdownItem(text = "Mirror", trailingContent = { TagView(text = "New") }),
        ),
    ),
    title = "Source",
)
```

## 分组标题

`DropdownEntry` 可声明 `title`，渲染为该分组各项之上的不可点击标题行（12sp 中等字重、次级标签
色、最多 2 行）。分组标题与已有的分组分割线可以共存。

```kotlin
val entries = listOf(
    DropdownEntry(
        title = "Sort by",
        items = listOf("Name", "Date modified").map { DropdownItem(text = it) }
    ),
    DropdownEntry(
        title = "Order",
        items = listOf("Ascending", "Descending").map { DropdownItem(text = it) }
    )
)

Scaffold {
    OverlayDropdownMenu(title = "Group Headers", entries = entries)
}
```

## 警示项

设置 `alert = true` 可将某项标记为危险操作，其标题使用错误色而非常规标签色；被禁用的警示项仍回退
到禁用色。

```kotlin
val entry = DropdownEntry(
    items = listOf(
        DropdownItem(text = "Rename"),
        DropdownItem(text = "Delete", alert = true),
    )
)

Scaffold {
    OverlayDropdownMenu(title = "Alert Item", entry = entry)
}
```

## 组件状态

### 禁用状态

```kotlin
OverlayDropdownMenu(
    title = "Disabled Menu",
    summary = "This menu is currently unavailable",
    entry = DropdownEntry(items = listOf(DropdownItem(text = "Option 1"))),
    enabled = false
)
```

当所有 `DropdownEntry` 都不包含任何条目时，菜单也会被隐式禁用。

### 禁用部分选项

通过 `DropdownItem.enabled` 可以禁用单个选项，通过 `DropdownEntry.enabled` 可以禁用整个分组。禁用的行会置灰并忽略点击。

```kotlin
val entries = listOf(
    DropdownEntry(
        items = listOf(
            DropdownItem(text = "Available option"),
            DropdownItem(text = "Unavailable option", enabled = false),
        )
    ),
    DropdownEntry(
        items = listOf(DropdownItem(text = "Whole group disabled")),
        enabled = false
    )
)

Scaffold {
    OverlayDropdownMenu(
        title = "Partially Disabled",
        entries = entries
    )
}
```

## 交互

该行遵循 COUI 17 `COUIMenuPreference` / `COUIClickSelectMenu`：

- **在手指处弹出**：记录按下点（`PreciseClickHelper`），菜单在该点处弹出，而不是贴着行的边缘。无障碍点击没有触点，退回以整行定位。
- **软键盘**：键盘显示时，点击会先收起键盘，100ms 后（窗口高度不小于 840dp 时为 240ms）再弹出菜单，使菜单按最终窗口定位。
- **锚点行**：菜单显示期间该行的悬停层保持锁定（`COUIPopupListWindow.setAnchorHoveredState`），菜单开始退出时即释放。
- **箭头**：上下箭头为 `couiColorLabelTertiary`，行禁用时为 `couiColorLabelQuaternary`。

## 属性

### OverlayDropdownMenu 属性（Entries 重载）

| 属性名               | 类型                      | 说明                                                                                        | 默认值                                | 是否必须 |
| -------------------- | ------------------------- | ------------------------------------------------------------------------------------------- | ------------------------------------- | -------- |
| entries              | List\<DropdownEntry>      | 由分割线隔开的下拉选项分组                                                                  | -                                     | 是       |
| title                | String                    | 菜单行的标题                                                                                | -                                     | 是       |
| modifier             | Modifier                  | 应用于组件的修饰符                                                                          | Modifier                              | 否       |
| titleColor           | BasicComponentColors      | 标题文本的颜色配置                                                                          | BasicComponentDefaults.titleColor()   | 否       |
| summary              | String?                   | 菜单的摘要说明                                                                              | null                                  | 否       |
| summaryColor         | BasicComponentColors      | 摘要文本的颜色配置                                                                          | BasicComponentDefaults.summaryColor() | 否       |
| dropdownColors       | DropdownColors            | 下拉选项的颜色配置                                                                          | DropdownDefaults.dropdownColors()     | 否       |
| startAction          | @Composable (() -> Unit)? | 左侧显示的自定义内容                                                                        | null                                  | 否       |
| bottomAction         | @Composable (() -> Unit)? | 底部显示的自定义内容                                                                        | null                                  | 否       |
| insideMargin         | PaddingValues             | 组件内部内容的边距                                                                          | BasicComponentDefaults.InsideMargin   | 否       |
| maxHeight            | Dp?                       | 下拉菜单的最大高度                                                                          | null                                  | 否       |
| enabled              | Boolean                   | 组件是否可交互                                                                              | true                                  | 否       |
| renderInRootScaffold | Boolean                   | 是否在根（最外层）Scaffold 中渲染弹窗。为 true 时，弹窗覆盖全屏。为 false 时，在当前 Scaffold 的范围内渲染并进行位置补偿 | true | 否 |
| collapseOnSelection  | Boolean                   | 每次选中后是否关闭弹出框                                                                    | entries.size <= 1                     | 否       |
| onExpandedChange     | ((Boolean) -> Unit)?      | 展开状态变化时的回调                                                                        | null                                  | 否       |

### Entry 重载属性

| 属性名              | 类型          | 说明                 | 默认值 | 是否必须 |
| ------------------- | ------------- | -------------------- | ------ | -------- |
| entry               | DropdownEntry | 单个下拉选项分组     | -      | 是       |
| collapseOnSelection | Boolean       | 选中后是否关闭弹出框 | true   | 否       |

其余参数与上方 entries 重载完全一致。

### DropdownEntry 属性

| 属性名  | 类型                | 说明                                                                              | 默认值 | 是否必须 |
| ------- | ------------------- | --------------------------------------------------------------------------------- | ------ | -------- |
| items   | List\<DropdownItem> | 此分组中显示的条目                                                                | -      | 是       |
| enabled | Boolean             | 此分组是否启用。为 false 时禁用整组条目；为 true 时仍会遵循每个条目的 enabled 状态 | true   | 否       |
| title | String?             | 可选的不可点击分组标题，渲染在各项之上（12sp 中等字重、次级标签色、最多 2 行） | null   | 否       |
| horizontal    | Boolean             | 是否作为 COUI 17 横向条目行（最多 5 个纯图标或 3 个图标+文字），仅弹窗模式，后接分组分割线 | false | 否 |

### DropdownItem 属性

| 属性名   | 类型                              | 说明                         | 默认值 | 是否必须 |
| -------- | --------------------------------- | ---------------------------- | ------ | -------- |
| text     | String                            | 选项显示的文本               | -      | 是       |
| enabled  | Boolean                           | 选项是否可点击，禁用时置灰   | true   | 否       |
| selected | Boolean                           | 选项是否处于选中状态         | false  | 否       |
| onClick  | (() -> Unit)?                     | 点击选项时触发的回调         | null   | 否       |
| icon     | @Composable ((Modifier) -> Unit)? | 显示在选项文本前的图标       | null   | 否       |
| summary  | String?                           | 显示在选项文本下方的摘要文本 | null   | 否       |
| children | List\<DropdownItem>?              | 可选的子菜单项；仅级联变体   | null   | 否       |
| hint | @Composable (() -> Unit)?         | 可选的尾部提示槽（徽标、红点、短计数），显示在选中指示图标之前，最大宽度 40dp。行被禁用时整体隐藏 | null   | 否       |
| alert | Boolean                           | 是否为警示（危险）项；其标题使用错误色 | false  | 否       |
| stateIcon | ImageVector? | 尾部 24dp 状态槽中的自定义图标。无论该项是否选中都会显示，并替代选中对勾；子菜单触发项仍显示子菜单指示图标。着色同对勾：选中时为 `DropdownColors.selectedIndicatorColor`，否则为 `submenuIndicatorColor`；仅弹出模式 | null | 否 |
| dismissOnClick | Boolean? | 点击该项后是否关闭弹出菜单。`null` 跟随菜单的 `collapseOnSelection`；`false` 点击后保持打开（切换类），`true` 点击后关闭（执行类）。先执行 `onClick`。子菜单触发项忽略此值；仅弹出模式 | null | 否 |
| leadingContent | @Composable (() -> Unit)? | 图标与标题之间的自定义内容（`TagView`、头像、徽标），按自身宽度测量，上限 `DropdownDefaults.CustomContentMaxWidth`（80dp），与标题间距 8dp；仅弹出模式 | null | 否 |
| trailingContent | @Composable (() -> Unit)? | 标题之后、提示与状态图标之前的自定义内容，测量方式同 `leadingContent`；与 `hint` 不同，禁用行上仍显示；仅弹出模式 | null | 否 |

### DropdownColors 属性

| 属性名                 | 类型  | 说明             |
| ---------------------- | ----- | ---------------- |
| contentColor           | Color | 选项标题颜色     |
| summaryColor           | Color | 选项摘要颜色     |
| containerColor         | Color | 选项背景颜色     |
| selectedContentColor   | Color | 选中项标题颜色   |
| selectedSummaryColor   | Color | 选中项摘要颜色   |
| selectedContainerColor | Color | 选中项背景颜色   |
| selectedIndicatorColor | Color | 选中指示图标颜色 |
| disabledContentColor | Color | 禁用项标题颜色 |
| alertContentColor | Color | 警示项标题颜色 |
| headerColor | Color | 分组标题行的标题颜色 |
| submenuIndicatorColor  | Color | 子菜单收起时指示器的颜色                |
