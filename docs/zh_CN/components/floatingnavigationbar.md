# FloatingNavigationBar

`FloatingNavigationBar` 是 COUI 17 悬浮底部导航栏：56dp 胶囊，容纳 2 到 5 个导航项，每项为 24dp 图标加其下 10dp 标签，带底栏材质、整体触摸形变与滑动选择。

经典底部导航栏见 [NavigationBar](./navigationbar)，带附属按钮的变体见 [FloatingAccessoryNavigationBar](./floatingaccessorynavigationbar)。

<div style="position: relative; height: 300px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../../compose/index.html?id=navigationBar" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

## 引入

```kotlin
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem
```

## 基本用法

FloatingNavigationBar 组件可用于创建悬浮在底部的导航菜单：

```kotlin
var selectedIndex by remember { mutableStateOf(0) }
val items = listOf("Home", "Profile", "Settings")
val icons = listOf(COUIIcons.VerticalSplit, COUIIcons.Contacts, COUIIcons.Settings)

Scaffold(
    bottomBar = {
        FloatingNavigationBar {
            items.forEachIndexed { index, label ->
                FloatingNavigationBarItem(
                    selected = selectedIndex == index,
                    onClick = { selectedIndex = index },
                    icon = icons[index],
                    label = label
                )
            }
        }
    }
)
```

## 组件状态

### 选中状态

`FloatingNavigationBarItem` 的图标与标签在选中色（`#E6000000`）和未选中色（`#B8000000`）之间瞬时切换，没有指示器、按压遮罩或振动反馈。指针悬停在普通导航项上或键盘焦点落在其上时，图标与标签后方会淡入 COUI 的悬停 / 焦点蒙层：向导航项左右各延伸 8dp 的胶囊形（`COUIMaskRippleDrawable`，`?couiColorHover` / `?couiColorFocus`，各自走 response 0.3 弹簧）；大图标导航项没有蒙层。与 `setupItemAccessibility` 一致，选中项不向无障碍服务提供点击操作。

### 导航项变化与标签

导航项放不下或数量变化时，胶囊宽度与位置以弹簧（response 0.55，bounce 0.35）过渡，导航项随胶囊展开。数量变化时，已有导航项从原绘制位置出发，以同一弹簧过渡到新的分布（COUI 会重建导航项视图，导致跳变），新增导航项直接出现在其槽位。每个标签在旧宽度与新宽度两种排版之间交叉淡变（变窄：旧的以 response 0.2 淡出、新的以 0.3 淡入；变宽反之）。标签位置按 Android `TextView` 的 `includeFontPadding` 校准：距导航项顶部 30dp，再加 Roboto 字体上方留白（0.128em）。

### 扩展视图

提供 `expansion` 且 `expansionVisible` 时，扩展视图以弹簧（response 0.55，bounce 0.35）从胶囊末端后方滑出，同时由 0.5 缩放到 1，胶囊收窄让位。其透明度跟随被胶囊遮挡的比例（遮挡一半以内不透明，之后线性淡出）；开启 `materialEffect` 时两者接触处以融球效果相连。隐藏时反向，一旦扩展视图被胶囊完全遮住，滑动立即停在目标位置，弹簧回弹不会让它再次露出（`finishCollapseTranslationIfFullyOverlapped`）；隐藏并静止后不再放置，也不响应触摸。用作扩展视图的 `FloatingNavigationBarAccessory` 要等完全滑出后才响应触摸形变（`setExpansionViewTouchMotionAnimEnabled`）。

### 滑动选择

在 `FloatingNavigationBar` 中，手指在胶囊上滑动时会随手指选中其下方的导航项，选中态跟随手指移动。手指抬起时（无论在何处抬起）提交滑动结束时所在项的 `onClick`；禁用项会被跳过。普通点按调用被点项的 `onClick`。滚动父布局接管手势时，点按会被丢弃，但滑动已选中的项仍会提交（`dispatchPendingSlideItemClickIfNeeded`）。按下期间整个胶囊带有 COUI 17 触摸形变（按压缩放、橡皮筋跟随与拖拽形变），开启 `materialEffect` 时还有触摸聚光；胶囊横向移动期间触摸形变暂停（`doHorizontalMoveAnim`）。

## 属性

### FloatingNavigationBar 属性

| 属性名                     | 类型                      | 说明                               | 默认值                                  | 是否必须 |
| -------------------------- | ------------------------- | ---------------------------------- | --------------------------------------- | -------- |
| modifier                   | Modifier                  | 应用于导航栏整宽容器的修饰符       | Modifier                                | 否       |
| backgroundModifier         | Modifier                  | 作用于胶囊裁剪内、`color` 之上、导航项之下：自定义背景的位置 | Modifier | 否 |
| visible                    | Boolean                   | 是否显示胶囊；切换时运行 COUI 17 显示 / 隐藏弹簧，隐藏后保留占位但不响应触摸 | true | 否 |
| expansionVisible           | Boolean                   | 是否在胶囊旁显示 `expansion`       | true                                    | 否       |
| materialEffect             | Boolean                   | 是否绘制 COUI 17 描边光、内阴影、触摸聚光、隐藏模糊、与 `expansion` 的融球效果，以及有 `LocalMaterialBackdrop` 时的背景模糊 | `LocalCOUIMaterialEffectEnabled.current` | 否       |
| showDivider                | Boolean                   | 是否在胶囊周围绘制细分割线（非 COUI 17 样式） | false                   | 否       |
| defaultWindowInsetsPadding | Boolean                   | 是否让胶囊位于导航栏与标题栏上方 8dp（`FloatingNavigationBarDefaults.bottomInsets()`） | true                                    | 否       |
| color                      | Color                     | 胶囊填充色；有 `LocalMaterialBackdrop` 时由背景模糊取代 | FloatingNavigationBarDefaults.color() | 否 |
| cornerRadius               | Dp                        | 胶囊圆角半径；默认值使其全圆，按 COUI 17 软胶囊绘制，更小的半径按 `default_g2_weight` 2.45 绘制 | FloatingNavigationBarDefaults.CornerRadius | 否       |
| horizontalAlignment        | Alignment.Horizontal      | 未显示 `expansion` 时胶囊的水平对齐方式；显示时按 COUI 布局（窄屏胶囊靠起始边、扩展视图靠末端，宽屏两者整体居中） | CenterHorizontally | 否 |
| horizontalOutSidePadding   | Dp                        | 胶囊与导航栏两侧的最小距离         | FloatingNavigationBarDefaults.HorizontalOutSidePadding | 否       |
| shadowElevation            | Dp                        | 阴影高度（开材质为 `SHADOW_CAUSTIC_DOWN`，否则 `SHADOW_LV3_B`），0 关闭     | FloatingNavigationBarDefaults.ShadowElevation          | 否       |
| expansion                  | (@Composable () -> Unit)? | 胶囊旁的可选扩展视图（例如 56dp 搜索按钮），居中于距胶囊 12dp 的 56dp 槽位 | null | 否 |
| content                    | @Composable () -> Unit    | 导航栏的内容，直接放置 `FloatingNavigationBarItem` | -                       | 是       |

### FloatingNavigationBarItem 属性

| 属性名 | 类型        | 说明             | 默认值 | 是否必须 |
| ------ | ----------- | ---------------- | ------ | -------- |
| selected | Boolean     | 是否选中         | -      | 是       |
| onClick  | () -> Unit  | 点击时的回调     | -      | 是       |
| icon     | ImageVector | 图标             | -      | 是       |
| label    | String      | 文本标签         | -      | 是       |
| selectedIcon | ImageVector | 选中（或滑动停在其上）时显示的图标；ColorOS 17 用描边图标配填充的选中图标 | icon | 否 |
| modifier | Modifier    | 应用于导航项的修饰符 | Modifier | 否       |
| enabled  | Boolean     | 是否启用         | true     | 否       |
| largeIcon | Boolean    | 使用 40dp 大图标，高出导航项 14dp（高出胶囊 10dp）；点按大图标即选中该项 | false | 否 |
| badge    | Int?        | 图标上的红点：`null` 无，`0` 为图标右上角的 6dp 圆点，正数为数字徽标（高出图标 4dp，1 / 2 / 3 位数时右缘超出图标 6 / 9 / 10dp）。禁用项不显示 | null | 否 |
| colors   | FloatingNavigationBarColors | 导航项内容色 | FloatingNavigationBarDefaults.itemColors() | 否 |

### FloatingNavigationBarDefaults 对象

FloatingNavigationBarDefaults 对象提供了 FloatingNavigationBar 和 FloatingNavigationBarItem 组件的默认值。

#### 常量

| 常量名                   | 类型  | 说明                       | 默认值 |
| ------------------------ | ----- | -------------------------- | ------ |
| CornerRadius             | Dp    | 圆角半径：`COUIRoundCorner.Full`，任意高度都是胶囊（COUI 17 高度一半的软胶囊） | 72.dp  |
| HorizontalOutSidePadding | Dp    | 胶囊两侧最小距离（`coui_bottom_floating_navigation_bar_padding_horizontal`） | 16.dp |
| VerticalOutSidePadding   | Dp    | 胶囊上下留白（56dp 胶囊居中于 88dp 容器） | 16.dp |
| ShadowElevation          | Dp    | 投影模糊半径，近似 COUI 17 焦散阴影（高度 24dp，alpha 45） | 24.dp |
| Height                   | Dp    | 胶囊高度                   | 56.dp  |
| HorizontalPadding        | Dp    | 胶囊内部水平内边距         | 12.dp  |
| ItemSpacing              | Dp    | 项目间距                   | 8.dp   |
| ItemMaxWidth             | Dp    | 项目宽度；放不下时等比缩小 | 70.dp  |
| ItemHeight               | Dp    | 项目高度，在胶囊内垂直居中 | 48.dp  |
| ItemMaskHorizontalOutset | Dp    | 导航项悬停 / 焦点蒙层向左右延伸的距离 | 8.dp |
| IconSize                 | Dp    | 图标尺寸                   | 24.dp  |
| IconTopPadding           | Dp    | 图标距项目顶部的距离       | 4.dp   |
| LabelTopSpacing          | Dp    | 图标与标签的间距           | 2.dp   |
| LabelTextSize            | Dp    | 标签字号，单位 dp（不随字体缩放） | 10.dp |
| HiddenScale              | Float | 隐藏时胶囊的缩放           | 0.8f   |
| HiddenBlurRadiusPx       | Float | 隐藏时胶囊自身的模糊半径（原始像素） | 30f |
| LargeIconSize            | Dp    | 大图标尺寸                 | 40.dp  |
| LargeIconOverflow        | Dp    | 大图标高出导航项的距离     | 14.dp  |
| BadgeTopOverflow         | Dp    | 数字徽标高出图标的距离     | 4.dp   |
| BadgeEndOverflowOneDigit / TwoDigits / ThreeDigits | Dp | 数字徽标右缘超出图标的距离 | 6.dp / 9.dp / 10.dp |
| ExpansionSlotSize        | Dp    | 扩展视图所居中的槽位       | 56.dp  |
| ExpansionSpacing         | Dp    | 胶囊与扩展视图的间距       | 12.dp  |
| ExpansionHiddenScale     | Float | 扩展视图隐藏时的缩放       | 0.5f   |
| CompactWidthBreakpoint   | Dp    | 容器窄于此宽度时使用窄屏扩展布局 | 600.dp |

#### 函数

| 函数名 | 返回类型 | 说明 |
| ------ | -------- | ---- |
| color() | Color | 不透明填充，COUI 无模糊时的回退色 `?couiColorBar`：浅色 `#FAFAFA`，深色 `#1E1E1E` |
| backdropSpec(isDark) | MaterialBackdropSpec | COUI 17 底栏材质 `TYPE_FRAMEWORK_BOTTOM_BAR`：25px 模糊，然后浅色 `#B3666666` COLOR_DODGE + `#99F5F5F5` LUMINOSITY，深色 `#80666666` OVERLAY + `#B3262626` LUMINOSITY |
| itemColors() | FloatingNavigationBarColors | 导航项内容色：选中 `#E6000000` / `#E6FFFFFF`，未选中 `#B8000000` / `#B8FFFFFF`，禁用 `#42000000` / `#4DFFFFFF` |

### FloatingNavigationBarColors 类

| 属性名          | 类型  | 说明                   |
| --------------- | ----- | ---------------------- |
| selectedColor   | Color | 选中项的图标与标签颜色 |
| unselectedColor | Color | 未选中项的图标与标签颜色 |
| disabledColor   | Color | 禁用项的图标与标签颜色 |

`FloatingNavigationBar` 没有 `mode` 参数——其导航项始终显示图标加其下标签。

## 底部渐隐

ColorOS 17 的页面会让内容在悬浮底栏下方渐隐：`FloatingNavigationBarScrim` 在屏幕底部绘制从透明到 80% 的页面背景色
（对应文件管理的底部导航渐变覆盖层）。它只在系统导航留有底部 inset 时显示，高度随 inset 变化
（`88dp + max(0, inset - 8dp) - 10dp`）。放在页面内容之上、底栏之下：

```kotlin
Box(Modifier.fillMaxSize()) {
    PageContent()
    FloatingNavigationBarScrim(modifier = Modifier.align(Alignment.BottomCenter))
}
```

## 进阶用法

### 自定义颜色和圆角

```kotlin
FloatingNavigationBar(
    color = COUITheme.colorScheme.containerTheme,
    cornerRadius = 28.dp
) {
    // ... items ...
}
```

### 自定义对齐和边距

```kotlin
FloatingNavigationBar(
    horizontalAlignment = Alignment.Start, // Align to start
    horizontalOutSidePadding = 16.dp // Set outside padding
) {
    // ... items ...
}
```

### 分割线与阴影

```kotlin
FloatingNavigationBar(
    showDivider = true, // Draw a thin divider ring around the bar
    shadowElevation = 0.dp // Disable the drop shadow
) {
    // ... items ...
}
```

### 底栏材质模糊

COUI 17 用框架底栏材质填充胶囊：25px 背景模糊叠加两层混合色。coui-ui 自身不采集背景：通过 `LocalMaterialBackdrop` 提供一个 `MaterialBackdropProvider`（例如基于 coui-blur `couiViewBlur`），开启 `materialEffect` 时胶囊会用 `FloatingNavigationBarDefaults.backdropSpec` 取代 `color`：

```kotlin
CompositionLocalProvider(LocalMaterialBackdrop provides backdropProvider) {
    FloatingNavigationBar {
        // ... items ...
    }
}
```

背景采集层只能记录页面内容，不能包含导航栏本身：把导航栏放在采集层之外（例如 `Scaffold` 的 `bottomBar`）。

### 扩展视图、大图标与徽标

```kotlin
FloatingNavigationBar(
    expansionVisible = showSearch,
    expansion = { SearchButton(onClick = { showSearch = false }) },
) {
    FloatingNavigationBarItem(selected = page == 0, onClick = { page = 0 }, icon = COUIIcons.Photos, label = "Photos", badge = 0)
    FloatingNavigationBarItem(selected = page == 1, onClick = { page = 1 }, icon = COUIIcons.Add, label = "Create", largeIcon = true)
    FloatingNavigationBarItem(selected = page == 2, onClick = { page = 2 }, icon = COUIIcons.Contacts, label = "Me", badge = 8)
}
```

### 显示与隐藏

```kotlin
FloatingNavigationBar(
    visible = !isScrollingDown, // Alpha, scale 0.8 and blur springs
) {
    // ... items ...
}
```

### 结合 Scaffold 使用

```kotlin
val pages = listOf("Home", "Profile", "Settings")
val icons = listOf(COUIIcons.VerticalSplit, COUIIcons.Contacts, COUIIcons.Settings)
var selectedIndex by remember { mutableStateOf(0) }

Scaffold(
    bottomBar = {
        FloatingNavigationBar {
            pages.forEachIndexed { index, label ->
                FloatingNavigationBarItem(
                    selected = selectedIndex == index,
                    onClick = { selectedIndex = index },
                    icon = icons[index],
                    label = label
                )
            }
        }
    }
) { paddingValues ->
    // Content area needs to consider padding
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Current Page: ${pages[selectedIndex]}",
            style = COUITheme.textStyles.displayS
        )
    }
}
```
