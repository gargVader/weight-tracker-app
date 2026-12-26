# `sdk_cm3_hm`

Kotlin Multiplatform library for decoding ICOMON CM3-HM scale advertisements,
assembling stable measurements, and calculating WLA07 body-composition
estimates. The shared library has no Android, BLE, Room, Health Connect, or
coroutine runtime dependency: the host supplies advertisements, clocks, and
storage.

## Add the module

In this repository, depend on the local Kotlin Toolchain module `//sdk_cm3_hm`.
Although `module.yaml` has publishing settings, this SDK does not yet have a
formal published artifact or documented external coordinates.

All public types are in:

```kotlin
import com.girish.sdk.cm3hm.*
```

## Data flow

1. The host BLE layer selects the desired scale (normally by MAC address) and
   passes its manufacturer-specific data to the SDK. Keep one assembler per
   scale; the SDK does not filter devices or retain a MAC address.
2. The SDK decodes weight and impedance advertisements and emits ordered
   `ScaleEvent`s.
3. Only `ScaleEvent.Completed` represents a finalized reading suitable for
   persistence or export. `LiveWeight` is transient UI state; do not save it as
   a measurement.
4. If the application needs body composition, pass a completed reading and a
   caller-provided profile to `CompositionCalculator`.

The `companyId` is passed separately from the complete manufacturer-data
**value** (which contains the scale's 6-byte MAC followed by its 6-byte
obfuscated payload). For example, common BLE APIs expose a manufacturer-data
map keyed by company ID and give the value without the two company-ID bytes.
Pass that map key and value separately; do not pass an entire advertising
packet or prepend the company-ID bytes to the value.

## Decoder API

`ScaleFrameDecoder.decode(companyId: Int, data: ByteArray)` returns
`FrameDecodeResult.Valid(frame)` or `FrameDecodeResult.Invalid(reason)`.
Invalid reasons are `WRONG_COMPANY_ID`, `TOO_SHORT`, and
`CHECKSUM_MISMATCH`. Valid frames are:

- `DecodedFrame.Weight`: `companyId`, `unitCode`, `grams`, rounded `weightKg`,
  `stable`, `kgDivision`, `lbDivision`, `electrodeCount`, and
  `supportsHeartRate`.
- `DecodedFrame.Impedance`: `companyId`, `unitCode`, `impedanceOhms`,
  nullable `heartRateBpm`, and `frameType`.
- `DecodedFrame.Unknown`: `companyId`, `unitCode`, and `frameType`.

The decoder requires at least 12 data bytes. The company ID's low byte must be
`0xAC`; its high byte is used as the payload XOR key. Weight frames use type
`0xAD`; impedance frames use `0xA6` or `0xAF`. `ScaleFrameDecoder.roundWeight`
is also public and takes the raw grams and division code.

## Assemble measurements

`MeasurementAssembler` has a no-argument constructor. Its
`accept(companyId, data, nowMs)` method returns an ordered `List<ScaleEvent>`.
`nowMs` must be a monotonic elapsed-time value, not epoch time. This overload
uses the same value as the completed reading's timestamp. To keep elapsed-time
logic monotonic while recording wall-clock time, use the four-argument overload:

```kotlin
val events = assembler.accept(
    companyId = companyId,
    data = manufacturerData,
    nowMs = elapsedMs,
    measuredAtEpochMs = epochMs,
)
```

`ScaleEvent` variants:

- `LiveWeight(weightKg)` reports a changed, positive, unstable weight.
- `AwaitingImpedance(weightKg)` reports a new stable weight while the SDK waits
  for its impedance frame.
- `Completed(reading)` carries a finalized `ScaleReading`.

`ScaleReading` contains `weightKg`, nullable `impedanceOhms`, nullable
`heartRateBpm`, and `measuredAtEpochMs`. A stable reading waits up to five
seconds for impedance. Call `tick(nowMs)` periodically while processing a
scale session; after the wait it emits `Completed` with null impedance and
heart rate. A new stable weight received while another is pending completes the
previous reading without impedance before emitting the new
`AwaitingImpedance`. Repeated identical stable weights are suppressed for 30
seconds.

Process every returned event in list order. `accept` may include a timeout
completion from its internal `tick` before events for the newly received
advertisement. Serialize calls to `accept`, `tick`, `cancelPending`, and `reset`
on one host-owned execution context; the assembler does not promise
thread-safety.

`cancelPending()` drops only the in-progress stable reading and preserves repeat
suppression. `reset()` also clears repeat suppression and transient live weight.
When stopping or backgrounding acquisition, stop scanning and the periodic
timer, then choose whether to retain or cancel the pending measurement; call
`reset()` when starting a genuinely new session or changing scale. If the
timer is stopped without a subsequent `tick` or `accept`, a pending reading
will not emit its timeout completion.

## Calculate body composition

The SDK does not infer a profile from a raw `ScaleReading`. Supply height, age,
and sex explicitly:

```kotlin
val profile = CompositionProfile(
    heightCm = 170,
    age = 30,
    sex = CompositionSex.MALE, // or CompositionSex.FEMALE
)

val result = CompositionCalculator.calculate(
    weightKg = reading.weightKg,
    impedanceOhms = reading.impedanceOhms,
    profile = profile,
)
```

`CompositionCalculator.calculate` validates finite positive weight, height
from 1 through 300 cm, nonnegative age, and finite impedance when supplied.
`BodyComposition` always has `bmi`, `targetWeightKg`, and `obesityDegreePct`.
Its impedance-dependent fields—`bodyFatPct`, `musclePct`,
`skeletalMusclePct`, `subcutaneousFatPct`, `visceralFat`, `boneMassKg`,
`waterPct`, `proteinPct`, `bmrKcal`, `bodyAge`, and `leanMassKg`—are nullable.
They are null if impedance is absent or below 10 ohms. These are algorithmic
bioimpedance estimates, not medical measurements.

## End-to-end Kotlin example

The host provides each BLE advertisement and both clocks. This synchronous
example routes every event in order and calculates composition only after
completion. Replace its logging-only persistence hook with your own storage:

```kotlin
val assembler = MeasurementAssembler()
val profile = CompositionProfile(
    heightCm = 170,
    age = 30,
    sex = CompositionSex.MALE,
)

fun persist(reading: ScaleReading) {
    // Replace this logging stub with local storage.
    println("Persist: $reading")
}

fun handle(events: List<ScaleEvent>) {
    for (event in events) {
        when (event) {
            is ScaleEvent.LiveWeight ->
                println("Live weight: ${event.weightKg} kg")

            is ScaleEvent.AwaitingImpedance ->
                println("Stable weight: ${event.weightKg} kg; awaiting impedance")

            is ScaleEvent.Completed -> {
                val reading = event.reading
                persist(reading)
                val composition = CompositionCalculator.calculate(
                    weightKg = reading.weightKg,
                    impedanceOhms = reading.impedanceOhms,
                    profile = profile,
                )
                println("Composition: $composition")
            }
        }
    }
}

fun onManufacturerData(
    companyId: Int,
    manufacturerData: ByteArray,
    elapsedMs: Long,
    epochMs: Long,
) {
    handle(
        assembler.accept(
            companyId = companyId,
            data = manufacturerData,
            nowMs = elapsedMs,
            measuredAtEpochMs = epochMs,
        ),
    )
}

// Invoke periodically with the same monotonic elapsed-time clock.
fun onPeriodicTimer(elapsedMs: Long) {
    handle(assembler.tick(elapsedMs))
}
```

Call these methods on the same serialized context. Supply `elapsedMs` from a
monotonic clock and `epochMs` from a wall clock; do not use epoch time for
timeouts or repeat suppression.

## Compatibility, attribution, and validation status

The protocol behavior and WLA07 calculations were implemented for compatibility
with the sibling [cm3-hm Home Assistant integration](https://github.com/dsypniewski/cm3-hm),
whose algorithm and integration tests served as reference cases. The
coefficients, child target-BMI data, and observed protocol behavior are
attributed to that project; its Python source is not vendored here. The local
reference checkout does not declare a license file or SPDX identifier. Check
the upstream repository's current licensing terms before redistributing
derived material.

The sibling project's native-library comparison reported body-water results
that differ by 0.1 percentage point in roughly 1 case per 10,000. The SDK tests
cover representative reference cases, not that full comparison corpus.
Validation against physical scale hardware is still outstanding, and other
ICOMON scales may use different protocols or algorithms.

## Tests

Run the SDK's JVM tests from the project root:

```sh
./kotlin test -p jvm -m sdk_cm3_hm
```
