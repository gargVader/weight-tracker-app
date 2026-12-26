package com.girish.healthtracker.feature.scale

import com.girish.healthtracker.bluetooth.Advertisement
import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Profile
import com.girish.sdk.cm3hm.ScaleReading
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ScaleSessionTest {
    @Test
    fun savesStableReadingAfterTimeoutWithoutSavingLiveWeightOrRepeats() = runTest {
        val scanner = FakeScanner()
        val readings = mutableListOf<ScaleReading>()
        val session = ScaleSession(
            scanner,
            { Profile(170, 1990, null, BodyCompositionSex.MALE, 0) },
            { reading, composition -> readings += reading; assertNull(composition.bodyFatPct) },
            { testScheduler.currentTime },
        )
        backgroundScope.launch { session.run() }
        runCurrent()
        scanner.events.emit(weight(stable = false))
        runCurrent()
        assertEquals(70.0, session.state.value.liveWeightKg)
        assertTrue(readings.isEmpty())
        scanner.events.emit(weight(stable = true))
        runCurrent()
        assertTrue(session.state.value.waitingForImpedance)
        advanceTimeBy(4_999)
        runCurrent()
        assertTrue(readings.isEmpty())
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, readings.size)
        assertEquals(1_700_000_000_000, readings.single().measuredAtEpochMs)
        assertNull(readings.single().impedanceOhms)
        assertFalse(session.state.value.waitingForImpedance)
        scanner.events.emit(weight(stable = true))
        runCurrent()
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(1, readings.size)
    }

    @Test
    fun pauseDiscardsIncompleteReadingAndKeepsRepeatSuppression() = runTest {
        val scanner = FakeScanner()
        val readings = mutableListOf<ScaleReading>()
        val session = ScaleSession(
            scanner,
            { Profile(170, 1990, null, BodyCompositionSex.MALE, 0) },
            { reading, _ -> readings += reading },
            { testScheduler.currentTime },
        )
        backgroundScope.launch { session.run() }
        runCurrent()
        scanner.events.emit(weight(stable = true))
        runCurrent()
        session.pause()
        scanner.events.emit(weight(stable = true))
        runCurrent()
        advanceTimeBy(5_000)
        runCurrent()
        assertTrue(readings.isEmpty())
        assertFalse(session.state.value.waitingForImpedance)
    }

    @Test
    fun ignoresQueuedAdvertisementsAfterScanningStops() = runTest {
        val scanner = FakeScanner()
        val readings = mutableListOf<ScaleReading>()
        val session = ScaleSession(
            scanner,
            { Profile(170, 1990, null, BodyCompositionSex.MALE, 0) },
            { reading, _ -> readings += reading },
            { testScheduler.currentTime },
        )
        backgroundScope.launch { session.run() }
        runCurrent()
        scanner.state.value = ScanState.Idle
        scanner.events.emit(weight(stable = true))
        advanceTimeBy(5_000)
        runCurrent()
        assertTrue(readings.isEmpty())
        assertFalse(session.state.value.waitingForImpedance)
    }
}

private class FakeScanner : ScaleScanner {
    override val state = MutableStateFlow<ScanState>(ScanState.Scanning)
    val events = MutableSharedFlow<Advertisement>()
    override val advertisements = events
    override fun start() = Unit
    override fun stop() = Unit
}

internal fun weight(stable: Boolean): Advertisement {
    val value = (if (stable) Int.MIN_VALUE else 0) or (3 shl 18) or 70_000
    val payload = byteArrayOf(
        (value ushr 24).toByte(), (value ushr 16).toByte(),
        (value ushr 8).toByte(), value.toByte(), 0xAD.toByte(), 0,
    )
    payload[5] = (payload.take(5).sumOf { it.toInt() and 0xff } and 0x1f).toByte()
    return Advertisement(
        0xA0AC, ByteArray(6) + ByteArray(6) { (payload[it].toInt() xor 0xA0).toByte() },
        1_700_000_000_000,
    )
}
