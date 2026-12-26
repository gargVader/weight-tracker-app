# `sdk_cm3_hm`

Standalone Kotlin Multiplatform decoder, measurement assembler, and body
composition calculator for ICOMON CM3-HM broadcast scales. The shared source has
no Android, Compose, Room, coroutine, or BLE-library dependency; callers provide
manufacturer-data bytes and clocks.

## API

Package: `com.girish.sdk.cm3hm`

```kotlin
val profile = CompositionProfile(
    heightCm = 170,
    age = 30,
    sex = CompositionSex.MALE,
)

val composition = CompositionCalculator.calculate(
    weightKg = reading.weightKg,
    impedanceOhms = reading.impedanceOhms,
    profile = profile,
)
```

`BodyComposition` always contains BMI, target weight, and obesity degree. Metrics
that need impedance are `null` when impedance is absent or below 10 ohms.
Profile height must be 1–300 cm, age must be nonnegative, and weight must be
finite and positive.

Pass each BLE manufacturer-data entry (with the company ID removed, as Android
and common BLE APIs provide it) to `MeasurementAssembler.accept`. The company
ID is passed separately:

```kotlin
val assembler = MeasurementAssembler()
val events = assembler.accept(companyId, manufacturerData, elapsedRealtimeMs)
```

The three-argument overload uses `nowMs` for both timing and the reading
timestamp. To keep timeout/repeat timing monotonic while storing a wall-clock
timestamp, use the overload with a separate epoch value:

```kotlin
val events = assembler.accept(
    companyId = companyId,
    data = manufacturerData,
    nowMs = elapsedRealtimeMs,
    measuredAtEpochMs = clockEpochMs,
)
```

Call `tick(nowMs)` from the host's timer to finish a stable reading without
impedance after five seconds. `reset()` clears pending state and repeat
suppression. Events are `LiveWeight` for changing unstable frames and
`AwaitingImpedance` when a new stable weight starts a reading, followed by
`Completed`. A completed reading includes optional corrected impedance and heart
rate; repeated stable weights are suppressed for 30 seconds. Use
`cancelPending()` to cancel a pending reading without clearing duplicate
suppression; `reset()` clears both.
Invalid company IDs, short payloads, and checksum failures are ignored by the
assembler and reported as `FrameDecodeResult.Invalid` by
`ScaleFrameDecoder.decode`.

`ScaleFrameDecoder` expects the 6-byte MAC followed by the 6-byte obfuscated
payload. The company ID's low byte must be `0xAC`; its high byte is the XOR key.
Weight frames are type `0xAD`; impedance frames are `0xA6` or `0xAF`.

## Compatibility and limitations

The protocol behavior and WLA07 calculations were implemented for compatibility
with the sibling [cm3-hm Home Assistant integration](https://github.com/dsypniewski/cm3-hm),
with its algorithm and integration tests used as reference cases. The coefficient
and child target-BMI data, and the observed protocol behavior, are attributed to
that project; its Python source is not vendored here. The local reference
checkout does not declare a license file or SPDX identifier, so check the
upstream repository's current licensing terms before redistributing derived
material.

The sibling project's native-library comparison reported body-water results
that differ by 0.1 percentage point in roughly 1 case per 10,000. The SDK's
Kotlin tests cover representative reference cases, not that full comparison
corpus. This SDK has not been validated against physical hardware. Body
composition values are bioimpedance estimates, not medical measurements, and
other ICOMON scales may use different protocols or algorithms.

## Tests

Run the SDK's JVM tests from the project root:

```sh
./kotlin test -p jvm -m sdk_cm3_hm
```
