# TopAppBar

`TopAppBar` 是 COUI 中的顶部应用栏组件，用于在界面顶部提供导航、标题和操作按钮。支持大标题模式和普通模式，以及滚动时的动态效果。

此组件通常与 `Scaffold` 组件结合使用，以便在应用程序的不同页面中保持一致的布局和行为。

<div style="position: relative; height: 300px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../../compose/index.html?id=topAppBar" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

## 引入

```kotlin
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchSlot
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.topAppBarSearchContent
import io.github.suqi8.coui.kmp.basic.topAppBarSearchResults
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarState
```

## 基本用法

### 小标题顶部栏

```kotlin
Scaffold(
    topBar = {
        SmallTopAppBar(
            title = "标题",
            navigationIcon = {
                IconButton(onClick = { /* 处理点击事件 */ }) {
                    Icon(COUIIcons.Back, contentDescription = "返回")
                }
            },
            actions = {
                IconButton(onClick = { /* 处理点击事件 */ }) {
                    Icon(COUIIcons.More, contentDescription = "更多")
                }
            }
        )
    }
)
```

### 大标题顶部栏

```kotlin
Scaffold(
    topBar = {
        TopAppBar(
            title = "标题",
            largeTitle = "大标题", // 如果不指定，将使用 title 的值
            navigationIcon = {
                IconButton(onClick = { /* 处理点击事件 */ }) {
                    Icon(COUIIcons.Back, contentDescription = "返回")
                }
            },
            actions = {
                IconButton(onClick = { /* 处理点击事件 */ }) {
                    Icon(COUIIcons.More, contentDescription = "更多")
                }
            }
        )
    }
)
```

`SmallTopAppBar` 是独立的 COUI 工具栏，标题使用 `TextAppearance.COUI.Toolbar.SecondTitle`（18dp、中等字重）；可折叠的 `TopAppBar` 折叠后标题为 24dp。

### 居中标题

`centerTitle = true` 让 `SmallTopAppBar` 的标题和副标题居中（COUI `setIsTitleCenterStyle`）。能在导航图标与操作按钮之间对称放下时以整条栏居中，否则在两者之间剩余的空间内居中：

```kotlin
SmallTopAppBar(
    title = "标题",
    centerTitle = true,
    navigationIcon = { /* ... */ },
    actions = {
        ToolbarTextButton(text = "完成", onClick = { /* 处理点击事件 */ })
    }
)
```

### 文字按钮与红点

在 `actions` 中放 `ToolbarTextButton` 即为文字菜单项（宽 60–104dp，14dp 主题色文字）。`IconButton` 通过 `redDot` 显示红点（`0` 为纯红点，正数为数字）；参见 [IconButton](./iconbutton)。

### 带副标题

两种顶部栏都可以在标题下方显示副标题。`SmallTopAppBar` 的副标题为 13dp（`coui_toolbar_subtitle_text_size`），两行一起在 52dp 的工具栏里居中。可折叠的 `TopAppBar` 中副标题默认随折叠渐隐；设置 `hideSubtitleOnCollapse = false` 可让其保持可见并滑入折叠栏标题下方，此时折叠标题由 24dp 缩为 18dp：

```kotlin
TopAppBar(
    title = "标题",
    largeTitle = "大标题",
    subtitle = "副标题",
    hideSubtitleOnCollapse = false
)
```

### 标题下方的搜索胶囊

`TopAppBarSearchSlot` 是静态的搜索胶囊行，只用于点击后跳转别处（例如单独的搜索页）的胶囊；可输入的搜索请用 `TopAppBarSearchBar`（见“原地搜索”）。把它放进 `bottomContent`：它排出一行 52dp（`coui_search_view_height`）、带 16dp 页边距的区域，并随展开态标题区域一起折叠收起。通过具名参数 `inputField` 直接放一个 `InputField`；不要在里面再包一整个 `SearchBar`，因为槽位已经为胶囊留了 16dp 边距，搜索栏会再叠加一层自己的边距：

```kotlin
var query by remember { mutableStateOf("") }

TopAppBar(
    title = "设置",
    bottomContent = {
        TopAppBarSearchSlot(
            inputField = {
                InputField(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { /* 处理搜索 */ },
                    expanded = false,
                    onExpandedChange = { /* 打开搜索页 */ },
                    label = "搜索"
                )
            }
        )
    }
)
```

### 原地搜索

标题下方可输入的搜索都原地进行，并像 COUI 17 设置首页一样与顶栏联动：点击胶囊后它进入编辑态并出现取消按钮，大标题缩小到 80%、淡出并上移，工具栏向上滚走，搜索栏升到状态栏正下方（`HomepageImpl.animToEdit`，response 0.35、无回弹的弹簧）。在 `bottomContent` 里放 `TopAppBarSearchBar`（它自带 52dp 的行和页边距，所以不要再套 `TopAppBarSearchSlot`），并把同一个 `TopAppBarSearchState` 传给顶栏。用 `Modifier.topAppBarSearchContent` 淡出页面，用 `Modifier.topAppBarSearchResults` 让结果在独立的列表里进入：结果一边淡入一边上移 108dp。取消和系统返回都会退出搜索并清空查询。与设置首页一致（`COUISearchBar.setNoShadowInNormalState`），搜索胶囊停在页面里时没有投影：投影在搜索动画的最后 20% 渐入，顶栏上滑超过一半后则随折叠比例出现。`TopAppBarSearchSlot` 只用于点击后跳转别处的胶囊。

```kotlin
var searching by rememberSaveable { mutableStateOf(false) }
var query by rememberSaveable { mutableStateOf("") }
val searchState = rememberTopAppBarSearchState(active = searching)
val pageListState = rememberLazyListState()

Scaffold(
    topBar = {
        TopAppBar(
            title = "Settings",
            scrollBehavior = scrollBehavior,
            searchState = searchState,
            bottomContent = {
                TopAppBarSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    expanded = searching,
                    onExpandedChange = {
                        searching = it
                        if (!it) query = ""
                    },
                    cancelText = "Cancel",
                    label = "Search"
                )
            }
        )
    }
) { padding ->
    Box(Modifier.fillMaxSize()) {
        if (searchState.isContentVisible) {
            LazyColumn(
                modifier = Modifier.topAppBarSearchContent(searchState),
                state = pageListState,
                contentPadding = padding
            ) { /* The page */ }
        }
        if (searchState.isResultsVisible) {
            LazyColumn(
                modifier = Modifier.topAppBarSearchResults(searchState),
                contentPadding = padding
            ) { /* The results for query */ }
        }
    }
}
```

## 大标题顶部栏滚动行为（使用脚手架）

TopAppBar 支持随内容滚动时改变其显示状态：

```kotlin
val scrollBehavior = COUIScrollBehavior()

Scaffold(
    topBar = {
        TopAppBar(
            title = "标题",
            largeTitle = "大标题", // 如果不指定，将使用 title 的值
            scrollBehavior = scrollBehavior
        )
    }
) { paddingValues ->
    // 内容区域需要考虑 padding
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            // 如需添加越界回弹效果，则应在绑定滚动行为之前添加
            .overScrollVertical()
            // 绑定 TopAppBar 滚动事件
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        // 直接传入脚手架给的 padding：列表在布局阶段读取它，与折叠中的顶栏同一帧移动。
        // 把 calculateTopPadding() 复制进新的 PaddingValues 会在组合阶段读取，内容会落后一帧。
        contentPadding = paddingValues
    ) {
        // 列表内容
    }
}
```

### 动效

`COUIScrollBehavior` 按 COUI 17 可折叠顶栏的方式移动顶栏：

- **跟随弹簧**：每一步滚动立即改变 `TopAppBarState.heightOffset`，顶栏则绘制在 `TopAppBarState.displayedHeightOffset`，以临界阻尼弹簧追随它（折叠时 response 0.2s，展开时 0.1s），栏下按 padding 排布的内容随之移动。传 `followScroll = false` 则顶栏直接绘制在滚动位置。
- **吸附**：滚动或惯性滑动结束时停在展开与折叠之间的顶栏，弹回较近的一端（`TopAppBarDefaults.SnapAnimationSpec`，response 0.25，无回弹）。
- **拖动**：顶栏未完全折叠时可直接拖动顶栏本身，以 0.15s 弹簧跟手，松手后吸附。
- **标题切换**：新的 `title` / `largeTitle` 交叉淡入（两路透明度都用 response 0.2 的弹簧），`SmallTopAppBar` 同样如此。

需要与顶栏同步移动的绘制请读 `displayedHeightOffset`，不要读 `heightOffset`。

## 自定义样式

### 自定义颜色

```kotlin
TopAppBar(
    title = "标题",
    color = COUITheme.colorScheme.primary,
    titleColor = COUITheme.colorScheme.onPrimary,
    largeTitleColor = COUITheme.colorScheme.onPrimary
)
```

### 自定义内容边距

默认情况下标题、导航图标与操作按钮的边距像 COUI 一样随栏宽分档：紧凑窗口 16dp、中等窗口 24dp、展开窗口 40dp（`TopAppBarDefaults.horizontalPadding`）。传入具体值即可固定：

```kotlin
TopAppBar(
    title = "标题",
    titlePadding = 32.dp
)
```

### 自定义图标边距

```kotlin
TopAppBar(
    title = "标题",
    navigationIconPadding = 12.dp,
    actionIconPadding = 12.dp
)
```

## 属性

### TopAppBar 属性

| 属性名                     | 类型                            | 说明                           | 默认值                            | 是否必须 |
| -------------------------- | ------------------------------- | ------------------------------ | --------------------------------- | -------- |
| title                      | String                          | 顶部栏标题                     | -                                 | 是       |
| modifier                   | Modifier                        | 应用于顶部栏的修饰符           | Modifier                          | 否       |
| color                      | Color                           | 顶部栏背景颜色                 | COUITheme.colorScheme.backgroundWithCard    | 否       |
| titleColor                 | Color                           | 折叠时小标题文字颜色           | COUITheme.colorScheme.labelPrimary  | 否       |
| largeTitle                 | String                          | 大标题文本                     | title                             | 否       |
| largeTitleColor            | Color                           | 展开时大标题文字颜色           | COUITheme.colorScheme.labelPrimary  | 否       |
| subtitle                   | String                          | 显示在标题栏下方的副标题文本   | ""                                | 否       |
| subtitleColor              | Color                           | 副标题文字颜色                 | COUITheme.colorScheme.labelSecondaryVariant  | 否       |
| dividerColor               | Color                           | 折叠时显现的底部细分割线颜色   | COUITheme.colorScheme.divider | 否       |
| navigationIcon             | @Composable () -> Unit          | 导航图标区域的可组合函数       | {}                                | 否       |
| actions                    | @Composable RowScope.() -> Unit | 操作按钮区域的可组合函数（建议使用 24dp 图标） | {}                                | 否       |
| scrollBehavior             | ScrollBehavior?                 | 控制顶部栏滚动行为             | null                              | 否       |
| defaultWindowInsetsPadding | Boolean                         | 是否应用默认窗口边距           | true                              | 否       |
| showDivider                | Boolean                         | 是否绘制随折叠渐显的底部细分割线；设置了 `glow` 时始终隐藏 | true                              | 否       |
| hideSubtitleOnCollapse     | Boolean                         | 副标题是否随折叠渐隐；为 false 时保持不透明并滑入折叠栏标题下方，折叠标题为 18dp | true                              | 否       |
| titlePadding          | Dp                              | 水平内容边距；未指定时随栏宽分档（16 / 24 / 40dp） | Dp.Unspecified | 否       |
| navigationIconPadding      | Dp                              | 导航图标的起始边距；未指定时随栏宽分档 | Dp.Unspecified | 否       |
| actionIconPadding          | Dp                              | 操作图标的末尾边距；未指定时随栏宽分档 | Dp.Unspecified | 否       |
| expandedHeight             | Dp                              | 无副标题时的展开高度           | TopAppBarDefaults.ExpandedHeight | 否       |
| largeTitleFontSize         | TextUnit                        | 展开态大标题字号               | TopAppBarDefaults.largeTitleFontSize() (32dp) | 否       |
| largeTitleBottomMargin     | Dp                              | 指定后大标题按此边距贴展开态底部，而不是用顶部边距 | Dp.Unspecified | 否       |
| fadeLargeTitleOnCollapse   | Boolean                         | 整个标题栏随滚动推出、只把 `bottomContent` 钉在顶部，大标题淡出缩小，而不是收成小标题（COUI 17 带搜索框的设置首页） | false | 否       |
| glow                       | (@Composable BoxScope.() -> Unit)? | 顶栏背后的衬底层，例如配合透明 `color` 使用的 `TopAppBarGlow`；`null` 为实色顶栏 | null | 否       |
| searchState                | TopAppBarSearchState?           | 把顶栏与 `bottomContent` 中的搜索栏联动：进入搜索时标题淡出、底部内容升到顶部（COUI 17 设置首页） | null | 否       |
| bottomContent              | @Composable () -> Unit          | 显示在标题栏下方的可组合内容 | {}                                | 否       |

### SmallTopAppBar 属性

| 属性名                     | 类型                            | 说明                     | 默认值                            | 是否必须 |
| -------------------------- | ------------------------------- | ------------------------ | --------------------------------- | -------- |
| title                      | String                          | 顶部栏标题               | -                                 | 是       |
| modifier                   | Modifier                        | 应用于顶部栏的修饰符     | Modifier                          | 否       |
| color                      | Color                           | 顶部栏背景颜色           | COUITheme.colorScheme.backgroundWithCard    | 否       |
| titleColor                 | Color                           | 标题文字颜色             | COUITheme.colorScheme.labelPrimary  | 否       |
| subtitle                   | String                          | 显示在标题栏下方的副标题文本 | ""                                | 否       |
| subtitleColor              | Color                           | 副标题文字颜色           | COUITheme.colorScheme.labelSecondaryVariant  | 否       |
| dividerColor               | Color                           | 滚动时显现的底部细分割线颜色 | COUITheme.colorScheme.divider | 否       |
| navigationIcon             | @Composable () -> Unit          | 导航图标区域的可组合函数 | {}                                | 否       |
| actions                    | @Composable RowScope.() -> Unit | 操作按钮区域的可组合函数（建议使用 24dp 图标） | {}                                | 否       |
| scrollBehavior             | ScrollBehavior?                 | 控制顶部栏滚动行为       | null                              | 否       |
| defaultWindowInsetsPadding | Boolean                         | 是否应用默认窗口边距     | true                              | 否       |
| showDivider                | Boolean                         | 内容在栏下滚动时是否绘制底部细分割线（需要 scrollBehavior）；设置了 `glow` 时始终隐藏 | true    | 否       |
| centerTitle                | Boolean                         | 标题与副标题居中（COUI 标题居中样式） | false | 否       |
| titlePadding          | Dp                              | 水平内容边距；未指定时随栏宽分档（16 / 24 / 40dp） | Dp.Unspecified | 否       |
| navigationIconPadding      | Dp                              | 导航图标的起始边距；未指定时随栏宽分档 | Dp.Unspecified | 否       |
| actionIconPadding          | Dp                              | 操作图标的末尾边距；未指定时随栏宽分档 | Dp.Unspecified | 否       |
| glow                       | (@Composable BoxScope.() -> Unit)? | 顶栏背后的衬底层，例如配合透明 `color` 使用的 `TopAppBarGlow`；`null` 为实色顶栏 | null | 否       |
| bottomContent              | @Composable () -> Unit          | 显示在标题栏下方的可组合内容 | {}                                | 否       |

### TopAppBarSearchSlot 属性

| 属性名       | 类型                   | 说明                                         | 默认值                                   | 是否必须 |
| ------------ | ---------------------- | -------------------------------------------- | ---------------------------------------- | -------- |
| inputField   | @Composable () -> Unit | 搜索输入框，例如 SearchBar 中的 `InputField` | -                                        | 是       |
| modifier     | Modifier               | 应用于槽位行的修饰符                         | Modifier                                 | 否       |
| height       | Dp                     | 槽位行高度（`coui_search_view_height`）      | TopAppBarDefaults.SearchSlotHeight       | 否       |
| insideMargin | PaddingValues          | 胶囊的水平页边距                             | TopAppBarDefaults.SearchSlotInsideMargin | 否       |

### TopAppBarSearchBar 属性

| 属性名             | 类型                          | 说明                                     | 默认值      | 是否必须 |
| ------------------ | ----------------------------- | ---------------------------------------- | ----------- | -------- |
| query              | String                        | 搜索文本                                 | -           | 是       |
| onQueryChange      | (String) -> Unit              | 搜索文本变化时回调                       | -           | 是       |
| expanded           | Boolean                       | 搜索是否处于激活状态                     | -           | 是       |
| onExpandedChange   | (Boolean) -> Unit             | 进入或退出搜索时回调                     | -           | 是       |
| cancelText         | String                        | 取消按钮的本地化文字                     | -           | 是       |
| modifier           | Modifier                      | 应用于搜索栏的修饰符                     | Modifier    | 否       |
| onSearch           | (String) -> Unit              | 按下键盘搜索键时回调                     | {}          | 否       |
| label              | String                        | 查询为空时显示的提示文字                 | ""          | 否       |
| hints              | List\<String>                  | 代替 label 轮播显示的提示                | emptyList() | 否       |
| innerPrimaryButton | (@Composable () -> Unit)?     | 查询为空时胶囊内的按钮，例如语音输入     | null        | 否       |

### TopAppBarSearchState

由 `rememberTopAppBarSearchState(active)` 创建，`active` 每次变化都会播放过渡动画。

| 属性名          | 类型    | 说明                                                         |
| --------------- | ------- | ------------------------------------------------------------ |
| isActive        | Boolean | 搜索是否处于激活或进入中                                     |
| progress        | Float   | 顶栏进入搜索的程度：0 为标题区域，1 为搜索栏位于顶部         |
| resultsProgress | Float   | 搜索结果进入的程度（进入 response 0.35，退出 0.1）           |
| contentAlpha    | Float   | 标题及搜索背后页面的透明度：`1 - progress`，进入时取立方     |
| isContentVisible | Boolean | 搜索背后的页面是否仍可见 |
| isResultsVisible | Boolean | 结果是否显示：激活期间以及退场完成前 |

`Modifier.topAppBarSearchContent(state)` 让搜索背后的页面淡出；`Modifier.topAppBarSearchResults(state)` 让结果从 `ResultsOffset` 处上移并淡入。`isContentVisible` 与 `isResultsVisible` 指示两个列表何时需要组合。

### TopAppBarSearchDefaults 对象

| 属性名           | 类型                 | 说明                                              | 值     |
| ---------------- | -------------------- | ------------------------------------------------- | ------ |
| TransitionSpec   | AnimationSpec\<Float> | 标题、工具栏与搜索栏的弹簧                         | response 0.35，bounce 0 |
| ResultsEnterSpec | AnimationSpec\<Float> | 结果进入时的弹簧                                  | response 0.35，bounce 0 |
| ResultsExitSpec  | AnimationSpec\<Float> | 结果退出时的弹簧                                  | response 0.1，bounce 0 |
| ResultsOffset    | Dp                   | 结果起始位置在最终位置下方多远（`homepage_init_searchbar_top`） | 108.dp |
| TitleEndScale    | Float                | 标题缩小到的比例                                  | 0.8    |
| TitleTravel      | Dp                   | 标题上移的距离（3.5x 下 200px）                   | 57.dp  |

### TopAppBarDefaults 对象

TopAppBarDefaults 对象提供了 TopAppBar 和 SmallTopAppBar 组件的默认值。

#### 常量

| 常量名                    | 类型 | 说明                              | 默认值 |
| ------------------------- | ---- | --------------------------------- | ------ |
| HorizontalPaddingCompact   | Dp   | 紧凑窗口下标题与图标的边距        | 16.dp  |
| HorizontalPaddingMedium    | Dp   | 中等窗口下标题与图标的边距        | 24.dp  |
| HorizontalPaddingExpanded  | Dp   | 展开窗口下标题与图标的边距        | 40.dp  |
| SmallTitleTextSize         | Dp   | SmallTopAppBar 标题字号（SecondTitle，中等字重） | 18.dp  |
| LargeTitleTopPadding | Dp | 展开态大标题的顶部内边距          | 54.dp  |
| CollapsedHeight            | Dp   | TopAppBar 折叠时的高度           | 52.dp  |
| ExpandedHeight             | Dp   | 无副标题时 TopAppBar 展开态的最小高度 | 110.dp |
| SmallTopAppBarCenterHeight | Dp   | SmallTopAppBar 布局的垂直中心高度 | 52.dp  |
| LargeTitleBottomPadding    | Dp   | 展开态大标题区块下方的底部边距（折叠时渐变至 0.dp） | 12.dp   |
| SubtitleBottomPadding      | Dp   | 副标题溢出折叠栏时其下方的底部边距 | 8.dp   |
| SubtitleMarginTop          | Dp   | 标题与副标题之间的垂直间距        | 3.5.dp |
| NavigationIconGap          | Dp   | 导航图标与折叠态标题之间的水平间距 | 10.dp  |
| ActionIconGap              | Dp   | 标题与操作图标之间的水平间距      | 4.dp   |
| ActionItemSpacing          | Dp   | 相邻操作图标之间的水平间距        | 10.dp  |
| SearchSlotHeight           | Dp   | TopAppBarSearchSlot 行高度        | 52.dp  |
| SearchSlotInsideMargin     | PaddingValues | 搜索胶囊的水平页边距     | PaddingValues(horizontal = 16.dp) |
| SnapAnimationSpec          | AnimationSpec\<Float> | 滚动结束时把顶栏吸附到展开或折叠的弹簧（`attachResponse`） | response 0.25，bounce 0 |

#### 函数

| 函数名            | 说明 |
| ----------------- | ---- |
| horizontalPadding(barWidth, windowHeight) | `titlePadding` / `navigationIconPadding` / `actionIconPadding` 未指定时使用的边距：栏宽不足 600dp 为 16dp，否则按栏宽与窗口高度对应的 COUI 屏幕档位取 24dp 或 40dp |

### ScrollBehavior

COUIScrollBehavior 是用于控制顶部栏滚动行为的配置对象。

#### rememberTopAppBarState

用于创建和记住 TopAppBarState：

```kotlin
val scrollBehavior = COUIScrollBehavior(
    state = rememberTopAppBarState(),
    canScroll = { true }
)
```

| 参数名             | 类型                        | 默认值                     | 说明                       |
| ------------------ | --------------------------- | -------------------------- | -------------------------- |
| state              | TopAppBarState              | rememberTopAppBarState()   | 控制滚动状态的状态对象     |
| canScroll          | () -> Boolean               | { true }                   | 控制是否允许滚动的回调     |
| snapAnimationSpec  | AnimationSpec\<Float>?      | TopAppBarDefaults.SnapAnimationSpec | 定义滚动停在中间态时吸附到全展开/全折叠的动画；`null` 关闭吸附 |
| flingAnimationSpec | DecayAnimationSpec\<Float>? | rememberSplineBasedDecay() | 用内容惯性滑动剩余的速度继续滑动顶栏的衰减动画；仅在 `followScroll = false` 时使用 |
| followScroll       | Boolean                     | true                       | 顶栏以 COUI 17 跟随弹簧追随每一步滚动（见「动效」） |

`TopAppBarState.displayedHeightOffset` 是顶栏实际绘制所在的偏移；顶栏稳定后与 `heightOffset` 相等。

## 进阶用法

### 处理窗口边距

```kotlin
TopAppBar(
    title = "标题",
    largeTitle = "大标题",
    defaultWindowInsetsPadding = false // 自行处理窗口嵌入边距
)
```

### 自定义滚动行为动画

```kotlin
var isScrollingEnabled by remember { mutableStateOf(true) }
val scrollBehavior = COUIScrollBehavior(
    snapAnimationSpec = tween(durationMillis = 100),
    flingAnimationSpec = rememberSplineBasedDecay(),
    canScroll = { isScrollingEnabled } // 可以动态控制是否允许滚动
)

TopAppBar(
    title = "标题",
    largeTitle = "大标题",
    scrollBehavior = scrollBehavior
)
```

### 大标题和小标题结合使用

```kotlin
var useSmallTopBar by remember { mutableStateOf(false) }

Box(modifier = Modifier.fillMaxSize()) {
    if (useSmallTopBar) {
        SmallTopAppBar(
            title = "精简模式",
            navigationIcon = {
                IconButton(onClick = { useSmallTopBar = false }) {
                    Icon(
                        imageVector = COUIIcons.Back,
                        contentDescription = "切换到大标题",
                        tint = COUITheme.colorScheme.labelPrimary
                    )
                }
            }
        )
    } else {
        TopAppBar(
            title = "标题",
            largeTitle = "展开模式",
            navigationIcon = {
                IconButton(onClick = { useSmallTopBar = true }) {
                    Icon(
                        imageVector = COUIIcons.Back,
                        contentDescription = "切换到小标题",
                        tint = COUITheme.colorScheme.labelPrimary
                    )
                }
            }
        )
    }
}
```
