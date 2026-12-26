package com.girish.sdk.cm3hm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompositionCalculatorTest {
    @Test
    fun matchesReferenceCompositionValues() {
        val child = CompositionCalculator.calculate(
            weightKg = 35.0,
            impedanceOhms = 650.0,
            profile = CompositionProfile(140, 10, CompositionSex.FEMALE),
        )
        assertEquals(17.9, child.bmi, 0.001)
        assertEquals(35.7, child.targetWeightKg, 0.001)
        assertEquals(98.0, child.obesityDegreePct)
        assertEquals(20.7, child.bodyFatPct!!, 0.001)
        assertEquals(74.7, child.musclePct!!, 0.001)
        assertEquals(55.5, child.waterPct!!, 0.001)
        assertEquals(880, child.bmrKcal)
        assertEquals(10, child.bodyAge)

        val adolescent = CompositionCalculator.calculate(
            weightKg = 52.4,
            impedanceOhms = 520.0,
            profile = CompositionProfile(165, 15, CompositionSex.MALE),
        )
        assertEquals(19.2, adolescent.bmi, 0.001)
        assertEquals(58.3, adolescent.targetWeightKg, 0.001)
        assertEquals(89.0, adolescent.obesityDegreePct)
        assertEquals(9.8, adolescent.bodyFatPct!!, 0.001)
        assertEquals(85.7, adolescent.musclePct!!, 0.001)
        assertEquals(60.4, adolescent.waterPct!!, 0.001)
        assertEquals(1_369, adolescent.bmrKcal)
        assertEquals(15, adolescent.bodyAge)

        val adult = CompositionCalculator.calculate(
            weightKg = 60.0,
            impedanceOhms = 600.0,
            profile = CompositionProfile(160, 25, CompositionSex.FEMALE),
        )
        assertEquals(23.4, adult.bmi, 0.001)
        assertEquals(53.8, adult.targetWeightKg, 0.001)
        assertEquals(111.0, adult.obesityDegreePct)
        assertEquals(32.1, adult.bodyFatPct!!, 0.001)

        val ageThirty = CompositionCalculator.calculate(
            weightKg = 74.8,
            impedanceOhms = 550.0,
            profile = CompositionProfile(170, 30, CompositionSex.MALE),
        )
        assertEquals(25.9, ageThirty.bmi, 0.001)
        assertEquals(63.6, ageThirty.targetWeightKg, 0.001)
        assertEquals(24.0, ageThirty.bodyFatPct!!, 0.001)
        assertEquals(72.3, ageThirty.musclePct!!, 0.001)
        assertEquals(17.1, ageThirty.subcutaneousFatPct!!, 0.001)
        assertEquals(11.0, ageThirty.visceralFat!!, 0.001)
        assertEquals(2.8, ageThirty.boneMassKg!!, 0.001)
        assertEquals(53.8, ageThirty.waterPct!!, 0.001)
        assertEquals(18.5, ageThirty.proteinPct!!, 0.001)
        assertEquals(39.0, ageThirty.skeletalMusclePct!!, 0.001)
        assertEquals(1_625, ageThirty.bmrKcal)
        assertEquals(36, ageThirty.bodyAge)
        assertEquals(117.0, ageThirty.obesityDegreePct)
        assertEquals(56.85, ageThirty.leanMassKg!!, 0.001)
    }

    @Test
    fun calculatesWeightOnlyValuesWithoutImpedance() {
        val result = CompositionCalculator.calculate(
            weightKg = 35.0,
            impedanceOhms = null,
            profile = CompositionProfile(140, 10, CompositionSex.FEMALE),
        )
        assertEquals(35.7, result.targetWeightKg, 0.001)
        assertEquals(98.0, result.obesityDegreePct)
        assertNull(result.bodyFatPct)
        assertNull(result.musclePct)
        assertNull(result.waterPct)
        assertNull(result.bmrKcal)
    }

    @Test
    fun standardWeightUsesAgeAndSexRules() {
        val adultMale = CompositionCalculator.calculate(
            weightKg = 60.0,
            impedanceOhms = null,
            profile = CompositionProfile(170, 18, CompositionSex.MALE),
        )
        val adultFemale = CompositionCalculator.calculate(
            weightKg = 60.0,
            impedanceOhms = null,
            profile = CompositionProfile(170, 65, CompositionSex.FEMALE),
        )
        assertEquals(63.6, adultMale.targetWeightKg, 0.001)
        assertEquals(60.7, adultFemale.targetWeightKg, 0.001)

        val child = CompositionCalculator.calculate(
            weightKg = 35.0,
            impedanceOhms = null,
            profile = CompositionProfile(94, 17, CompositionSex.MALE),
        )
        assertEquals(16.2, child.targetWeightKg, 0.001)
    }
}
