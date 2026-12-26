package com.girish.healthtracker.domain

import kotlinx.datetime.LocalDate

enum class BodyCompositionSex { MALE, FEMALE }

data class Profile(
    val heightCm: Int,
    val birthYear: Int,
    val birthMonth: Int?,
    val sex: BodyCompositionSex,
    val updatedAtEpochMs: Long,
) {
    /** With no birth day available, the birthday is treated as the start of the birth month. */
    fun ageAt(date: LocalDate): Int =
        date.year - birthYear - if (birthMonth != null && date.monthNumber < birthMonth) 1 else 0
}

data class Measurement(
    val id: String,
    val measuredAtEpochMs: Long,
    val zoneOffsetSeconds: Int?,
    val weightKg: Double,
    val impedanceOhms: Double?,
    val heartRateBpm: Int?,
    val composition: Composition? = null,
)

data class Composition(
    val bmi: Double? = null,
    val targetWeightKg: Double? = null,
    val obesityDegreePct: Double? = null,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val skeletalMusclePct: Double? = null,
    val subcutaneousFatPct: Double? = null,
    val visceralFat: Double? = null,
    val boneMassKg: Double? = null,
    val waterPct: Double? = null,
    val proteinPct: Double? = null,
    val leanMassKg: Double? = null,
    val bmrKcal: Int? = null,
    val bodyAge: Int? = null,
)

enum class ExportStatus { PENDING, WRITTEN, NEEDS_PERMISSION, RETRYABLE_FAILURE }
