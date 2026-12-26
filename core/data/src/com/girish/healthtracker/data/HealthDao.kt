package com.girish.healthtracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HealthDao {
    @Query("SELECT * FROM profile WHERE id = 'default'")
    abstract fun observeProfile(): Flow<ProfileEntity?>

    @Upsert
    abstract suspend fun saveProfile(profile: ProfileEntity)

    @Query("SELECT * FROM measurements ORDER BY measured_at_epoch_ms DESC, id ASC")
    abstract fun observeMeasurements(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM health_connect_weight_exports")
    abstract fun observeExports(): Flow<List<ExportEntity>>

    @Query("SELECT measurements.* FROM measurements INNER JOIN health_connect_weight_exports ON measurements.id = health_connect_weight_exports.measurement_id WHERE health_connect_weight_exports.status != 'WRITTEN' ORDER BY measured_at_epoch_ms ASC, id ASC")
    abstract suspend fun pendingExports(): List<MeasurementEntity>

    @Insert
    protected abstract suspend fun insertMeasurement(measurement: MeasurementEntity)

    @Insert
    protected abstract suspend fun insertExport(export: ExportEntity)

    @Transaction
    open suspend fun saveWithPendingExport(measurement: MeasurementEntity) {
        insertMeasurement(measurement)
        insertExport(ExportEntity(measurement.id, "PENDING"))
    }

    @Query("UPDATE health_connect_weight_exports SET status = :status WHERE measurement_id = :id")
    abstract suspend fun setExportStatus(id: String, status: String): Int

    @Query("""
        UPDATE measurements SET bmi = :bmi, target_weight_kg = :targetWeightKg,
        obesity_degree_pct = :obesityDegreePct, body_fat_pct = :bodyFatPct,
        muscle_pct = :musclePct, skeletal_muscle_pct = :skeletalMusclePct,
        subcutaneous_fat_pct = :subcutaneousFatPct, visceral_fat = :visceralFat,
        bone_mass_kg = :boneMassKg, water_pct = :waterPct, protein_pct = :proteinPct,
        lean_mass_kg = :leanMassKg, bmr_kcal = :bmrKcal, body_age = :bodyAge WHERE id = :id
    """)
    protected abstract suspend fun updateComposition(
        id: String, bmi: Double?, targetWeightKg: Double?, obesityDegreePct: Double?,
        bodyFatPct: Double?, musclePct: Double?, skeletalMusclePct: Double?,
        subcutaneousFatPct: Double?, visceralFat: Double?, boneMassKg: Double?,
        waterPct: Double?, proteinPct: Double?, leanMassKg: Double?, bmrKcal: Int?, bodyAge: Int?,
    )

    @Transaction
    open suspend fun updateCompositions(measurements: List<MeasurementEntity>) {
        for (measurement in measurements) {
            val c = measurement.composition
            updateComposition(
                measurement.id, c?.bmi, c?.targetWeightKg, c?.obesityDegreePct,
                c?.bodyFatPct, c?.musclePct, c?.skeletalMusclePct, c?.subcutaneousFatPct,
                c?.visceralFat, c?.boneMassKg, c?.waterPct, c?.proteinPct, c?.leanMassKg,
                c?.bmrKcal, c?.bodyAge,
            )
        }
    }

    @Transaction
    open suspend fun saveProfileAndCompositions(profile: ProfileEntity, measurements: List<MeasurementEntity>) {
        saveProfile(profile)
        updateCompositions(measurements)
    }
}
