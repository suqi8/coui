---
title: OverlayDialog
requiresScaffoldHost: true
prerequisites:
  - 必须在 `Scaffold` 中使用以提供 `COUIPopupHost`
  - 未在 `Scaffold` 中使用将导致弹出内容无法渲染
  - 支持多个嵌套或并列的 `Scaffold`，无需额外配置
hostComponent: Scaffold
popupHost: COUIPopupHost
---

# OverlayDialog

`OverlayDialog` 是 COUI 中的对话框组件，用于显示重要信息、收集用户输入或确认用户操作。对话框会在当前界面上层显示，并支持自定义样式和内容布局。

<div style="position: relative; height: 240px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../../compose/index.html?id=overlayDialog" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

::: danger 使用前提
此组件依赖 `Scaffold` 提供的 `COUIPopupHost` 以显示弹出内容。必须在 `Scaffold` 中使用，否则弹出内容无法正常渲染。
:::

## 引入

```kotlin
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
```

## 基本用法

OverlayDialog 组件提供了基础的对话框功能：

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "显示对话框",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "对话框标题",
        summary = "这是一个基本的对话框示例，可以包含各种内容。",
        show = showDialog,
        onDismissRequest = { showDialog = false } // Close dialog
    ) {
        TextButton(
            text = "确定",
            onClick = { showDialog = false }, // Close dialog
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

## 属性

### OverlayDialog 属性

| 属性名                     | 类型                   | 说明                                         | 默认值                                | 是否必须 |
| -------------------------- | ---------------------- | -------------------------------------------- | ------------------------------------- | -------- |
| show                       | Boolean                | 是否显示对话框                               | -                                     | 是       |
| modifier                   | Modifier               | 应用于对话框的修饰符                         | Modifier                              | 否       |
| title                      | String?                | 对话框的标题                                 | null                                  | 否       |
| titleColor                 | Color                  | 标题文本的颜色                               | DialogDefaults.titleColor()      | 否       |
| summary                    | String?                | 对话框的摘要说明                             | null                                  | 否       |
| summaryColor               | Color                  | 摘要文本的颜色                               | DialogDefaults.summaryColor()    | 否       |
| backgroundColor            | Color                  | 对话框背景色                                 | DialogDefaults.backgroundColor() | 否       |
| enableWindowDim            | Boolean                | 是否启用遮罩层                               | true                                  | 否       |
| onDismissRequest           | (() -> Unit)?          | 当用户请求关闭（点击遮罩层或返回手势）时触发 | null                                  | 否       |
| onDismissFinished          | (() -> Unit)?          | 关闭动画完成后调用；若关闭过程被中途取消（例如 `show` 被设回 true），则不会触发 | null     | 否       |
| outsideMargin              | DpSize                 | 对话框外部边距                               | DialogDefaults.outsideMargin     | 否       |
| insideMargin               | DpSize                 | 内置标题/摘要文本的边距（宽 = 水平内边距，高 = 标题上方内边距）；content 插槽不加内边距 | DialogDefaults.insideMargin      | 否       |
| defaultWindowInsetsPadding | Boolean                | 是否应用默认窗口插入内边距                   | true                                  | 否       |
| renderInRootScaffold       | Boolean                | 是否在根（最外层）Scaffold 中渲染对话框。为 true 时，对话框覆盖全屏。为 false 时，在当前 Scaffold 的范围内渲染 | true | 否 |
| maxWidth                   | Dp                     | 对话框的最大宽度                             | DialogDefaults.MaxWidth          | 否       |
| largeScreen                | Boolean?               | 大屏呈现方式的覆盖项（居中缩放/淡入淡出，而非底部滑入）；为 null 时根据窗口尺寸自动判断 | null | 否       |
| cornerRadius               | Dp?                    | 圆角半径覆盖项；为 null 时使用 DialogDefaults.CornerRadius | null | 否       |
| backgroundModifier         | Modifier               | 作用在面板圆角裁剪内、内容之下；用于 COUI 17 模糊背景（同时把 `backgroundColor` 设为透明） | Modifier | 否       |
| materialStroke             | Boolean                | 是否绘制 COUI 17 模糊对话框的材质描边（边缘光 + 内阴影）；需要 RuntimeShader。同时让内部的 `DialogButtonBar` 变为材质按钮 | false | 否       |
| materialBlur | Boolean | Overlay 变体：作用域内提供了 `LocalPanelMaterialBlur` 且未自行传 `backgroundModifier` 时，用 COUI 17 窗口模糊绘制面板（并绘制材质描边）；false 时保持不透明的 `backgroundColor` | `LocalCOUIMaterialEffectEnabled.current` | 否 |
| customContent              | (@Composable () -> Unit)? | 摘要与 `content` 之间的自定义视图槽位 (COUI `customPanel`), 下方留 8dp; 传入后摘要下方只留 4dp, 仅有标题的对话框也不再在标题下补 16dp | null | 否       |
| content                    | @Composable () -> Unit | 对话框的内容                                 | -                                     | 是       |

### DialogDefaults

#### 属性

| 属性名        | 类型   | 说明                           |
| ------------- | ------ | ------------------------------ |
| CornerRadius  | Dp     | 对话框面板圆角（45.dp，`coui_round_corner_xxxxl_radius_large_16_1`） |
| MaxWidth      | Dp     | 面板可见最大宽度（360.dp：`coui_dialog_max_width` 392dp 减去左右各 16dp 内缩） |
| CustomContentPaddingBottom | Dp | `customContent` 下方内边距（8.dp，`coui_alert_dialog_customer_layout_padding_bottom`） |
| ScrollFadeLength | Dp | 标题 / 消息滚动区的渐隐长度（32.dp，`center_dialog_scroll_fading_edge_length`） |
| MaxHeight     | Dp     | 面板最大高度（600.dp：`coui_dialog_max_height` 632dp 减去 32dp 底部边距） |
| outsideMargin | DpSize | 对话框外部默认边距（16, 32）；高度为无导航栏时的底部间距 |
| MarginBottomWithNavigationBar | Dp | 三键导航下底部对话框与屏幕底边的间距（60.dp） |
| insideMargin  | DpSize | 内置标题/摘要文本的默认边距（24, 24）；content 插槽不加内边距 |
| ButtonBarMinHeight | Dp | 横向对话框按钮栏及其按钮的最小高度（44.dp） |
| ButtonBarInsideMargin | PaddingValues | 按钮栏按钮的内边距（水平 12dp、垂直 4dp） |

#### 函数

| 函数名            | 返回类型 | 说明                   |
| ----------------- | -------- | ---------------------- |
| titleColor()      | Color    | 获取默认标题颜色       |
| summaryColor()    | Color    | 获取默认摘要颜色       |
| backgroundColor() | Color    | 获取默认对话框背景颜色 |

## 进阶用法

### 模糊材质（COUI 17）

系统材质模糊开启时，COUI 17 会模糊对话框背后的窗口（`COUIAlertDialogBuilder.operateBlur`：半径
`coui_dialog_blur_radius` 200px，浅/深色各一组 mix 与 blend 颜色，混合模式为 overlay / color dodge），
并在面板上绘制边缘光描边。coui-ui 不依赖模糊模块：通过 `backgroundModifier` 传入模糊（例如 coui-blur 的
`couiMaterialBlur`），并打开 `materialStroke`。不支持 RuntimeShader 时保留不透明的
`DialogDefaults.backgroundColor()`，这也是 COUI 的降级底色。

```kotlin
val backdrop = rememberLayerBackdrop()
val isDark = isSystemInDarkTheme()

Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) { /* 页面内容 */ }

OverlayDialog(
    show = showDialog,
    title = "模糊对话框",
    summary = "对话框背后的页面会被模糊。",
    backgroundColor = Color.Transparent,
    backgroundModifier = Modifier.couiMaterialBlur(backdrop, MaterialBlurDefaults.dialog(isDark)),
    materialStroke = true,
    onDismissRequest = { showDialog = false },
) {
    DialogButtonBar(
        negative = DialogButtonBarAction(text = "取消", onClick = { showDialog = false }),
        positive = DialogButtonBarAction(text = "确定", onClick = { showDialog = false }),
    )
}
```

### 长内容

同时有标题和摘要时，两者超出面板后会作为一个整体一起滚动（COUI 把消息并入标题的滚动容器，`COUIAlertDialogMaxLinearLayout` 的消息合并），长消息滚动时标题随之滚走，而不是固定在顶部。只有标题时，标题超过 80 / 120 / 160dp（随窗口高度，`coui_alert_dialog_builder_title_scroll_max_height`）后单独滚动。过长的摘要或 `customContent` 在 600dp 面板内滚动，`content` 中的按钮栏始终可见。所有可滚动边缘都有 32dp 渐隐（`DialogDefaults.ScrollFadeLength`）。

键盘弹出时，对话框贴着键盘，只保留 COUI 在导航栏之上留的间距（手势导航为 32dp 减导航条高度，三键导航为 60dp 减导航栏高度），与 COUI `adjustResize` 窗口止于键盘顶部一致。

### 居中呈现（大屏）

在大窗口上（COUI `isLargePadWindow`：任一方向不小于 840dp x 480dp，但不含高度不小于 900dp 且宽度小于 960dp 的竖屏窗口），对话框会自动居中，并使用缩放/淡入淡出过渡代替底部滑入。可使用 `largeScreen` 强制指定呈现方式，`cornerRadius` 覆盖面板圆角：

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "显示居中对话框",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "居中对话框",
        summary = "该对话框始终居中显示，与窗口尺寸无关",
        show = showDialog,
        largeScreen = true, // Force the centered presentation
        cornerRadius = 24.dp, // Override the panel corner radius
        maxWidth = 320.dp,
        onDismissRequest = { showDialog = false }
    ) {
        TextButton(
            text = "确认",
            onClick = { showDialog = false },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

### 自定义样式对话框

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "显示自定义样式对话框",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "自定义样式",
        summary = "这个对话框使用了自定义颜色和边距",
        show = showDialog,
        onDismissRequest = { showDialog = false }, // Close dialog
        titleColor = Color.Blue,
        summaryColor = Color.Gray,
        backgroundColor = Color(0xFFF5F5F5),
        outsideMargin = DpSize(20.dp, 20.dp),
        insideMargin = DpSize(30.dp, 30.dp)
    ) {
        Text(
            text = "自定义内容区域",
            modifier = Modifier.padding(vertical = 16.dp)
        )
        
        TextButton(
            text = "关闭",
            onClick = { showDialog = false }, // Close dialog
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

### 创建确认对话框

```kotlin
var showConfirmDialog by remember { mutableStateOf(false) }
var result by remember { mutableStateOf("") }

Scaffold {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            text = "显示确认对话框",
            onClick = { showConfirmDialog = true }
        )
        
        Text("结果: $result")
    }
    
    OverlayDialog(
        title = "确认操作",
        summary = "此操作不可撤销，是否继续？",
        show = showConfirmDialog,
        onDismissRequest = { showConfirmDialog = false } // Close dialog
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "取消",
                onClick = { 
                    result = "用户取消了操作"
                    showConfirmDialog = false // Close dialog
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "确认",
                onClick = { 
                    result = "用户确认了操作"
                    showConfirmDialog = false // Close dialog
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary() // Use theme color
            )
        }
    }
}
```

### 带有输入框的对话框

```kotlin
var showDialog by remember { mutableStateOf(false) }
var textFieldValue by remember { mutableStateOf("") }

Scaffold {
    TextButton(
        text = "显示输入对话框",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "请输入内容",
        show = showDialog,
        onDismissRequest = { showDialog = false } // Close dialog
    ) {
        TextField(
            modifier = Modifier.padding(bottom = 16.dp),
            value = textFieldValue,
            maxLines = 1,
            onValueChange = { textFieldValue = it }
        )
        
        Row(
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "取消",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "确认",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary() // Use theme color
            )
        }
    }
}
```

### 带有表单的对话框

```kotlin
var showDialog by remember { mutableStateOf(false) }
var dropdownSelectedOption by remember { mutableStateOf(0) }
var switchState by remember { mutableStateOf(false) }
val dropdownOptions = listOf("选项 1", "选项 2")

Scaffold {
    TextButton(
        text = "显示表单对话框",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "表单对话框",
        show = showDialog,
        onDismissRequest = { showDialog = false } // Close dialog
    ) {
        Card(
            colors = CardDefaults.defaultColors(
                color = COUITheme.colorScheme.secondaryContainer,
            ),
        ) {
            OverlayDropdownPreference(
                title = "下拉选择",
                items = dropdownOptions,
                selectedIndex = dropdownSelectedOption,
                onSelectedIndexChange = { dropdownSelectedOption = it }
            )
            
            SwitchPreference(
                title = "开关选项",
                checked = switchState,
                onCheckedChange = { switchState = it }
            )
        }
        
        Spacer(Modifier.height(12.dp))
        
        Row(
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "取消",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "确认",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary() // Use theme color
            )
        }
    }
}
```

### 带有颜色选择器的对话框

```kotlin
var showColorDialog by remember { mutableStateOf(false) }
var selectedColor by remember { mutableStateOf(Color.Red) }

Scaffold {
    TextButton(
        text = "选择颜色",
        onClick = { showColorDialog = true }
    )
    
    OverlayDialog(
        title = "选择颜色",
        show = showColorDialog,
        onDismissRequest = { showColorDialog = false } // Close dialog
    ) {
        Column {
            ColorPicker(
                initialColor = selectedColor,
                onColorChanged = { selectedColor = it }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    modifier = Modifier.weight(1f),
                    text = "取消",
                    onClick = { showColorDialog = false } // Close dialog
                )
                TextButton(
                    modifier = Modifier.weight(1f),
                    text = "确认",
                    colors = ButtonDefaults.textButtonColorsPrimary(), // Use theme color
                    onClick = {
                        showColorDialog = false // Close dialog
                        // Handle confirm logic
                    }
                )
            }
        }
    }
}
```
