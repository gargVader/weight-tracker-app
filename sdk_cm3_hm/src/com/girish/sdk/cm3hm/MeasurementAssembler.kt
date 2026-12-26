package com.girish.sdk.cm3hm

import kotlin.math.round

private const val IMPEDANCE_WAIT_MS = 5_000L
private const val REPEAT_SUPPRESSION_MS = 30_000L

sealed interface ScaleEvent {
    data class LiveWeight(val weightKg: Double) : ScaleEvent

    data class AwaitingImpedance(val weightKg: Double) : ScaleEvent

    data class Completed(val reading: ScaleReading) : ScaleEvent
}

data class ScaleReading(
    val weightKg: Double,
    val impedanceOhms: Double?,
    val heartRateBpm: Int?,
    val measuredAtEpochMs: Long,
)

/** Combines scale advertisements into live-weight and finalized reading events. */
class MeasurementAssembler {
    private data class PendingReading(
        val weightKg: Double,
        val acceptedAtMs: Long,
        val measuredAtEpochMs: Long,
    )

    private var pending: PendingReading? = null
    private var lastStableWeightKg: Double? = null
    private var lastStableAtMs: Long = Long.MIN_VALUE
    private var liveWeightKg: Double? = null

    fun accept(companyId: Int, data: ByteArray, nowMs: Long): List<ScaleEvent> {
        return accept(companyId, data, nowMs, nowMs)
    }

    /**
     * Accepts one manufacturer-data frame, using [nowMs] for elapsed-time logic and
     * [measuredAtEpochMs] for the stable reading's wall-clock timestamp.
     */
    fun accept(
        companyId: Int,
        data: ByteArray,
        nowMs: Long,
        measuredAtEpochMs: Long,
    ): List<ScaleEvent> {
        val events = tick(nowMs).toMutableList()
        val decoded = ScaleFrameDecoder.decode(companyId, data)
        if (decoded !is FrameDecodeResult.Valid) return events

        when (val frame = decoded.frame) {
            is DecodedFrame.Weight -> {
                if (!frame.stable) {
                    if (frame.weightKg > 0.0 && frame.weightKg != liveWeightKg) {
                        liveWeightKg = frame.weightKg
                        events += ScaleEvent.LiveWeight(frame.weightKg)
                    }
                    return events
                }

                if (frame.weightKg <= 0.0 ||
                    (frame.weightKg == lastStableWeightKg &&
                        nowMs - lastStableAtMs < REPEAT_SUPPRESSION_MS)
                ) {
                    return events
                }

                pending?.let { previous ->
                    events += ScaleEvent.Completed(
                        ScaleReading(
                            weightKg = previous.weightKg,
                            impedanceOhms = null,
                            heartRateBpm = null,
                            measuredAtEpochMs = previous.measuredAtEpochMs,
                        ),
                    )
                }
                pending = PendingReading(frame.weightKg, nowMs, measuredAtEpochMs)
                lastStableWeightKg = frame.weightKg
                lastStableAtMs = nowMs
                liveWeightKg = null
                events += ScaleEvent.AwaitingImpedance(frame.weightKg)
            }

            is DecodedFrame.Impedance -> {
                val current = pending ?: return events
                pending = null
                events += ScaleEvent.Completed(
                    ScaleReading(
                        weightKg = current.weightKg,
                        impedanceOhms = correctAndRoundImpedance(
                            frame.impedanceOhms,
                            current.weightKg,
                        ),
                        heartRateBpm = frame.heartRateBpm,
                        measuredAtEpochMs = current.measuredAtEpochMs,
                    ),
                )
            }

            is DecodedFrame.Unknown -> Unit
        }
        return events
    }

    /** Finalizes a stable reading without impedance after its five-second wait. */
    fun tick(nowMs: Long): List<ScaleEvent> {
        val current = pending ?: return emptyList()
        if (nowMs - current.acceptedAtMs < IMPEDANCE_WAIT_MS) return emptyList()
        pending = null
        return listOf(
            ScaleEvent.Completed(
                ScaleReading(
                    weightKg = current.weightKg,
                    impedanceOhms = null,
                    heartRateBpm = null,
                    measuredAtEpochMs = current.measuredAtEpochMs,
                ),
            ),
        )
    }

    fun reset() {
        cancelPending()
        lastStableWeightKg = null
        lastStableAtMs = Long.MIN_VALUE
        liveWeightKg = null
    }

    /** Cancels an in-progress stable reading without resetting repeat suppression. */
    fun cancelPending() {
        pending = null
    }

    private fun correctAndRoundImpedance(impedanceOhms: Double, weightKg: Double): Double {
        var corrected = impedanceOhms
        if (corrected >= 1_500.0) {
            corrected = ((weightKg * 10.0 * -0.4) + (corrected - 1_000.0)) / 0.6 / 10.0
        }
        if (corrected > 1_500.0) corrected /= 10.0
        return round(corrected * 10.0) / 10.0
    }
}
