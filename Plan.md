# Android Scale Receiver — Implementation Plan

## Goal

Build an Android-first Compose Multiplatform app that passively receives
measurements broadcast by the CM3-HM scale over Bluetooth Low Energy (BLE),
calculates the same body-composition values as the scale's app, and keeps the
user's measurements on the device. On Android, write only finalized weight
measurements to Health Connect when the user grants access. Keep shared code
portable so an iOS app can be added later.
This is a separate project from OpenFit; no OpenFit backend or cloud account is
needed.

## Starting point and reference implementation

The app is being implemented as a separate Git repository. Use small, focused
commits with the owning module tag at the start of each subject, for example
`[sdk_cm3_hm] Add manufacturer frame decoder`. Repository-wide setup uses
`[build]` and planning/documentation uses `[docs]`.

Confirmed MVP configuration: **Weight Tracker**, application ID
`com.girish.healthtracker`, minimum Android 9 (API 28), foreground-only BLE
scanning. Physical scale/device validation is required before declaring the MVP
complete.

The sibling
`cm3-hm/` project already implements and tests the CM3-HM advertisement decoder,
measurement assembly, and WLA07 body-composition algorithm:

- `cm3-hm/custom_components/cm3hm/cm3hm.py` is the protocol/algorithm source.
- `cm3-hm/tests/test_integration.py` exercises frame handling and measurement
  timing with simulated advertisements.
- `cm3-hm/tests/test_algorithm.py` checks calculated values against vendor
  native-library references.

Port behavior rather than introduce a new protocol interpretation. Preserve
attribution/limitations from the source documentation where applicable; the
body-composition results are estimates, not medical measurements.

## What "port" means

The app will implement the required scale logic in shared Kotlin. This is a
focused implementation of the protocol decoder, weight/impedance handling,
measurement assembly, and WLA07 calculations in the standalone `:sdk_cm3_hm`
library—not a translation of the whole Python project. The Home Assistant
integration, its config flow and sensors, and the Python BLE client are not part
of the app. Keep the Python implementation unchanged as a reference and use
its test vectors and expected results to verify Kotlin behavior. BLE scanning
and health-store writes use platform APIs.

## Modular project structure

Use a Gradle Kotlin Multiplatform project with Compose Multiplatform UI.
Implement the MVP on Android first, but keep the UI, domain, protocol,
calculations, and data contracts in shared source sets and compile-check those
source sets for iOS. Platform APIs stay behind interfaces.

```text
health-tracker-app/
  composeApp/                 App entry points, navigation, and dependency wiring
  feature/
    profile/                  Profile setup and editing UI
    scale/                    BLE status, live weight, and latest reading UI
    history/                  Measurement list and detail UI
    settings/                 Profile links and health-export status/permission UI
  domain/                     Shared models, use cases, and repository/health-store contracts
  core/
    ui/                       Shared theme and reusable Compose components
    bluetooth/                Common BLE contract, advertisement models, and scan state
    data/                     Room KMP entities/DAOs and repository implementations
  sdk_cm3_hm/                 Standalone KMP library for CM3-HM protocol and calculations
  platform/
    android/                  Android BLE + Health Connect implementations
    ios/                      Deferred CoreBluetooth + HealthKit implementations
```

All shared modules use `commonMain`. `:composeApp` provides the Android entry
point and composes feature screens with platform implementations; configure an
iOS target for shared-code compile checks, but defer the iOS app entry point.
Each `:feature:*` module owns its screen/state and depends on `:domain` and
`:core:ui`; feature-specific integrations are explicit dependencies (the scale
feature uses the BLE contract and SDK, and profile editing uses the SDK to
recalculate derived values). `:domain` owns business models, use cases,
repository interfaces, and the weight-health-store contract; it has no
dependency on BLE, the CM3-HM SDK, data implementations, or platform APIs.
`:core:bluetooth` owns the common BLE scanner interface, raw advertisement
model, and scan-state types. `:sdk_cm3_hm` is a standalone KMP library; it
accepts plain manufacturer data and owns CM3-HM frame decoding, measurement
assembly, weight rounding, impedance correction, and WLA07 calculations. It
has no app, Android, iOS, or Compose dependencies. Treat it as a reusable
third-party-style artifact with a small stable public API, independent tests,
and its own version. `:core:data` implements `:domain` repository contracts
using Room KMP. `:platform:android` implements the BLE interface with Android
Bluetooth APIs and writes weight to Health Connect. `:platform:ios` is deferred
and will implement the same BLE interface with Apple's CoreBluetooth and weight
writes with HealthKit. The app module depends on implementations for
composition/wiring; feature and domain code does not depend on data/platform
implementations.

### Gradle modules and MVP scope

| Gradle module | MVP? | Responsibility |
|---|---:|---|
| `:composeApp` | Yes | Android app entry point, navigation, dependency wiring; configure the iOS target so shared code can be compiled |
| `:feature:profile` | Yes | Profile setup and editing |
| `:feature:scale` | Yes | Scale scan state, live weight, and latest measurement |
| `:feature:history` | Yes | Measurement history and details |
| `:feature:settings` | Yes | Health Connect weight-export status/permission UI and profile settings entry |
| `:core:ui` | Yes | Shared Compose theme and common UI components |
| `:domain` | Yes | Shared models, use cases, repositories, and weight-health-store contract |
| `:core:bluetooth` | Yes | Platform-neutral scanner contract, advertisement data, and scan states |
| `:core:data` | Yes | Room KMP schema, DAOs, repositories, and export-status persistence |
| `:sdk_cm3_hm` | Yes | Standalone CM3-HM protocol, measurement assembly, and WLA07 library |
| `:platform:android` | Yes | Android BLE scanning, permissions, and Health Connect `WeightRecord` writes |
| `:platform:ios` | No; deferred | iOS app/platform adapters: CoreBluetooth and HealthKit `bodyMass` writes |

The feature modules, `:domain`, and shared core are Kotlin Multiplatform
modules with Compose where needed. Android platform code is implemented in the
MVP. The iOS module is added when iOS implementation begins; no iOS app
behavior is in the Android MVP.

### `:domain` responsibilities

Keep one `:domain` module for the MVP. It owns profile and measurement models,
business validation/use cases, repository interfaces, and the platform-neutral
weight-health-store contract. It does not decode BLE frames, run the
CM3-HM-specific algorithm, know about Room, or import Android/Apple APIs.

`:feature:scale` owns the scale session coordinator: consume `:core:bluetooth`
advertisements, pass them to `:sdk_cm3_hm`, then send completed measurements
through domain use cases for local persistence and weight export.
`:feature:profile` uses the SDK when a profile edit requires recalculating
stored derived values, and saves the results through domain contracts.

`:core:data` depends on `:domain` and implements its repository interfaces.
Feature modules depend on `:domain`, not `:core:data`; `:composeApp` is the
composition root and depends on both to construct the Room-backed repositories
and inject them into features. This keeps UI features testable and independent
of the persistence implementation.

Do not split `:domain` into more Gradle modules yet. Organize it with packages
such as `profile`, `measurement`, and `health` first. Split only if those areas
gain independent APIs, consumers, or meaningful build/test boundaries.

### Module dependency diagram

Arrows point from a consuming module to the module it depends on. The dashed
iOS edges are deferred until the iOS phase.

```mermaid
flowchart TD
    app[":composeApp"]

    subgraph features["Shared feature modules"]
        profile[":feature:profile"]
        scale[":feature:scale"]
        history[":feature:history"]
        settings[":feature:settings"]
    end

    subgraph core["Shared core modules"]
        ui[":core:ui"]
        ble[":core:bluetooth"]
        data[":core:data"]
    end

    domain[":domain"]
    sdk[":sdk_cm3_hm"]
    android[":platform:android"]
    ios[":platform:ios (deferred)"]

    app --> profile
    app --> scale
    app --> history
    app --> settings
    app --> android
    app --> data
    app --> domain
    app -.-> ios

    profile --> domain
    profile --> ui
    profile --> sdk
    scale --> domain
    scale --> ui
    scale --> ble
    scale --> sdk
    history --> domain
    history --> ui
    settings --> domain
    settings --> ui

    data --> domain
    android --> ble
    android --> domain
    ios -.-> ble
    ios -.-> domain
```

### Platform contracts and construction

Define platform-neutral interfaces and data types in shared core modules; do
not expose Android or Apple framework types to shared code:

- `:core:bluetooth` defines `ScaleScanner`, scan state, and raw manufacturer
  advertisements using common Kotlin data types. `:sdk_cm3_hm` accepts the
  company ID and manufacturer bytes as plain values and processes CM3-HM frames.
- `:domain` defines `WeightHealthStore`, which reports availability and
  authorization, requests permission to write weight, and writes one
  timestamped weight record.
- `MeasurementRepository` and `ProfileRepository` expose local persistence.

`:platform:android` implements `ScaleScanner` with Android BLE APIs and
`WeightHealthStore` with Health Connect. The deferred `:platform:ios` implements
the same contracts with CoreBluetooth and HealthKit. `:composeApp` constructs
and injects the platform implementations. `:feature:scale` coordinates
scanner -> SDK -> domain persistence/export contracts; features never depend on
the data or platform implementation modules.

Use interface-based dependency injection for long-lived services such as BLE
scanning and health-store access. Use `expect`/`actual` narrowly for platform
construction that genuinely differs, such as creating the Room database with
each platform's file path or creating the platform dependency bundle. Do not
mirror every platform service with `expect`/`actual`; keep behavior behind
testable interfaces.

### Platform scope

- **MVP:** Android app, Android BLE scanner, Room persistence, and Health Connect
  weight export only.
- **Prepared for later iOS:** shared Compose UI and business logic compile for
  iOS; the iOS app shell, CoreBluetooth scanner, HealthKit authorization/write
  flow, and device testing are a later phase.
- HealthKit is Apple's health-data store, not a bridge to Health Connect. The
  later iOS app would write only body weight as HealthKit's `bodyMass` quantity;
  neither platform automatically copies records into the other platform's
  store.

## Proposed Room schema (version 1)

Use three tables. Store timestamps as UTC epoch milliseconds, with the
measurement's zone offset stored separately for Health Connect's weight record.
Keep raw scale inputs so calculated values can be recomputed if the profile
changes.

### `profile`

One row for the initial single-profile MVP; use a fixed primary key such as
`default`.

| Column | Type | Purpose |
|---|---|---|
| `id` | TEXT, primary key | Fixed key for the one profile |
| `height_cm` | INTEGER | Required WLA07 profile input |
| `birth_year` | INTEGER | Required profile input |
| `birth_month` | INTEGER, nullable | Optional month used to calculate age |
| `body_composition_sex` | TEXT | WLA07 algorithm input (`male` or `female`) |
| `updated_at_epoch_ms` | INTEGER | Last profile edit |

### `measurements`

One row per completed scale reading. Index by measurement time descending for
the history screen.

| Column | Type | Purpose |
|---|---|---|
| `id` | TEXT, primary key | Stable UUID for this reading |
| `measured_at_epoch_ms` | INTEGER | Scale measurement time |
| `zone_offset_seconds` | INTEGER, nullable | Offset at measurement time |
| `weight_kg` | REAL | Required raw scale measurement |
| `impedance_ohms` | REAL, nullable | Raw input; null for weight-only readings |
| `heart_rate_bpm` | INTEGER, nullable | Present only if supplied by the scale |
| `bmi`, `target_weight_kg`, `obesity_degree_pct` | REAL/INTEGER, nullable | Calculated values |
| `body_fat_pct`, `muscle_pct`, `skeletal_muscle_pct` | REAL, nullable | Calculated percentages |
| `subcutaneous_fat_pct`, `visceral_fat` | REAL, nullable | Calculated values |
| `bone_mass_kg`, `water_pct`, `protein_pct` | REAL, nullable | Calculated values |
| `bmr_kcal`, `body_age`, `lean_mass_kg` | INTEGER/REAL, nullable | Calculated values |

Calculated columns are nullable because weight-only readings lack impedance
and some profile-dependent values may be unavailable. On profile edits,
recalculate derived columns from the stored raw weight, impedance, timestamp,
and current profile in a transaction; keep raw measurements unchanged.

### `health_connect_weight_exports`

An export outbox with one row per completed measurement. It represents only
Health Connect weight writes. Use `measurement_id` as both primary key and
foreign key to `measurements` with cascade delete; index by status for retries.
Keep only the information needed to report export state and find work to retry.

| Column | Type | Purpose |
|---|---|---|
| `measurement_id` | TEXT, primary/foreign key | Source local reading |
| `status` | TEXT | `PENDING`, `WRITTEN`, `NEEDS_PERMISSION`, or `RETRYABLE_FAILURE` |

Create the measurement and its weight-export row in one Room transaction. A
Health Connect failure updates only export state, never rolls back or discards
the local measurement. Keep non-health preferences in DataStore rather than
adding a general settings table. Export the Room schema and add explicit
migrations; do not use destructive migration fallback.

Derive the Health Connect `clientRecordId` from the measurement UUID and use a
fixed initial client-record version; neither needs its own database column.
The measurement already contains the weight and timestamp. Keep detailed
attempt/error information transient unless later product requirements need
persistent diagnostics.

## Health Connect write and retry behavior

1. Save the completed measurement and a `PENDING` weight-export row locally in
   one Room transaction.
2. If Health Connect is available and `WRITE_WEIGHT` is granted, call the SDK
   immediately after that transaction. On success, mark the row `WRITTEN`.
3. If permission is missing or revoked, mark it `NEEDS_PERMISSION`; do not keep
   prompting or retrying until the user grants access.
4. If the provider is unavailable or the write otherwise fails, keep the local
   reading, mark it `RETRYABLE_FAILURE`, and show a retry state.
5. Retry pending/failed weights once when the app next enters the foreground,
   after permission is granted, or when the user taps **Retry**. Do not run a
   tight retry loop or add scheduled/background retries in the MVP.
6. Reuse the same deterministic client record ID on every attempt so a retry
   after an ambiguous failure cannot create a duplicate.

## Design system plan

Build the shared design system in `:core:ui` before implementing feature
screens. Keep it small and based on actual app needs:

1. Define a Material 3 light/dark color scheme, typography scale, spacing,
   shapes, and semantic colors for scan/export states.
2. Add reusable Compose components for metric/value cards, status banners,
   primary actions, form fields/validation, history rows, empty/error/loading
   states, and permission/export explanations.
3. Apply accessibility from the start: readable contrast, scalable text,
   TalkBack labels/state descriptions, and appropriately sized touch targets.
4. Add previews for key components and screens in light/dark and compact/large
   text configurations. Validate the shared system on Android; keep shared
   components free of platform APIs so iOS can use them later.

## Proposed UI flow

Use Material 3 UI with Compose Multiplatform. Screens live in their respective
`:feature:*` modules' `commonMain`; app navigation is in `:composeApp`.
Platform entry points and native permission flows remain platform-specific.

1. **First-run profile setup** (`:feature:profile`)
   - Collect height, birth year, optional birth month, and the sex input needed
     by the WLA07 algorithm.
   - Validate required values and explain that body-composition figures are
     estimates. Save the profile locally, then open the Scale screen.

2. **Scale / live measurement** (`:feature:scale`)
   - Show BLE state and a clear action/status for Bluetooth disabled,
     permission needed, scanning, or waiting for a scale.
   - Show changing live weight while the user stands on the scale.
   - For a stable reading, show that impedance is being awaited; after five
     seconds, complete as weight-only if impedance did not arrive.
   - Show the latest completed reading and its available calculated metrics.

3. **History** (`:feature:history`)
   - Show readings newest-first with date/time, weight, and body-fat summary
     when available.
   - Provide a clear empty state before the first reading.
   - Tapping a row opens its detail screen.

4. **Measurement details** (`:feature:history`)
   - Show measurement time, weight, impedance/heart rate when present, and all
     calculated values available for that reading.
   - Clearly distinguish unavailable values and include a note that estimates
     are not medical measurements.
   - Show whether this reading's weight was written to Health Connect; make
     clear that no other metrics are sent there.

5. **Settings** (`:feature:settings`)
   - Provide profile review/editing, with recalculation of stored derived
     values after profile changes.
   - Embed the Health Connect status/permission controls from
     the Android health-export capability.

6. **Health Connect access/status** (`:feature:settings` with Android adapter)
   - Explain that only finalized weight readings are written, then offer the
     system Health Connect permission flow for `WRITE_WEIGHT` only.
   - Show unavailable provider, permission required/revoked, successful export,
     and retryable failure states; offer **Retry** for pending/failed records.
   - Do not request Health Connect read access or permissions for any other
     data type. This adapter is Android-only; the shared UI uses a platform
     capability/status interface.

Use a simple bottom navigation with **Scale**, **History**, and **Settings**.
Bluetooth and Health Connect consent remain explicit Android system permission
flows, preceded by in-app rationale. Health Connect availability/status belongs
in Settings and per-reading export status belongs in measurement details.

## Proposed MVP

- Compose Multiplatform app, implemented in Kotlin, with Android as the only
  fully implemented MVP target.
- Set up one profile (height, birth year/month, and sex); keep profile and
  readings local to the device.
- Scan for the CM3-HM while the app is open. Show Bluetooth/permission/scanning
  status and the live weight when available.
- Receive stable weight and impedance frames, combine them into one reading,
  and fall back to a weight-only reading if impedance does not arrive in time.
- Show the latest reading and a simple, date-ordered measurement history.
- Calculate and display BMI, target weight, and body-composition values when
  impedance is present.
- Save each completed reading locally, then export only its finalized weight
  to Health Connect after the user grants weight-write permission. Do not export
  live weight or any impedance/body-composition/heart-rate/profile data.
- Keep the app usable if Health Connect is unavailable or permissions are
  declined; show export/permission status and allow retry.

All impedance and body-composition values, heart rate, live weight, and profile
data remain local to the app. Health Connect receives only one `WeightRecord`
per finalized stable reading (including a weight-only reading after the
impedance timeout). Do not read from Health Connect or request any other
Health Connect permission.

Background scanning, multiple profiles, additional export formats, cloud sync,
and support for other scale models are outside the initial MVP unless requested.

## Implementation work breakdown

Work packages are ordered by dependency. Each package should pass its focused
tests/build checks before the next integration layer is added.

1. **Confirm constraints and toolchain**
   - Choose the minimum Android version and physical test device.
   - Confirm foreground-only BLE scanning for the MVP; background/screen-off
     scanning remains out of scope unless explicitly added.
   - Select compatible Kotlin, Compose Multiplatform, Room KMP, Android Gradle
     Plugin, and Health Connect SDK versions.
   - Confirm Android application ID, display name, and signing/development
     assumptions.
   - **Exit:** platform/toolchain choices support the planned KMP modules and
     Room schema; unresolved choices are recorded before scaffolding.

2. **Scaffold the Gradle/KMP project**
   - Create the modules in the dependency diagram and configure version
     catalogs, common source sets, Android target, and iOS shared-code compile
     target.
   - Configure module conventions, Compose Multiplatform, Kotlin test tasks,
     Room schema export, and dependency injection/wiring approach.
   - Add minimal Android launch/navigation shell and verify module dependency
     boundaries compile.
   - **Exit:** clean checkout builds the Android shell and compiles shared code
     for the iOS target; no iOS app behavior is required yet.

3. **Build the standalone `:sdk_cm3_hm` library**
   - Define a small public Kotlin API over company ID/manufacturer bytes,
     profile inputs, decoded frames, completed readings, and calculation
     results.
   - Implement checksum/de-XOR validation, frame decoding, vendor-compatible
     weight rounding, impedance correction, live/stable measurement assembly,
     the 5-second impedance wait, and 30-second duplicate suppression.
   - Port WLA07 calculations, including compatible float precision and
     rounding.
   - Add `commonTest` fixtures for valid/invalid frames, edge cases, and
     reference calculations from the Python/native-library tests.
   - Keep the SDK independent of app, UI, BLE platform APIs, persistence, and
     Health Connect; document and version its public API independently.
   - **Exit:** SDK tests match established reference values within existing
     tolerances and run without Android/iOS.

4. **Define the domain and repository contracts**
   - Add shared profile/measurement/export-status models and validation.
   - Define profile and measurement repository interfaces and use cases for
     saving completed readings, observing history, and updating the profile.
   - Define the platform-neutral `WeightHealthStore` contract; keep domain
     independent of Bluetooth, `:sdk_cm3_hm`, Room, and platform APIs.
   - **Exit:** domain tests use fakes only and its Gradle module has no
     implementation-layer dependencies.

5. **Implement Room KMP persistence**
   - Add the `profile`, `measurements`, and minimal
     `health_connect_weight_exports` tables from the schema above.
   - Implement DAOs/repositories, descending-time history queries, the
     measurement-plus-pending-export transaction, and profile update writes.
   - Add Room database builders for supported targets, schema export, explicit
     migrations, and DAO/repository tests.
   - **Exit:** data tests verify persistence, ordering, transaction behavior,
     status updates, and migration safety; no destructive migration fallback.

6. **Implement BLE abstraction and Android scanning**
   - Define `ScaleScanner`, raw advertisement, and scan-state types in
     `:core:bluetooth`.
   - Implement Android scanning in `:platform:android` with
     version-appropriate Bluetooth permissions and foreground lifecycle.
   - Deliver manufacturer data to shared code without Android framework types;
     handle Bluetooth disabled, denied permission, scan errors, and stop/start.
   - **Exit:** adapter tests/fakes cover lifecycle and error states; a physical
     Android device receives CM3-HM advertisements while the app is foregrounded.

7. **Connect scale processing to the app**
   - In `:feature:scale`, coordinate scanner events with `:sdk_cm3_hm`, the
     current profile, and domain persistence/export use cases.
   - Present live weight separately from completed readings; persist only
     finalized stable readings, with or without impedance after timeout.
   - **Exit:** end-to-end coordinator tests cover stable/live state,
     impedance pairing, timeout, and duplicates.

8. **Add Android Health Connect weight writing**
   - Implement `WeightHealthStore` in `:platform:android`; check provider
     availability and request only `WRITE_WEIGHT`.
   - Write one timestamped `WeightRecord` for each finalized reading; never
     write live weight or any other metric.
   - Update the local export status on success/failure. Reuse a deterministic
     client record ID; retry on app foreground, after permission grant, or on
     explicit user action, with no tight loop or scheduled worker.
   - Add permission rationale and provider/permission/failure handling.
   - **Exit:** tests verify only weight is written and retrying cannot create
     duplicate records; denied/unavailable states preserve local data.

9. **Build the shared design system**
   - Define Material 3 light/dark color schemes, typography, spacing, shapes,
     and semantic scan/export state colors in `:core:ui`.
   - Build reusable metric cards, status banners, forms, list rows, actions,
     and loading/empty/error/permission states.
   - Check contrast, scalable text, TalkBack semantics, and touch targets; add
     previews for key components in light/dark and large-text configurations.
   - **Exit:** design tokens/components are approved and reusable by all feature
     modules without platform dependencies.

10. **Implement feature screens and navigation**
    - `:feature:profile`: first-run setup, editing, validation, and SDK-backed
      recalculation of stored profile-dependent results.
    - `:feature:scale`: scan/permission states, live weight, waiting for
      impedance, latest reading, and available metrics.
    - `:feature:history`: newest-first list, empty state, and detailed readings.
    - `:feature:settings`: profile entry and explicit weight-only Health Connect
      authorization/status/retry UI.
    - `:composeApp`: bottom navigation, first-run routing, platform dependency
      injection, and app lifecycle wiring.
    - **Exit:** Compose tests cover primary flows, permission states, empty and
      error states, and visible export status; screens depend on contracts, not
      Room or Android APIs.

11. **Integrate and validate the Android MVP**
    - Run SDK/domain/data/feature tests, Android build/lint, and shared iOS
      compile checks.
    - On a physical device, verify discovery, live/stable weight, impedance,
      timeout fallback, duplicate suppression, denied Bluetooth permission,
      and pause/resume.
    - Verify Room history survives restart; confirm Health Connect receives
      only weight, permission denial/revocation is handled, and retries are
      duplicate-safe.
    - Document build/install/run steps and known device/OS limitations.
    - **Exit:** all MVP acceptance criteria below pass.

12. **Implement iOS after the Android MVP**
    - Add the iOS app shell, `CoreBluetooth` scanner, HealthKit authorization,
      and weight-only `bodyMass` writes.
    - Validate Room KMP/database setup and shared UI on iOS, then test on a
      physical iPhone.
    - **Exit:** iOS acceptance criteria are defined and tested separately;
      HealthKit remains independent of Android Health Connect.

## MVP acceptance criteria

- A supported Android device discovers the CM3-HM without pairing.
- Valid scale broadcasts produce correctly rounded live/stable weight; invalid
  checksum or unrelated advertisements are ignored.
- A stable weight is paired with impedance when received within five seconds;
  otherwise a weight-only reading is saved.
- Duplicate final broadcasts do not create repeated readings during the
  suppression window.
- Calculated values match the established reference cases within the existing
  tolerances.
- Profile and measurement history remain available after app restart, with no
  network dependency.
- With Health Connect available and `WRITE_WEIGHT` granted, each finalized
  scale weight is written at the measurement time; retrying does not create
  duplicates and no other metric is written.
- Denied/revoked Health Connect permissions or provider unavailability do not
  lose local measurements and are communicated to the user.

## Decisions to confirm before implementation

- Minimum Android version and intended test phone(s).
- Foreground-only scanning is the MVP default; confirm if screen-off/background
  reception is required before scaffolding.
- The MVP scope is one CM3-HM and one profile; adding other scales/profiles is
  a separate scope decision.

## Deferred iOS phase

After the Android MVP, add the iOS application shell and native adapters:
CoreBluetooth scanning for CM3-HM broadcasts and HealthKit authorization plus
weight-only `bodyMass` writes. Test on a physical iPhone. Do not implement
HealthKit reads or write body-composition metrics.

## Android documentation

- [Health Connect getting started](https://developer.android.com/health-and-fitness/health-connect/get-started)
- [Health Connect data types and permissions](https://developer.android.com/health-and-fitness/health-connect/data-types)
- [Writing and updating Health Connect data](https://developer.android.com/health-and-fitness/health-connect/write-data)