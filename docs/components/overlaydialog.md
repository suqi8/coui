---
title: OverlayDialog
requiresScaffoldHost: true
prerequisites:
  - Must be used within `Scaffold` to provide `COUIPopupHost`
  - Using outside `Scaffold` will cause popup content not to render
  - Multiple nested or side-by-side `Scaffold`s are supported without extra configuration
hostComponent: Scaffold
popupHost: COUIPopupHost
---

# OverlayDialog

`OverlayDialog` is a dialog component in COUI used to display important information, collect user input, or confirm user actions. The dialog appears above the current interface and supports custom styles and content layouts.

<div style="position: relative; height: 240px; border-radius: 10px; overflow: hidden; border: 1px solid #777;">
    <iframe id="demoIframe" style="position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: none;" src="../compose/index.html?id=overlayDialog" title="Demo" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin"></iframe>
</div>

::: danger Prerequisite
This component depends on `Scaffold` providing `COUIPopupHost` to render popup content. It must be used within `Scaffold`, otherwise popup content will not render correctly.
:::

## Import

```kotlin
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
```

## Basic Usage

OverlayDialog component provides basic dialog functionality:

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "Show Dialog",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "Dialog Title",
        summary = "This is a basic dialog example that can contain various content.",
        show = showDialog,
        onDismissRequest = { showDialog = false } // Close dialog
    ) {
        TextButton(
            text = "Confirm",
            onClick = { showDialog = false }, // Close dialog
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

## Properties

### OverlayDialog Properties

| Property Name              | Type                   | Description                                                   | Default Value                         | Required |
| -------------------------- | ---------------------- | ------------------------------------------------------------- | ------------------------------------- | -------- |
| show                       | Boolean                | Whether to show the dialog                                    | -                                     | Yes      |
| modifier                   | Modifier               | Modifier applied to the dialog                                | Modifier                              | No       |
| title                      | String?                | Dialog title                                                  | null                                  | No       |
| titleColor                 | Color                  | Title text color                                              | DialogDefaults.titleColor()      | No       |
| summary                    | String?                | Dialog summary text                                           | null                                  | No       |
| summaryColor               | Color                  | Summary text color                                            | DialogDefaults.summaryColor()    | No       |
| backgroundColor            | Color                  | Dialog background color                                       | DialogDefaults.backgroundColor() | No       |
| enableWindowDim            | Boolean                | Whether to enable dimming layer                               | true                                  | No       |
| onDismissRequest           | (() -> Unit)?          | Called when the user requests dismissal (outside tap or back) | null                                  | No       |
| onDismissFinished          | (() -> Unit)?          | Invoked after the hide animation completes; not invoked if the hide is cancelled mid-flight (e.g., `show` toggled back to true) | null              | No       |
| outsideMargin              | DpSize                 | Dialog external margin                                        | DialogDefaults.outsideMargin     | No       |
| insideMargin               | DpSize                 | Margin for the built-in title/summary texts (width = horizontal padding, height = padding above the title); the content slot is unpadded | DialogDefaults.insideMargin      | No       |
| defaultWindowInsetsPadding | Boolean                | Whether to apply default window insets padding                | true                                  | No       |
| renderInRootScaffold       | Boolean                | Whether to render the dialog in the root (outermost) Scaffold. When true, the dialog covers the full screen. When false, it renders within the current Scaffold's bounds | true | No |
| maxWidth                   | Dp                     | Maximum width of the dialog                                   | DialogDefaults.MaxWidth          | No       |
| largeScreen                | Boolean?               | Override for the large-screen presentation (centered scale/fade instead of bottom slide-in); when null, detected from the window size | null | No       |
| cornerRadius               | Dp?                    | Corner radius override; when null, DialogDefaults.CornerRadius is used | null | No       |
| backgroundModifier         | Modifier               | Applied inside the panel's corner clip, under the content; use it for the COUI 17 blurred background (pair it with a transparent `backgroundColor`) | Modifier | No       |
| materialStroke             | Boolean                | Whether to draw the COUI 17 material stroke (edge lighting + inner shadow) a blurred dialog carries; needs runtime shaders. Also turns a `DialogButtonBar` inside material | false | No       |
| materialBlur | Boolean | Overlay variant: blurs the panel with the COUI 17 window blur from `LocalPanelMaterialBlur` (and draws the material stroke) when one is provided and `backgroundModifier` is left at its default; false keeps the opaque `backgroundColor` | `LocalCOUIMaterialEffectEnabled.current` | No |
| customContent              | (@Composable () -> Unit)? | Custom view slot between the summary and `content` (COUI `customPanel`), padded 8dp below; with it the summary keeps only 4dp below and a title-only dialog drops the extra 16dp under the title | null | No       |
| content                    | @Composable () -> Unit | Dialog content                                                | -                                     | Yes      |

### DialogDefaults Object

The DialogDefaults object provides default settings for the OverlayDialog component.

#### Properties

| Property Name | Type   | Description                             |
| ------------- | ------ | --------------------------------------- |
| CornerRadius  | Dp     | Dialog panel corner radius (45.dp, `coui_round_corner_xxxxl_radius_large_16_1`) |
| MaxWidth      | Dp     | Maximum visible panel width (360.dp: `coui_dialog_max_width` 392dp minus the two 16dp side insets) |
| CustomContentPaddingBottom | Dp | Bottom padding of `customContent` (8.dp, `coui_alert_dialog_customer_layout_padding_bottom`) |
| ScrollFadeLength | Dp | Fading edge length of the title / message scroll views (32.dp, `center_dialog_scroll_fading_edge_length`) |
| MaxHeight     | Dp     | Maximum panel height (600.dp: `coui_dialog_max_height` 632dp minus the 32dp bottom margin) |
| outsideMargin | DpSize | Default dialog external margin (16, 32); the height is the bottom gap without a navigation bar |
| MarginBottomWithNavigationBar | Dp | Gap between a bottom-aligned dialog and the screen edge under three-button navigation (60.dp) |
| insideMargin  | DpSize | Default margin for the built-in title/summary texts (24, 24); the content slot is unpadded |
| ButtonBarMinHeight | Dp | Min height of a horizontal dialog button bar and its buttons (44.dp) |
| ButtonBarInsideMargin | PaddingValues | Paddings of a bar button (12dp horizontal, 4dp vertical) |

#### Functions

| Function Name     | Return Type | Description                         |
| ----------------- | ----------- | ----------------------------------- |
| titleColor()      | Color       | Get default title color             |
| summaryColor()    | Color       | Get default summary color           |
| backgroundColor() | Color       | Get default dialog background color |

## Advanced Usage

### Blurred Material (COUI 17)

With the system material blur on, COUI 17 blurs the window behind the dialog
(`COUIAlertDialogBuilder.operateBlur`: radius `coui_dialog_blur_radius` 200px, light/dark mix and
blend colors, overlay/color-dodge blend) and draws an edge-lighting stroke on the panel. coui-ui
stays free of a blur dependency: pass the blur through `backgroundModifier`, e.g. with coui-blur's
`couiMaterialBlur`, and turn on `materialStroke`. Without runtime shaders keep the opaque
`DialogDefaults.backgroundColor()`, which is the surface COUI falls back to.

```kotlin
val backdrop = rememberLayerBackdrop()
val isDark = isSystemInDarkTheme()

Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) { /* page content */ }

OverlayDialog(
    show = showDialog,
    title = "Blurred Dialog",
    summary = "The page behind the dialog is blurred.",
    backgroundColor = Color.Transparent,
    backgroundModifier = Modifier.couiMaterialBlur(backdrop, MaterialBlurDefaults.dialog(isDark)),
    materialStroke = true,
    onDismissRequest = { showDialog = false },
) {
    DialogButtonBar(
        negative = DialogButtonBarAction(text = "Cancel", onClick = { showDialog = false }),
        positive = DialogButtonBarAction(text = "Confirm", onClick = { showDialog = false }),
    )
}
```

### Long Content

With both a title and a summary, the two scroll as one block once they outgrow the panel, as COUI moves the message into the title's scroll view (`COUIAlertDialogMaxLinearLayout` message merge): the title scrolls away with a long message instead of staying pinned. A title alone scrolls once it outgrows 80 / 120 / 160dp (by window height, `coui_alert_dialog_builder_title_scroll_max_height`). A long summary or `customContent` scrolls inside the 600dp panel, so the button bar in `content` always stays in view. Every scrolled edge fades out over 32dp (`DialogDefaults.ScrollFadeLength`).

With the keyboard open, the dialog sits on the keyboard with only the inset COUI keeps above the navigation bar (32dp minus the gesture bar, or 60dp minus the three-button bar), as the COUI `adjustResize` window ends at the keyboard.

### Centered Presentation (Large Screens)

On large windows (COUI `isLargePadWindow`: at least 840dp x 480dp in either orientation, except a portrait window at least 900dp tall and narrower than 960dp), the dialog is automatically centered and uses scale/fade transitions instead of sliding up from the bottom. Use `largeScreen` to force either presentation, and `cornerRadius` to override the panel radius:

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "Show Centered Dialog",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "Centered Dialog",
        summary = "This dialog is always centered, regardless of window size",
        show = showDialog,
        largeScreen = true, // Force the centered presentation
        cornerRadius = 24.dp, // Override the panel corner radius
        maxWidth = 320.dp,
        onDismissRequest = { showDialog = false }
    ) {
        TextButton(
            text = "Confirm",
            onClick = { showDialog = false },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

### Custom Styled Dialog

```kotlin
var showDialog by remember { mutableStateOf(false) }

Scaffold {
    TextButton(
        text = "Show Custom Styled Dialog",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "Custom Style",
        summary = "This dialog uses custom colors and margins",
        show = showDialog,
        onDismissRequest = { showDialog = false }, // Close dialog
        titleColor = Color.Blue,
        summaryColor = Color.Gray,
        backgroundColor = Color(0xFFF5F5F5),
        outsideMargin = DpSize(20.dp, 20.dp),
        insideMargin = DpSize(30.dp, 30.dp)
    ) {
        Text(
            text = "Custom Content Area",
            modifier = Modifier.padding(vertical = 16.dp)
        )
        
        TextButton(
            text = "Close",
            onClick = { showDialog = false }, // Close dialog
            modifier = Modifier.fillMaxWidth()
        )
    }
}
```

### Creating a Confirmation Dialog

```kotlin
var showConfirmDialog by remember { mutableStateOf(false) }
var result by remember { mutableStateOf("") }

Scaffold {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            text = "Show Confirmation Dialog",
            onClick = { showConfirmDialog = true }
        )
        
        Text("Result: $result")
    }
    
    OverlayDialog(
        title = "Confirm Action",
        summary = "This action is irreversible, do you want to proceed?",
        show = showConfirmDialog,
        onDismissRequest = { showConfirmDialog = false } // Close dialog
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "Cancel",
                onClick = { 
                    result = "User cancelled the action"
                    showConfirmDialog = false // Close dialog
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "Confirm",
                onClick = { 
                    result = "User confirmed the action"
                    showConfirmDialog = false // Close dialog 
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}
```

### Dialog with Input Field

```kotlin
var showDialog by remember { mutableStateOf(false) }
var textFieldValue by remember { mutableStateOf("") }

Scaffold {
    TextButton(
        text = "Show Input Dialog",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "Please Enter Content",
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
                text = "Cancel",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "Confirm",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary() // Use theme color
            )
        }
    }
}
```

### Dialog with Form

```kotlin
var showDialog by remember { mutableStateOf(false) }
var dropdownSelectedOption by remember { mutableStateOf(0) }
var switchState by remember { mutableStateOf(false) }
val dropdownOptions = listOf("Option 1", "Option 2")

Scaffold {
    TextButton(
        text = "Show Form Dialog",
        onClick = { showDialog = true }
    )

    OverlayDialog(
        title = "Form Dialog",
        show = showDialog,
        onDismissRequest = { showDialog = false } // Close dialog
    ) {
        Card(
            colors = CardDefaults.defaultColors(
                color = COUITheme.colorScheme.secondaryContainer,
            ),
        ) {
            OverlayDropdownPreference(
                title = "Dropdown Selection",
                items = dropdownOptions,
                selectedIndex = dropdownSelectedOption,
                onSelectedIndexChange = { dropdownSelectedOption = it }
            )
            
            SwitchPreference(
                title = "Switch Option",
                checked = switchState,
                onCheckedChange = { switchState = it }
            )
        }
        
        Spacer(Modifier.height(12.dp))
        
        Row(
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                text = "Cancel",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(20.dp))
            TextButton(
                text = "Confirm",
                onClick = { showDialog = false }, // Close dialog
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary() // Use theme color
            )
        }
    }
}
```

### Dialog with Color Picker

```kotlin
var showColorDialog by remember { mutableStateOf(false) }
var selectedColor by remember { mutableStateOf(Color.Red) }

Scaffold {
    TextButton(
        text = "Select Color",
        onClick = { showColorDialog = true }
    )
    
    OverlayDialog(
        title = "Select Color",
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
                    text = "Cancel",
                    onClick = { showColorDialog = false } // Close dialog
                )
                TextButton(
                    modifier = Modifier.weight(1f),
                    text = "Confirm",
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
