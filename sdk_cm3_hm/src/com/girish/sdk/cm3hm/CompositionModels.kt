package com.girish.sdk.cm3hm

enum class CompositionSex {
    MALE,
    FEMALE,
}

data class CompositionProfile(
    val heightCm: Int,
    val age: Int,
    val sex: CompositionSex,
)

data class BodyComposition(
    val bmi: Double,
    val targetWeightKg: Double,
    val obesityDegreePct: Double,
    val bodyFatPct: Double?,
    val musclePct: Double?,
    val skeletalMusclePct: Double?,
    val subcutaneousFatPct: Double?,
    val visceralFat: Double?,
    val boneMassKg: Double?,
    val waterPct: Double?,
    val proteinPct: Double?,
    val bmrKcal: Int?,
    val bodyAge: Int?,
    val leanMassKg: Double?,
)
