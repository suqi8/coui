# Best Practices

COUI is based on [Miuix](https://github.com/compose-miuix-ui/miuix) and shares the same component API surface, so patterns from the wider Miuix ecosystem apply directly to COUI. Below are some example applications built with COUI or Miuix, showcasing how to apply the components and design principles in real-world projects.

## Example Applications
The example application of this project itself demonstrates how to build interfaces using all the components included in COUI. You can find usage and examples of various components in the example application to better understand and use the COUI UI library.

## Projects Using COUI

The following open-source projects depend on COUI (`io.github.suqi8.coui.kmp`).

| Project | Description |
| --- | --- |
| [OShin](https://github.com/suqi8/OShin) | Xposed module for OPPO unlocked devices; fully demonstrates how to create more diverse components based on COUI |
| [NPatch](https://github.com/7723mod/NPatch) | Root-free Xposed framework based on LSPatch / LSPosed; its manager app is built with COUI |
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

## Projects from the Miuix Ecosystem

COUI shares its component API with Miuix, so these Miuix projects are useful references too.

### Updater-KMP

[Updater-KMP](https://github.com/YuKongA/Updater-KMP) is a tool developed using Kotlin Multiplatform technology to fetch Xiaomi system updates. This project demonstrates how to use Miuix UI components to build a consistent cross-platform user interface.

### StatusBarLyric

[StatusBarLyric](https://github.com/Block-Network/StatusBarLyric) is an Xposed application that displays the currently playing music lyrics in the status bar. This project demonstrates how to use Miuix components in conjunction with Xposed.

### XiaomiHelper

[XiaomiHelper](https://github.com/HowieHChen/XiaomiHelper) is an Xposed module for Xiaomi unlocked devices, offering various system optimization and feature enhancement options. This project demonstrates how to use Miuix to build complex multifunctional applications.

### HyperStar

[HyperStar](https://github.com/YunZiA/HyperStar) is an Xposed system interface customization module for Xiaomi unlocked devices. This project showcases the application of Miuix in complex interface layouts.

### Payload-Dumper-Compose

[Payload-Dumper-Compose](https://github.com/rcmiku/Payload-Dumper-Compose) is an Android system image extraction tool based on Jetpack Compose.

### Lyricon

[Lyricon](https://github.com/proify/lyricon) is a Xposed module that extends the status bar lyrics for the Android system.

### InstallerX Revived

[InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived) is a modern Android package installer featuring switchable Material 3/Miuix aesthetics, universal support for file formats, and advanced installation capabilities via Shizuku or Root.
