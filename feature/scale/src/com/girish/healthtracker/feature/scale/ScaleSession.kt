package com.girish.healthtracker.feature.scale

import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.sdk.cm3hm.BodyComposition
import com.girish.sdk.cm3hm.CompositionCalculator
import com.girish.sdk.cm3hm.CompositionProfile
import com.girish.sdk.cm3hm.CompositionSex
import com.girish.sdk.cm3hm.MeasurementAssembler
import com.girish.sdk.cm3hm.ScaleEvent
import com.girish.sdk.cm3hm.ScaleReading
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import kotlin.time.TimeSource

data class ScaleSessionState(val liveWeightKg: Double? = null, val waitingForImpedance: Boolean = false)

class ScaleSession(
    private val scanner: ScaleScanner,
    private val profile: () -> Profile?,
    private val onCompleted: suspend (ScaleReading, BodyComposition) -> Unit,
    private val elapsedMs: () -> Long = monotonicClock(),
) {
    private val assembler = MeasurementAssembler()
    private val mutableState = MutableStateFlow(ScaleSessionState())
    val state = mutableState.asStateFlow()
    private val mutex = Mutex()

    fun pause() {
        assembler.cancelPending()
        mutableState.value = ScaleSessionState()
    }

    suspend fun run() = coroutineScope {
        launch {
            scanner.advertisements.collect { advertisement ->
                mutex.withLock {
                    if (scanner.state.value != ScanState.Scanning) return@withLock
                    consume(assembler.accept(
                        advertisement.companyId,
                        advertisement.manufacturerData,
                        elapsedMs(),
                        advertisement.receivedAtEpochMs,
                    ))
                }
            }
        }
        launch {
            while (true) {
                delay(100)
                mutex.withLock {
                    if (scanner.state.value == ScanState.Scanning) consume(assembler.tick(elapsedMs()))
                    else pause()
                }
            }
        }
    }

    private suspend fun consume(events: List<ScaleEvent>) {
        for (event in events) {
            when (event) {
                is ScaleEvent.LiveWeight -> mutableState.value = ScaleSessionState(event.weightKg)
                is ScaleEvent.AwaitingImpedance -> mutableState.value = ScaleSessionState(event.weightKg, true)
                is ScaleEvent.Completed -> {
                    mutableState.value = ScaleSessionState()
                    val currentProfile = checkNotNull(profile()) { "Set up a profile before scanning." }
                    val date = Instant.fromEpochMilliseconds(event.reading.measuredAtEpochMs)
                        .toLocalDateTime(TimeZone.currentSystemDefault()).date
                    val calculated = CompositionCalculator.calculate(
                        event.reading.weightKg,
                        event.reading.impedanceOhms,
                        CompositionProfile(
                            currentProfile.heightCm,
                            currentProfile.ageAt(date),
                            if (currentProfile.sex == BodyCompositionSex.MALE) CompositionSex.MALE else CompositionSex.FEMALE,
                        ),
                    )
                    onCompleted(event.reading, calculated)
                }
            }
        }
    }
}

internal fun monotonicClock(): () -> Long {
    val origin = TimeSource.Monotonic.markNow()
    return { origin.elapsedNow().inWholeMilliseconds }
}
