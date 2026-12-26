# Weight Tracker

## Introduction

An independent Android-first Compose Multiplatform receiver targeting CM3-HM
body-composition scales. Measurements stay local; with permission, finalized
weight can be exported to Health Connect.

[chocoZAP](https://chocozap.jp/price) is a paid gym chain in Japan. Its
[starter kit](https://chocozap.jp/service/starter_kit) includes a body-composition
scale for eligible first-time members, subject to stock. Official scale data
integration requires a paid chocoZAP subscription. This standalone receiver has
no membership check.

## Demo

<video src="docs/video/demo_video.mp4" controls width="320"></video>

[Watch the demo video](docs/video/demo_video.mp4).

## Screenshots

Emulator views with a fictional sample profile and no scale readings.

| Weigh | History |
| :---: | :---: |
| <img src="docs/screenshots/scale.png" alt="Weigh screen" width="220"> | <img src="docs/screenshots/history.png" alt="Empty measurement history" width="220"> |
| **Settings** | **Profile** |
| <img src="docs/screenshots/settings.png" alt="Health Connect settings" width="220"> | <img src="docs/screenshots/profile.png" alt="Profile editor with sample values" width="220"> |

## Project setup

Use IntelliJ IDEA 2026.2.3+ with the Kotlin Toolchain plugin and the Android SDK.
The `./kotlin` wrapper bootstraps **Kotlin Toolchain 0.15.0**, not Gradle.
Android requires API 28+. The iOS app entry point is not yet integrated.

```sh
./kotlin run -m androidApp
./kotlin test -p jvm -m sdk_cm3_hm -m domain -m data -m scale -m profile -m history -m settings -m composeApp
./kotlin test -p android -m android
./kotlin build -p iosSimulatorArm64 -m composeApp
```

Selectors use directory names: `data` is `core/data` and `android` is
`platform/android`. Physical BLE reception and Health Connect writes still need
acceptance testing with a supported phone and scale.

## Architecture

Shared Compose UI uses `AppViewModel` and feature-specific Profile, Scale,
History, and Settings ViewModels with AndroidX Lifecycle 2.11.1. Android's
`Application` owns `AppGraph`, which wires dependencies through plain
constructors; `MainActivity` is lightweight, and `AndroidTrackerApp` bridges
permissions and lifecycle. There is no DI framework or navigation library.
Domain logic is independent of the scale SDK, Room, and platform adapters.
See the [SDK compatibility and licensing notes](sdk_cm3_hm/README.md).
Each feature includes `@Preview` examples using sample state, without ViewModels
or platform services.
Preview modules declare Compose UI tooling on their Android runtime classpath.
After changing module dependencies, reload the project in IntelliJ IDEA before
refreshing previews. The Kotlin Toolchain module format does not provide a
debug-only dependency scope, so tooling is also present in Android release builds.

The shared Compose design system is defined in `core/ui`: warm-paper light and
soft-charcoal dark themes, teal actions, sand dividers, shared spacing and
typography, embedded Bricolage Grotesque display and Instrument Sans UI fonts,
pill-shaped buttons, and the three-destination bottom navigation. Font license
notices are in `core/ui/font-licenses`. Screens use these tokens and shared
controls rather than introducing feature-specific color palettes.

Bluetooth access is requested automatically on opening when needed. Scanning
starts once the profile and permission are ready. **Stop scanning** keeps it
stopped for the current session; **Start weighing** resumes it. A fresh launch
starts automatically again. Scanning pauses in the background.

## Dependency graph

Arrows show direct project-module dependencies from each `module.yaml`; external
libraries and test dependencies are omitted.

```mermaid
graph TD
  app["androidApp"] --> compose["composeApp"] & scale["feature/scale"] & settings["feature/settings"]
  app --> domain["domain"] & data["core/data"] & ble["core/bluetooth"] & sdk["sdk_cm3_hm"] & platform["platform/android"] & ui["core/ui"]
  compose --> profile["feature/profile"] & scale & history["feature/history"] & settings
  compose --> domain & ble & sdk & ui
  profile --> domain & ui & sdk
  scale --> domain & ui & sdk & ble
  history --> domain & ui
  settings --> domain & ui
  ui --> domain
  ble --> domain & sdk
  data --> domain
  platform --> domain & ble
```
