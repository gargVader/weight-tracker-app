package com.girish.healthtracker

import com.girish.healthtracker.domain.Composition
import com.girish.sdk.cm3hm.BodyComposition

fun BodyComposition.toDomain(): Composition = Composition(
    bmi = bmi,
    targetWeightKg = targetWeightKg,
    obesityDegreePct = obesityDegreePct,
    bodyFatPct = bodyFatPct,
    musclePct = musclePct,
    skeletalMusclePct = skeletalMusclePct,
    subcutaneousFatPct = subcutaneousFatPct,
    visceralFat = visceralFat,
    boneMassKg = boneMassKg,
    waterPct = waterPct,
    proteinPct = proteinPct,
    leanMassKg = leanMassKg,
    bmrKcal = bmrKcal,
    bodyAge = bodyAge,
)
