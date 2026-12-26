# Weight Tracker

Android-first Compose Multiplatform receiver for CM3-HM scales, built with the
[Kotlin Toolchain](https://kotlin-toolchain.org/0.15/). Measurements stay local;
only finalized weight is exported to Health Connect after authorization.

- [/androidApp](./androidApp) contains the Android application.
- [/composeApp](./composeApp) is the Wizard's shared module, renamed and adapted for this application.
  Common code is in `src`; sibling `src@<platform>` folders contain platform-specific code.
- The iOS application entry point is not yet integrated; shared iOS modules can still be compiled.
- `domain`, `core`, `feature`, `platform`, and `sdk_cm3_hm` contain the supporting modules.

The project is adapted from the official [Kotlin Multiplatform Wizard](https://kmp.jetbrains.com/)
with Android, iOS, shared Compose UI, tests, and **Kotlin Toolchain** selected.
The unmodified, checksum-pinned wrapper uses Kotlin Toolchain **0.15.0**, with
its bundled Kotlin 2.5.0, Compose 1.13.0, and KSP2 tooling. Android supports API
28 and newer. Room 2.8.5 and bundled SQLite 2.7.1 use separate schema export
directories per target. Health Connect 1.1.0 is the current stable SDK.

The `kotlin` (macOS/Linux) and `kotlin.bat` (Windows) scripts in the project root are self-bootstrapping wrappers for the Kotlin Toolchain: they download the pinned toolchain version on first use, so no separate installation is required. Build the whole project with `./kotlin build`.

### Running

Use the run configurations provided by the run widget in your IDE's toolbar. You can also run each module from the command line:

- Android app: `./kotlin run -m androidApp`
- iOS app: not yet available.

### Testing

```sh
./kotlin test -p jvm -m sdk_cm3_hm -m domain -m data -m scale
./kotlin test -p android -m android
./kotlin build -p android -m androidApp
./kotlin build -p iosSimulatorArm64 -m composeApp
```

Module selectors use directory names: `data` selects `core/data`, and `android`
selects the platform adapter, not `androidApp`.

Android build and shared iOS simulator compilation have been verified. Focused
tests cover protocol/calculation behavior, measurement timing, domain exports,
Room transactions, and weight-only record mapping. An emulator smoke test
verified profile setup, profile persistence across app restart/reinstall,
History/Settings navigation, and native Bluetooth permission denial.

### Scope and remaining validation

- One profile and one CM3-HM; scanning only while the app is foregrounded.
- Retry exports once on foreground entry, after authorization, or via Settings.
  No scheduled worker, cloud sync, or Health Connect reads.
- Physical CM3-HM reception and actual Health Connect writes still require a
  supported phone and scale. Emulator tests cannot validate BLE scale reception.
- iOS shared code compiles; the iOS app, CoreBluetooth, and HealthKit adapters
  are deferred. Review the SDK's [compatibility/licensing notes](sdk_cm3_hm/README.md)
  before distributing it separately.
- Keep changes small; prefix commit subjects with their owning module, for
  example `[feature:scale]`, `[core:data]`, or `[build]`.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html), [Kotlin Toolchain](https://kotlin-toolchain.org/dev/), [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/).
