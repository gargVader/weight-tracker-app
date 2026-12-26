package com.girish.healthtracker.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.Profile

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String = "default",
    @ColumnInfo(name = "height_cm") val heightCm: Int,
    @ColumnInfo(name = "birth_year") val birthYear: Int,
    @ColumnInfo(name = "birth_month") val birthMonth: Int?,
    @ColumnInfo(name = "body_composition_sex") val sex: String,
    @ColumnInfo(name = "updated_at_epoch_ms") val updatedAtEpochMs: Long,
)

data class CompositionColumns(
    val bmi: Double?,
    @ColumnInfo(name = "target_weight_kg") val targetWeightKg: Double?,
    @ColumnInfo(name = "obesity_degree_pct") val obesityDegreePct: Double?,
    @ColumnInfo(name = "body_fat_pct") val bodyFatPct: Double?,
    @ColumnInfo(name = "muscle_pct") val musclePct: Double?,
    @ColumnInfo(name = "skeletal_muscle_pct") val skeletalMusclePct: Double?,
    @ColumnInfo(name = "subcutaneous_fat_pct") val subcutaneousFatPct: Double?,
    @ColumnInfo(name = "visceral_fat") val visceralFat: Double?,
    @ColumnInfo(name = "bone_mass_kg") val boneMassKg: Double?,
    @ColumnInfo(name = "water_pct") val waterPct: Double?,
    @ColumnInfo(name = "protein_pct") val proteinPct: Double?,
    @ColumnInfo(name = "lean_mass_kg") val leanMassKg: Double?,
    @ColumnInfo(name = "bmr_kcal") val bmrKcal: Int?,
    @ColumnInfo(name = "body_age") val bodyAge: Int?,
)

@Entity(tableName = "measurements", indices = [Index(value = ["measured_at_epoch_ms"], orders = [Index.Order.DESC])])
data class MeasurementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "measured_at_epoch_ms") val measuredAtEpochMs: Long,
    @ColumnInfo(name = "zone_offset_seconds") val zoneOffsetSeconds: Int?,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "impedance_ohms") val impedanceOhms: Double?,
    @ColumnInfo(name = "heart_rate_bpm") val heartRateBpm: Int?,
    @Embedded val composition: CompositionColumns?,
)

@Entity(
    tableName = "health_connect_weight_exports",
    foreignKeys = [ForeignKey(entity = MeasurementEntity::class, parentColumns = ["id"], childColumns = ["measurement_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("status")],
)
data class ExportEntity(
    @PrimaryKey @ColumnInfo(name = "measurement_id") val measurementId: String,
    val status: String,
)

internal fun Profile.toEntity() = ProfileEntity(
    heightCm = heightCm, birthYear = birthYear, birthMonth = birthMonth,
    sex = sex.name.lowercase(), updatedAtEpochMs = updatedAtEpochMs,
)
internal fun ProfileEntity.toDomain() = Profile(heightCm, birthYear, birthMonth, BodyCompositionSex.valueOf(sex.uppercase()), updatedAtEpochMs)
internal fun Composition.toColumns() = CompositionColumns(
    bmi, targetWeightKg, obesityDegreePct, bodyFatPct, musclePct, skeletalMusclePct,
    subcutaneousFatPct, visceralFat, boneMassKg, waterPct, proteinPct, leanMassKg, bmrKcal, bodyAge,
)
internal fun CompositionColumns.toDomain() = Composition(
    bmi, targetWeightKg, obesityDegreePct, bodyFatPct, musclePct, skeletalMusclePct,
    subcutaneousFatPct, visceralFat, boneMassKg, waterPct, proteinPct, leanMassKg, bmrKcal, bodyAge,
)
internal fun Measurement.toEntity() = MeasurementEntity(id, measuredAtEpochMs, zoneOffsetSeconds, weightKg, impedanceOhms, heartRateBpm, composition?.toColumns())
internal fun MeasurementEntity.toDomain() = Measurement(id, measuredAtEpochMs, zoneOffsetSeconds, weightKg, impedanceOhms, heartRateBpm, composition?.toDomain())
internal fun ExportEntity.toStatus() = ExportStatus.valueOf(status)
