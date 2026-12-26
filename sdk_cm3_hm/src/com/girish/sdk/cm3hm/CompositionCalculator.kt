package com.girish.sdk.cm3hm

import kotlin.math.round

/**
 * Calculates BMI and WLA07 body-composition estimates for one reading.
 *
 * With absent or sub-10-ohm impedance, only BMI, target weight, and obesity
 * degree are available; the impedance-dependent properties are returned null.
 */
object CompositionCalculator {
    private val coefficients = arrayOf(
        intArrayOf(-3332, 7509, 196, 72, 227193),
        intArrayOf(-3315, 6216, 183, 85, 225540),
        intArrayOf(31860, 19340, -2060, -1320, -1645560),
        intArrayOf(28670, 38940, -4080, -1235, -1576650),
        intArrayOf(87700, 297300, 12800, -6030, 517500),
        intArrayOf(93900, 375800, -3200, -6925, 97000),
        intArrayOf(75432, 99474, -34382, -3090, -2882821),
        intArrayOf(75037, 131523, -43376, -3486, -3117751),
        intArrayOf(-1651, 2628, 649, 24, 123445),
        intArrayOf(-2675, 4200, 1462, 123, 139871),
        intArrayOf(-11165, 15784, 4615, 415, 832548),
        intArrayOf(-7471, 9161, 4184, 517, 542267),
    )

    private val childStandardBmi = arrayOf(
        intArrayOf(85, 234),
        intArrayOf(86, 227),
        intArrayOf(87, 220),
        intArrayOf(88, 213),
        intArrayOf(89, 207),
        intArrayOf(90, 202),
        intArrayOf(91, 196),
        intArrayOf(92, 192),
        intArrayOf(93, 187),
        intArrayOf(95, 183),
        intArrayOf(96, 177),
        intArrayOf(97, 173),
        intArrayOf(98, 170),
        intArrayOf(99, 168),
        intArrayOf(100, 165),
        intArrayOf(101, 163),
        intArrayOf(102, 162),
        intArrayOf(103, 161),
        intArrayOf(104, 159),
        intArrayOf(105, 157),
        intArrayOf(106, 156),
        intArrayOf(108, 155),
        intArrayOf(110, 154),
        intArrayOf(116, 155),
        intArrayOf(118, 156),
        intArrayOf(120, 157),
        intArrayOf(121, 158),
        intArrayOf(123, 159),
        intArrayOf(124, 161),
        intArrayOf(125, 162),
        intArrayOf(126, 163),
        intArrayOf(127, 164),
        intArrayOf(128, 165),
        intArrayOf(129, 166),
        intArrayOf(130, 168),
        intArrayOf(131, 169),
        intArrayOf(132, 170),
        intArrayOf(133, 171),
        intArrayOf(134, 173),
        intArrayOf(135, 175),
        intArrayOf(136, 176),
        intArrayOf(137, 177),
        intArrayOf(138, 179),
        intArrayOf(139, 180),
        intArrayOf(140, 182),
        intArrayOf(141, 183),
        intArrayOf(142, 185),
        intArrayOf(143, 186),
        intArrayOf(144, 187),
        intArrayOf(145, 189),
        intArrayOf(146, 191),
        intArrayOf(147, 192),
        intArrayOf(148, 194),
        intArrayOf(149, 195),
        intArrayOf(150, 196),
        intArrayOf(151, 198),
        intArrayOf(152, 199),
        intArrayOf(153, 201),
        intArrayOf(154, 202),
        intArrayOf(155, 203),
        intArrayOf(156, 204),
        intArrayOf(157, 206),
        intArrayOf(158, 207),
        intArrayOf(159, 208),
        intArrayOf(160, 209),
        intArrayOf(161, 210),
        intArrayOf(162, 211),
        intArrayOf(163, 212),
        intArrayOf(164, 213),
        intArrayOf(165, 214),
        intArrayOf(166, 215),
        intArrayOf(167, 216),
        intArrayOf(168, 217),
        intArrayOf(169, 218),
        intArrayOf(171, 219),
    )

    fun calculate(
        weightKg: Double,
        impedanceOhms: Double?,
        profile: CompositionProfile,
    ): BodyComposition {
        require(weightKg.isFinite() && weightKg > 0.0) { "weightKg must be finite and positive" }
        require(profile.heightCm in 1..300) { "heightCm must be between 1 and 300" }
        require(profile.age >= 0) { "age must not be negative" }
        require(
            impedanceOhms == null ||
                (impedanceOhms.isFinite() && impedanceOhms.toFloat().isFinite()),
        ) {
            "impedanceOhms must be finite when supplied"
        }

        val height = profile.heightCm
        val weight10 = weightKg.toFloat() * 10f
        require(weight10.isFinite()) { "weightKg is outside the supported numeric range" }
        val bmiUnbounded = (
            weight10.toDouble() * 1_000.0 / (height * height).toDouble()
            ).toFloat()
        val bmi = minOf(maxOf(bmiUnbounded, 4f), 185.5f)
        val roundedBmi = roundOneDecimal(bmi.toDouble() * 100.0).toDouble()

        val heightMetres = height.toFloat() / 100f
        val targetWeight = roundFractionOneDecimal(
            ((heightMetres * heightMetres) * standardBmi(height, profile.age, profile.sex))
                .toDouble(),
        )
        val obesityDegree = roundFractionOneDecimal(weightKg / targetWeight * 100.0)
            .toInt()

        if (impedanceOhms == null || impedanceOhms < 10.0) {
            return BodyComposition(
                bmi = roundedBmi,
                targetWeightKg = targetWeight,
                obesityDegreePct = obesityDegree.toDouble(),
                bodyFatPct = null,
                musclePct = null,
                skeletalMusclePct = null,
                subcutaneousFatPct = null,
                visceralFat = null,
                boneMassKg = null,
                waterPct = null,
                proteinPct = null,
                bmrKcal = null,
                bodyAge = null,
                leanMassKg = null,
            )
        }

        val algorithm = Wla07(
            weight10 = weight10,
            heightCm = height,
            age = profile.age,
            impedance10 = impedanceOhms.toFloat() * 10f,
            male = profile.sex == CompositionSex.MALE,
        )
        val bodyFat = algorithm.bodyFatRatio()
        val muscleMass = algorithm.muscleMass(bodyFat)

        var visceral = (algorithm.evaluate(8).toDouble() * 10.0).toInt()
        if (visceral > 9) {
            visceral = if (visceral >= 590) 590 else {
                visceral - visceral % 10 + if (visceral % 10 >= 6) 5 else 0
            }
        }
        val visceralLevel = minOf(maxOf(visceral / 10f, 1f), 59f)

        val bmr = algorithm.evaluate(6).coerceIn(400f, 3_500f).toInt()
        val bone = (
            weight10.toDouble() / 10.0 +
                (weight10.toDouble() * bodyFat.toDouble()) / -1_000.0 -
                muscleMass.toDouble()
            ).toFloat().coerceIn(1f, 4f)

        val bodyAge = if (profile.age <= 14) {
            profile.age
        } else {
            algorithm.evaluate(10).toInt().coerceIn(15, 80)
        }

        var skeletalMuscle = (
            weight10.toDouble() * 0.1745 / 10.0 +
                height * 0.2573 +
                2.4269 * (if (profile.sex == CompositionSex.MALE) 1 else 0) -
                0.0161 * profile.age +
                (algorithm.impedance10.toDouble() * -0.017) / 10.0 -
                20.2165
            ).toFloat()
        val skeletalRatio = skeletalMuscle / muscleMass
        if (skeletalRatio >= 0.7f) {
            skeletalMuscle = muscleMass * 0.7f
        } else if (skeletalRatio <= 0.45f) {
            skeletalMuscle = muscleMass * 0.45f
        }

        val roundedBodyFat = roundOneDecimal(bodyFat.toDouble() * 100.0).toDouble()
        val roundedMuscle = roundOneDecimal(
            (
                (
                    muscleMass.toDouble() * 10.0 / weight10.toDouble() * 100.0
                    ).toFloat().toDouble() * 100.0
                ),
        ).toDouble()
        val roundedSkeletalMuscle = roundOneDecimal(
            (
                (
                    (
                        skeletalMuscle.toDouble() * 10.0
                        ).toFloat().toDouble() / weight10.toDouble()
                    ).toFloat().toDouble() * 100.0
                ).toFloat().toDouble() * 100.0,
        ).toDouble()
        val roundedSubcutaneous = roundOneDecimal(
            ((0.72 - 0.0002 * bodyFat) * bodyFat).toFloat().toDouble() * 100.0,
        ).toDouble()
        val water = algorithm.waterPercent(muscleMass).toDouble()
        val protein = algorithm.proteinPercent(muscleMass).toDouble()
        val leanMass = (100.0 - roundedBodyFat) * weightKg / 100.0

        return BodyComposition(
            bmi = roundedBmi,
            targetWeightKg = targetWeight,
            obesityDegreePct = obesityDegree.toDouble(),
            bodyFatPct = roundedBodyFat,
            musclePct = roundedMuscle,
            skeletalMusclePct = roundedSkeletalMuscle,
            subcutaneousFatPct = roundedSubcutaneous,
            visceralFat = roundOneDecimal(visceralLevel.toDouble() * 100.0).toDouble(),
            boneMassKg = roundOneDecimal(bone.toDouble() * 100.0).toDouble(),
            waterPct = roundOneDecimal(water * 100.0).toDouble(),
            proteinPct = roundOneDecimal(protein * 100.0).toDouble(),
            bmrKcal = bmr,
            bodyAge = bodyAge,
            leanMassKg = (round(leanMass * 100.0) / 100.0),
        )
    }

    private fun standardBmi(heightCm: Int, age: Int, sex: CompositionSex): Float {
        if (age >= 18) return if (sex == CompositionSex.MALE) 22f else 21f
        val row = childStandardBmi.firstOrNull { heightCm <= it[0] } ?: return 22f
        return row[1] / 10f
    }

    private fun roundOneDecimal(value100: Double): Float {
        val integer = value100.toInt()
        val quotient = integer / 10
        val remainder = integer - quotient * 10
        val roundedBase = quotient * 10 + when {
            remainder > 4 -> 10
            remainder < -4 -> -10
            else -> 0
        }
        return roundedBase.toFloat() / 100f
    }

    private fun roundFractionOneDecimal(value: Double): Double {
        val integer = value.toInt()
        val fraction = (value - integer.toDouble()).toFloat()
        val tenths = fraction * 10f
        var roundedTenths = if ((tenths - tenths.toInt()).toFloat() > 0.5f) {
            tenths + 1f
        } else {
            tenths
        }
        roundedTenths = roundedTenths.toInt().toFloat() / 10f
        if (roundedTenths == 0f && fraction > 0.99f) roundedTenths = 1f
        return (roundedTenths + integer.toFloat()).toDouble()
    }

    private class Wla07(
        private val weight10: Float,
        private val heightCm: Int,
        private val age: Int,
        val impedance10: Float,
        private val male: Boolean,
    ) {
        private val sexIndex = if (male) 1 else 0

        fun evaluate(row: Int): Float {
            val c = coefficients[row + sexIndex]
            var result = heightCm.toFloat() * c[0].toFloat()
            result += age.toFloat() * c[2].toFloat()
            result += (impedance10 * c[3].toFloat()) / 10f
            result += c[4].toFloat()
            result += (weight10 * c[1].toFloat()) / 10f
            return result / 10_000f
        }

        fun bodyFatRatio(): Float {
            val ratio = (evaluate(0) / weight10) * 1_000f
            return ratio.coerceIn(5f, 45f)
        }

        fun muscleMass(bodyFat: Float): Float {
            val f3 = evaluate(2) / 10f
            val f4 = weight10 / 10f + (weight10 * bodyFat) / -1_000f - f3
            return when {
                f4 >= 4f -> f4 - 4f + f3
                f4 > 1f -> f3
                else -> f4 - 1f + f3
            }
        }

        fun waterPercent(muscleMass: Float): Float {
            var f5 = (evaluate(4) / weight10) * 10f
            val f4 = ((muscleMass - (weight10 * f5) / 1_000f) / weight10) * 1_000f
            if (f4 >= 32f || f4 <= 5f) {
                val bound = if (f4 >= 32f) -32f else -5f
                f5 = ((muscleMass + (weight10 * bound) / 1_000f) / weight10) * 1_000f
            }
            return roundOneDecimal((f5.toDouble() * 100.0).toFloat().toDouble())
                .coerceIn(20f, 85f)
        }

        fun proteinPercent(muscleMass: Float): Float {
            val protein = ((evaluate(4) / weight10) * 10f).coerceIn(20f, 85f)
            val residual = ((muscleMass - (weight10 * protein) / 1_000f) / weight10) * 1_000f
            return when {
                residual >= 32f -> 32f
                residual <= 5f -> 5f
                else -> residual
            }
        }
    }
}
