## COUI

A ColorOS-styled UI library for Compose Multiplatform, based on [Miuix](https://github.com/compose-miuix-ui/miuix).

> Components are calibrated against ColorOS 17 (COUI 17) design: colors, metrics, motion curves and press feedback are transcribed from the real system implementation.
>
> This library is experimental. APIs may change without notice.

[![Kotlin](https://img.shields.io/badge/kotlin-2.4.10-7F52FF)](https://kotlinlang.org/)
[![Compose Multiplatform](https://img.shields.io/badge/compose-1.11.1-4285F4)](https://kotlinlang.org/compose-multiplatform/)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.suqi8.coui.kmp/coui-ui)](https://central.sonatype.com/search?q=g:io.github.suqi8.coui.kmp)
[![License](https://img.shields.io/github/license/suqi8/coui)](LICENSE)

### Supported Platforms

![Android](https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-Native-white?logo=apple)
![macOS](https://img.shields.io/badge/macOS-Native-white?logo=apple)
![Desktop](https://img.shields.io/badge/Desktop-JVM-007396?logo=openjdk)
![JsCanvas](https://img.shields.io/badge/Web-JsCanvas-F7DF1E?logo=javascript&logoColor=white)
![WasmJs](https://img.shields.io/badge/Web-WasmJs-654FF0?logo=webassembly&logoColor=white)

### Documentation & Demo

[![Docs](https://img.shields.io/badge/Docs-VitePress-3EAF7C?logo=vitepress&logoColor=white)](https://suqi8.github.io/coui/)
[![WasmJs Demo](https://img.shields.io/badge/Demo-WasmJs-654FF0?logo=webassembly&logoColor=white)](https://suqi8.github.io/coui/example/)
[![Other](https://img.shields.io/badge/Demo-Other-white?logo=githubactions&logoColor=white)](https://github.com/suqi8/coui/actions/workflows/example.yml)

### Modules

| Module                 | Description                                                                                             |
| ---------------------- | ------------------------------------------------------------------------------------------------------- |
| `coui-ui`              | Core UI component library (automatically includes `coui-core`)                                          |
| `coui-preference`      | Preference components (SwitchPreference, CheckboxPreference, etc.), depends on `coui-ui`                |
| `coui-icons`           | Extended icon library, can be used independently or with `coui-ui` (automatically includes `coui-core`) |
| `coui-blur`            | Blur effect library, can be used independently                                                          |
| `coui-navigation3-ui`  | Navigation3 UI library, can be used independently                                                       |

### Getting Started

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.suqi8.coui.kmp:coui-ui:2.2.0")
            // Optional: Add coui-preference for preference components
            implementation("io.github.suqi8.coui.kmp:coui-preference:2.2.0")
            // Optional: Add coui-icons for more icons
            implementation("io.github.suqi8.coui.kmp:coui-icons:2.2.0")
            // Optional: Add coui-blur for blur effects
            implementation("io.github.suqi8.coui.kmp:coui-blur:2.2.0")
            // Optional: Add coui-navigation3-ui for navigation3 support
            implementation("io.github.suqi8.coui.kmp:coui-navigation3-ui:2.2.0")
            // Other dependencies...
        }
        // Other sourceSets...
    }
    // Other configurations...
}
```

### Usage

- Provide a color scheme via `COUITheme(colors = ...)`, e.g., `lightColorScheme()` or `darkColorScheme()`.

```kotlin
@Composable
fun AppTheme(
    content: @Composable () -> Unit
) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    return COUITheme(
        colors = colors,
        content = content
    )
}
```

- Use `ThemeController` to manage modes and enable Monet dynamic colors. Pass `keyColor` to set a custom seed color.

```kotlin
@Composable
fun AppTheme(
    content: @Composable () -> Unit
) {
    val controller = remember {
        ThemeController(
            ColorSchemeMode.MonetSystem,
            keyColor = Color(0xFF3482FF)
        )
    }
    return COUITheme(
        controller = controller,
        content = content
    )
}
```

### Writing with AI

COUI ships an agent skill, `coui-app` ([`.claude/skills/coui-app`](.claude/skills/coui-app)), that teaches AI coding
assistants to build screens the way ColorOS 17 does: page scaffold, preference cards, material blur, bilingual strings.

- **Claude Code**: copy the folder into your project (or `~/.claude/skills/` for every project). It loads on its own
  when your code uses `io.github.suqi8.coui.kmp` or you ask for a ColorOS-style screen.

  ```bash
  mkdir -p .claude/skills && cp -r <path-to-COUI>/.claude/skills/coui-app .claude/skills/
  ```

  ```powershell
  New-Item -ItemType Directory -Force .claude\skills; Copy-Item -Recurse <path-to-COUI>\.claude\skills\coui-app .claude\skills\
  ```

- **Cursor / Copilot / Codex and others**: copy the same folder anywhere in your project and reference it from the
  tool's rules file (`.cursor/rules/coui.mdc`, `.github/copilot-instructions.md`, `AGENTS.md`), e.g.
  "When writing UI with COUI, follow `.claude/skills/coui-app/SKILL.md` and its `references/`."

More in the [Writing with AI](docs/guide/ai.md) guide.

### Projects Using COUI

The following open-source projects are built with COUI.

| Project | Description |
| --- | --- |
| [NPatch](https://github.com/7723mod/NPatch) | Root-free Xposed framework based on LSPatch / LSPosed; its manager app is built with COUI |
| [OShin](https://github.com/suqi8/OShin) | Xposed module for OPPO unlocked devices; fully demonstrates how to create more diverse components based on COUI |
| [AppMarket](https://github.com/HSSkyBoy/AppMarket) | Open-source app store with multiple sources |
| [bdFun](https://github.com/QxTeak/bdFun) | Light and clean third-party Bilibili client |
| [c17-statusbar](https://github.com/SANWU5/c17-statusbar) | Status bar customization module for ColorOS 17 SystemUI (LibXposed) |
| [coloros-mod](https://github.com/rikumi/coloros-mod) | All-round experience enhancement module for ColorOS |
| [CurrentMusicX](https://github.com/bileizhen/CurrentMusicX) | Native Android client for CurrentMusic, with NetEase Cloud Music and Navidrome libraries |
| [COBO](https://github.com/Costben/COBO) | Third-party Weibo client (Compose Multiplatform) |
| [ONextBox](https://github.com/MiToverG422/ONextBox) | ColorOS optimization and extension toolbox |
| [zaomeng](https://github.com/wkbin/zaomeng) | Chinese novel character distillation, relationship graph and role-play engine (KMP UI) |
| [DeftHand](https://github.com/Joker-x-dev/DeftHand) | All-purpose phone agent that operates the phone from a natural-language request |
| [coogle](https://github.com/zopulus/coogle) | Makes China-edition ColorOS 17 more Google |
| [BiliCO](https://github.com/Costben/BiliCO) | Third-party Bilibili client written from scratch in Compose |
| [colorosicons](https://github.com/zopulus/colorosicons) | Icon generation and redraw tool for ColorOS / OxygenOS / Realme UI |
| [OPlusKey-lsposed](https://github.com/lo0kie/OPlusKey-lsposed) | LSPosed module that remaps the OnePlus / OPPO side key to tap, double-tap and long-press actions |
| [ArtPlus](https://github.com/Costben/ArtPlus) | On-device toolkit that rebuilds third-party icons into native ColorOS style |
| [CherryPick-Icons](https://github.com/immorgue/CherryPick-Icons) | Launcher icon customization module (libxposed API 102) |
| [zeeho-dashboard-next](https://github.com/lswlc33/zeeho-dashboard-next) | Zeeho dashboard NEXT, cross-platform with KMP |
| [maibms](https://github.com/lswlc33/maibms) | Unofficial Android client for Ant BMS battery protection boards (KMP) |
| [OFlow](https://github.com/Kostubet/OFlow) | LSPosed customization and glass effects for ColorOS |
| [ColorOS-SplashScreen-Evolution](https://github.com/Nevkythera/ColorOS-SplashScreen-Evolution) | Restores and customizes the SplashScreen effect on recent ColorOS |
| [Color-lyric](https://github.com/Luckyumimi/Color-lyric) | LSPosed module that shows bilingual lyrics in the ColorOS 16 / 17 Fluid Cloud |
| [liri](https://github.com/rikumi/liri) | Better status bar lyrics |
| [bellterm](https://github.com/nimrc/bellterm) | Android client for Herdr daemons over SSH, with libghostty |
| [Color-Lyric-16](https://github.com/HungNoPro/Color-Lyric-16) | All-in-one LSPosed module for ColorOS 16: Fluid Cloud, lock screen and more |
| [shadereply](https://github.com/Xinhuaaa/shadereply) | LSPosed module for ColorOS 17 that replies to notifications right from the heads-up banner |
| [XenonSU](https://github.com/MineACEx/XenonSU) | KernelSU manager rebuilt on COUI |
| [Tomato-Novel-Downloader-Android](https://github.com/Zaodonggg/Tomato-Novel-Downloader-Android) | Android launcher for Tomato Novel Downloader, with built-in WebView and native search / download pages |
| [chaoxing-ax](https://github.com/ArmorXzz/chaoxing-ax) | Android client that automates Chaoxing course video tasks, with a COUI 17 interface |
| [WebDAVToon](https://github.com/Costben/WebDAVToon) | WebDAV comic reader |
| [WhatWidget](https://github.com/What-dev/WhatWidget) | Custom lock screen widgets for ColorOS / OxygenOS 16 and ColorOS 17 |
| [piano-practice](https://github.com/nimrc/piano-practice) | Beginner piano practice app with USB MIDI input |
| [HuiniaoTimetable](https://github.com/irvingwu0v0/HuiniaoTimetable) | University timetable client in the COUI / ColorOS 17 design language |
| [CAM](https://github.com/WindSakura/CAM) | Cross-platform local media import and archiving tool (Tauri + Compose WasmJs) |
| [Jean-Calcul-Assistant](https://github.com/Loe159/Jean-Calcul-Assistant) | Android assistant derived from ETA, with a COUI interface |
| [Z10-Vip](https://github.com/minhkhoi1516/Z10-Vip) | All-in-one LSPosed module for the iQOO Z10 Turbo Pro |

### Credits

COUI is a fork of [Miuix](https://github.com/compose-miuix-ui/miuix) by YuKongA and the
compose-miuix-ui contributors, rethemed to the ColorOS 17 design language. Both projects are
licensed under Apache-2.0.
