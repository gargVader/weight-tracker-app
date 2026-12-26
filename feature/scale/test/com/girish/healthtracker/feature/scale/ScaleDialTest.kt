package com.girish.healthtracker.feature.scale

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScaleDialTest {
    @Test
    fun dialAlignsWholeKilogramLabelsAroundDisplayedWeight() {
        val ticks = dialTicks(72.4)
        val labels = ticks.filter { it.isMajor }

        assertEquals((68..76).toList(), labels.map { it.kilograms })
        assertEquals(-0.4, labels.single { it.kilograms == 72 }.offsetKg, 0.0001)
        assertEquals(0.6, labels.single { it.kilograms == 73 }.offsetKg, 0.0001)
        assertEquals(0.0, ticks.minOf { kotlin.math.abs(it.offsetKg) }, 0.0001)
    }

    @Test
    fun fractionalReadingsMoveTheTicksRatherThanTheMarker() {
        val before = dialTicks(72.39)
        val after = dialTicks(72.51)
        val before72 = before.single { it.isMajor && it.kilograms == 72 }
        val after72 = after.single { it.isMajor && it.kilograms == 72 }

        assertEquals(-0.4, before72.offsetKg, 0.0001)
        assertEquals(-0.5, after72.offsetKg, 0.0001)
        assertTrue(after72.offsetKg < before72.offsetKg)
    }
}
