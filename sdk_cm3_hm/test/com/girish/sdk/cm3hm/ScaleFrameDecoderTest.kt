package com.girish.sdk.cm3hm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val COMPANY_ID = 0xA0AC
private const val XOR_KEY = 0xA0

class ScaleFrameDecoderTest {
    @Test
    fun decodesWeightFlagsAndRounding() {
        val result = ScaleFrameDecoder.decode(
            COMPANY_ID,
            encodeFrame(weightValue(74_800, stable = true, division = 3), 0xAD),
        )
        val weight = assertIs<DecodedFrame.Weight>(
            assertIs<FrameDecodeResult.Valid>(result).frame,
        )
        assertEquals(COMPANY_ID, weight.companyId)
        assertEquals(0, weight.unitCode)
        assertEquals(74_800, weight.grams)
        assertEquals(74.8, weight.weightKg, 0.001)
        assertEquals(true, weight.stable)
        assertEquals(3, weight.kgDivision)
        assertEquals(0, weight.lbDivision)
        assertEquals(4, weight.electrodeCount)
        assertEquals(false, weight.supportsHeartRate)
        assertEquals(74.8, ScaleFrameDecoder.roundWeight(74_800, 0), 0.001)
        assertEquals(74.8, ScaleFrameDecoder.roundWeight(74_800, 1), 0.001)
        assertEquals(74.8, ScaleFrameDecoder.roundWeight(74_800, 2), 0.001)
        assertEquals(74.8, ScaleFrameDecoder.roundWeight(74_800, 3), 0.001)
        assertEquals(74.8, ScaleFrameDecoder.roundWeight(74_800, 4), 0.001)
    }

    @Test
    fun decodesImpedanceFrameVariants() {
        val standard = assertIs<FrameDecodeResult.Valid>(
            ScaleFrameDecoder.decode(COMPANY_ID, encodeImpedance(550, heartRate = 72)),
        ).frame
        assertEquals(550.0, assertIs<DecodedFrame.Impedance>(standard).impedanceOhms)
        assertEquals(72, assertIs<DecodedFrame.Impedance>(standard).heartRateBpm)

        val withHeartRate = assertIs<FrameDecodeResult.Valid>(
            ScaleFrameDecoder.decode(COMPANY_ID, encodeImpedanceWithHeartRate(5_500, heartRate = 68)),
        ).frame
        assertEquals(550.0, assertIs<DecodedFrame.Impedance>(withHeartRate).impedanceOhms)
        assertEquals(68, assertIs<DecodedFrame.Impedance>(withHeartRate).heartRateBpm)
    }

    @Test
    fun rejectsIncorrectCompanyShortDataAndChecksum() {
        assertEquals(
            InvalidFrameReason.WRONG_COMPANY_ID,
            assertIs<FrameDecodeResult.Invalid>(
                ScaleFrameDecoder.decode(0x1234, ByteArray(12)),
            ).reason,
        )
        assertEquals(
            InvalidFrameReason.TOO_SHORT,
            assertIs<FrameDecodeResult.Invalid>(
                ScaleFrameDecoder.decode(COMPANY_ID, ByteArray(11)),
            ).reason,
        )
        val corrupted = encodeFrame(weightValue(10_000, stable = false), 0xAD)
        corrupted[11] = (corrupted[11].toInt() xor 1).toByte()
        assertEquals(
            InvalidFrameReason.CHECKSUM_MISMATCH,
            assertIs<FrameDecodeResult.Invalid>(
                ScaleFrameDecoder.decode(COMPANY_ID, corrupted),
            ).reason,
        )
    }
}

private fun weightValue(grams: Int, stable: Boolean, division: Int = 3): Int =
    (if (stable) Int.MIN_VALUE else 0) or (division shl 18) or grams

private fun encodeImpedance(ohms: Int, heartRate: Int): ByteArray =
    encodePayload(
        byteArrayOf(
            (ohms ushr 8).toByte(),
            ohms.toByte(),
            heartRate.toByte(),
            0,
            0xA6.toByte(),
            0,
        ),
    )

private fun encodeImpedanceWithHeartRate(ohmsTimesTen: Int, heartRate: Int): ByteArray =
    encodePayload(
        byteArrayOf(
            0,
            heartRate.toByte(),
            (ohmsTimesTen ushr 8).toByte(),
            ohmsTimesTen.toByte(),
            0xAF.toByte(),
            0,
        ),
    )

private fun encodeFrame(value: Int, type: Int): ByteArray =
    encodePayload(
        byteArrayOf(
            (value ushr 24).toByte(),
            (value ushr 16).toByte(),
            (value ushr 8).toByte(),
            value.toByte(),
            type.toByte(),
            0,
        ),
    )

private fun encodePayload(payload: ByteArray): ByteArray {
    val checksum = payload.take(5).sumOf { it.toInt() and 0xFF } and 0x1F
    payload[5] = checksum.toByte()
    return byteArrayOf(0xFF.toByte(), 0xEE.toByte(), 0xDD.toByte(), 0xCC.toByte(), 0xBB.toByte(), 0xAA.toByte()) +
        ByteArray(6) { index -> (payload[index].toInt() xor XOR_KEY).toByte() }
}
