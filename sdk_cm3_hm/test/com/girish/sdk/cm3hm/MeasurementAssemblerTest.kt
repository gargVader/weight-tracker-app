package com.girish.sdk.cm3hm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MeasurementAssemblerTest {
    @Test
    fun emitsLiveWeightThenCompletesStableReadingWithImpedance() {
        val assembler = MeasurementAssembler()
        val live = assertIs<ScaleEvent.LiveWeight>(
            assembler.accept(COMPANY_ID, scaleWeight(74_800, stable = false), 1_000).single(),
        )
        assertEquals(74.8, live.weightKg, 0.001)
        val waiting = assertIs<ScaleEvent.AwaitingImpedance>(
            assembler.accept(COMPANY_ID, scaleWeight(74_800, stable = true), 2_000).single(),
        )
        assertEquals(74.8, waiting.weightKg, 0.001)
        val completed = assembler.accept(COMPANY_ID, scaleImpedance(550, heartRate = 72), 2_500)
        val reading = assertIs<ScaleEvent.Completed>(completed.single()).reading
        assertEquals(74.8, reading.weightKg, 0.001)
        assertEquals(550.0, reading.impedanceOhms)
        assertEquals(72, reading.heartRateBpm)
        assertEquals(2_000, reading.measuredAtEpochMs)
    }

    @Test
    fun waitsFiveSecondsAndEmitsWeightOnlyReading() {
        val assembler = MeasurementAssembler()
        assertIs<ScaleEvent.AwaitingImpedance>(
            assembler.accept(COMPANY_ID, scaleWeight(80_100, stable = true), 10_000).single(),
        )
        assertTrue(assembler.tick(14_999).isEmpty())
        val reading = assertIs<ScaleEvent.Completed>(assembler.tick(15_000).single()).reading
        assertEquals(80.1, reading.weightKg, 0.001)
        assertEquals(null, reading.impedanceOhms)
        assertEquals(null, reading.heartRateBpm)
        assertEquals(10_000, reading.measuredAtEpochMs)
        assertTrue(assembler.tick(20_000).isEmpty())
    }

    @Test
    fun suppressesStableRepeatsForThirtySecondsAndAllowsLaterReading() {
        val assembler = MeasurementAssembler()
        assembler.accept(COMPANY_ID, scaleWeight(80_100, stable = true), 1_000)
        assembler.tick(6_000)
        assertTrue(assembler.accept(COMPANY_ID, scaleWeight(80_100, stable = true), 30_999).isEmpty())
        assertIs<ScaleEvent.AwaitingImpedance>(
            assembler.accept(COMPANY_ID, scaleWeight(80_100, stable = true), 31_000).single(),
        )
        val completed = assertIs<ScaleEvent.Completed>(assembler.tick(36_000).single()).reading
        assertEquals(80.1, completed.weightKg, 0.001)
        assertEquals(31_000, completed.measuredAtEpochMs)
    }

    @Test
    fun correctsLargeImpedanceAndResetClearsRepeatState() {
        val assembler = MeasurementAssembler()
        assembler.accept(COMPANY_ID, scaleWeight(75_000, stable = true), 0)
        val event = assembler.accept(COMPANY_ID, scaleImpedance(2_000, heartRate = 0), 1).single()
        val reading = assertIs<ScaleEvent.Completed>(event).reading
        assertEquals(116.7, reading.impedanceOhms!!, 0.001)
        assertEquals(null, reading.heartRateBpm)

        assembler.reset()
        assertIs<ScaleEvent.AwaitingImpedance>(
            assembler.accept(COMPANY_ID, scaleWeight(75_000, stable = true), 2).single(),
        )
        assertEquals(1, assembler.tick(5_002).size)
    }

    @Test
    fun invalidFramesAreIgnoredWithoutLosingAnExpiredReading() {
        val assembler = MeasurementAssembler()
        assembler.accept(COMPANY_ID, scaleWeight(70_000, stable = true), 10)
        val result = assembler.accept(0x1234, ByteArray(12), 5_010)
        assertEquals(1, result.size)
        assertEquals(70.0, assertIs<ScaleEvent.Completed>(result.single()).reading.weightKg)
    }

    @Test
    fun separatesMonotonicTimeoutClockFromEpochTimestampAndCanCancelPending() {
        val assembler = MeasurementAssembler()
        val waiting = assembler.accept(
            COMPANY_ID,
            scaleWeight(70_000, stable = true),
            nowMs = 50,
            measuredAtEpochMs = 1_767_000_000_000,
        )
        assertIs<ScaleEvent.AwaitingImpedance>(waiting.single())

        assembler.cancelPending()
        assertTrue(assembler.accept(COMPANY_ID, scaleWeight(70_000, stable = true), 100).isEmpty())
        assertTrue(assembler.tick(10_000).isEmpty())

        val next = assembler.accept(
            COMPANY_ID,
            scaleWeight(70_000, stable = true),
            nowMs = 30_050,
            measuredAtEpochMs = 1_767_000_030_000,
        )
        assertIs<ScaleEvent.AwaitingImpedance>(next.single())
        val reading = assertIs<ScaleEvent.Completed>(assembler.tick(35_050).single()).reading
        assertEquals(1_767_000_030_000, reading.measuredAtEpochMs)
    }
}

private const val COMPANY_ID = 0xA0AC
private const val XOR_KEY = 0xA0

private fun scaleWeight(grams: Int, stable: Boolean): ByteArray {
    val value = (if (stable) Int.MIN_VALUE else 0) or (3 shl 18) or grams
    return makeFrame(value, 0xAD)
}

private fun scaleImpedance(ohms: Int, heartRate: Int): ByteArray = makePayload(
    byteArrayOf(
        (ohms ushr 8).toByte(),
        ohms.toByte(),
        heartRate.toByte(),
        0,
        0xA6.toByte(),
        0,
    ),
)

private fun makeFrame(value: Int, type: Int): ByteArray = makePayload(
    byteArrayOf(
        (value ushr 24).toByte(),
        (value ushr 16).toByte(),
        (value ushr 8).toByte(),
        value.toByte(),
        type.toByte(),
        0,
    ),
)

private fun makePayload(payload: ByteArray): ByteArray {
    payload[5] = (payload.take(5).sumOf { it.toInt() and 0xFF } and 0x1F).toByte()
    return byteArrayOf(0xFF.toByte(), 0xEE.toByte(), 0xDD.toByte(), 0xCC.toByte(), 0xBB.toByte(), 0xAA.toByte()) +
        ByteArray(6) { index -> (payload[index].toInt() xor XOR_KEY).toByte() }
}
