package com.girish.healthtracker.domain

import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observe(): Flow<Profile?>
    suspend fun save(profile: Profile)

    /** Atomically changes the profile and derived values, leaving raw readings and export state intact. */
    suspend fun saveWithRecalculatedMeasurements(profile: Profile, measurements: List<Measurement>)
}

interface MeasurementRepository {
    fun observeAll(): Flow<List<Measurement>>
    fun observeExports(): Flow<Map<String, ExportStatus>>
    suspend fun saveWithPendingExport(measurement: Measurement)
    suspend fun pendingExports(): List<Measurement>
    suspend fun setExportStatus(id: String, status: ExportStatus)
    suspend fun updateCompositions(measurements: List<Measurement>)
}
