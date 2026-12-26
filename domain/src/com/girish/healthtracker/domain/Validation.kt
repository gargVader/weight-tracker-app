package com.girish.healthtracker.domain

import kotlinx.datetime.LocalDate

enum class ValidationError {
    INVALID_HEIGHT,
    INVALID_BIRTH_YEAR,
    INVALID_BIRTH_MONTH,
    INVALID_AGE,
    INVALID_WEIGHT,
}

/** [asOf] is supplied by the caller so validation uses the relevant local date. */
fun Profile.validationErrors(asOf: LocalDate): List<ValidationError> = buildList {
    if (heightCm !in 1..300) add(ValidationError.INVALID_HEIGHT)
    if (birthYear !in 1..asOf.year) add(ValidationError.INVALID_BIRTH_YEAR)
    if (birthMonth != null && birthMonth !in 1..12) add(ValidationError.INVALID_BIRTH_MONTH)
    if (birthYear in 1..asOf.year && (birthMonth == null || birthMonth in 1..12) && ageAt(asOf) !in 0..130) {
        add(ValidationError.INVALID_AGE)
    }
}

fun Measurement.validationErrors(): List<ValidationError> =
    if (!weightKg.isFinite() || weightKg <= 0.0) listOf(ValidationError.INVALID_WEIGHT) else emptyList()
