package com.girish.sdk.cm3hm

private const val ICOMON_COMPANY_ID_LOW_BYTE = 0xAC
private const val WEIGHT_FRAME_TYPE = 0xAD
private const val IMPEDANCE_FRAME_TYPE = 0xA6
private const val IMPEDANCE_WITH_HEART_RATE_FRAME_TYPE = 0xAF

sealed interface DecodedFrame {
    val companyId: Int
    val unitCode: Int

    data class Weight(
        override val companyId: Int,
        override val unitCode: Int,
        val grams: Int,
        val weightKg: Double,
        val stable: Boolean,
        val kgDivision: Int,
        val lbDivision: Int,
        val electrodeCount: Int,
        val supportsHeartRate: Boolean,
    ) : DecodedFrame

    data class Impedance(
        override val companyId: Int,
        override val unitCode: Int,
        val impedanceOhms: Double,
        val heartRateBpm: Int?,
        val frameType: Int,
    ) : DecodedFrame

    data class Unknown(
        override val companyId: Int,
        override val unitCode: Int,
        val frameType: Int,
    ) : DecodedFrame
}

sealed interface FrameDecodeResult {
    data class Valid(val frame: DecodedFrame) : FrameDecodeResult

    data class Invalid(val reason: InvalidFrameReason) : FrameDecodeResult
}

enum class InvalidFrameReason {
    WRONG_COMPANY_ID,
    TOO_SHORT,
    CHECKSUM_MISMATCH,
}

/**
 * Decodes the manufacturer-data value supplied by BLE APIs (the two company-ID
 * bytes have already been removed).
 */
object ScaleFrameDecoder {
    fun decode(companyId: Int, data: ByteArray): FrameDecodeResult {
        if ((companyId and 0xFF) != ICOMON_COMPANY_ID_LOW_BYTE) {
            return FrameDecodeResult.Invalid(InvalidFrameReason.WRONG_COMPANY_ID)
        }
        if (data.size < 12) {
            return FrameDecodeResult.Invalid(InvalidFrameReason.TOO_SHORT)
        }

        val key = (companyId ushr 8) and 0xFF
        val payload = IntArray(6) { index -> (data[index + 6].toInt() and 0xFF) xor key }
        val checksum = payload.take(5).sum() and 0x1F
        if (checksum != (payload[5] and 0x1F)) {
            return FrameDecodeResult.Invalid(InvalidFrameReason.CHECKSUM_MISMATCH)
        }

        val value = (payload[0] shl 24) or
            (payload[1] shl 16) or
            (payload[2] shl 8) or
            payload[3]
        val type = payload[4]
        val unit = (payload[5] ushr 5) and 0x07

        val frame = when (type) {
            WEIGHT_FRAME_TYPE -> {
                val grams = value and 0x3FFFF
                val division = (value ushr 18) and 0x07
                DecodedFrame.Weight(
                    companyId = companyId,
                    unitCode = unit,
                    grams = grams,
                    weightKg = roundWeight(grams, division),
                    stable = (value ushr 31) != 0,
                    kgDivision = division,
                    lbDivision = (value ushr 21) and 0x07,
                    electrodeCount = if (((value ushr 24) and 1) != 0) 8 else 4,
                    supportsHeartRate = ((value ushr 25) and 1) != 0,
                )
            }

            IMPEDANCE_FRAME_TYPE -> DecodedFrame.Impedance(
                companyId = companyId,
                unitCode = unit,
                impedanceOhms = ((payload[0] shl 8) or payload[1]).toDouble(),
                heartRateBpm = payload[2].takeIf { it > 0 },
                frameType = type,
            )

            IMPEDANCE_WITH_HEART_RATE_FRAME_TYPE -> DecodedFrame.Impedance(
                companyId = companyId,
                unitCode = unit,
                impedanceOhms = (((payload[2] shl 8) or payload[3]) / 10.0),
                heartRateBpm = payload[1].takeIf { it > 0 },
                frameType = type,
            )

            else -> DecodedFrame.Unknown(companyId, unit, type)
        }
        return FrameDecodeResult.Valid(frame)
    }

    /**
     * The scale's kg display rounding, including its division modes.
     *
     * Divisions 0–4 represent 0.01, 0.02, 0.05, 0.1, and 0.2 kg respectively.
     */
    fun roundWeight(grams: Int, division: Int): Double {
        require(grams >= 0)
        val kg = grams.toFloat() / 1000f
        val x = when (division) {
            0, 1, 2 -> (kg * 1000f).toInt()
            3, 4 -> (kg * 100f).toInt()
            else -> return kg.toDouble()
        }
        val adjusted = if (((x * 10).toFloat()).toInt() % 10 >= 9) x + 1 else x
        val roundedUnits = when (division) {
            0, 3 -> (adjusted + 5) / 10
            1, 4 -> {
                val evenInput = if (adjusted % 10 == 9) adjusted + 10 else adjusted
                val quotient = evenInput / 10
                quotient + (quotient and 1)
            }

            else -> {
                val quotient = (adjusted + 20) / 10
                val rounded = if (quotient % 10 >= 5) quotient + 5 else quotient
                rounded - quotient % 10
            }
        }
        val divisor = if (division == 3 || division == 4) 10f else 100f
        return (roundedUnits.toFloat() / divisor).toDouble()
    }
}
