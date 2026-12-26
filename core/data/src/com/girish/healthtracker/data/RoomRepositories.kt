package com.girish.healthtracker.data

import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import kotlinx.coroutines.flow.map

class RoomProfileRepository(database: AppDatabase) : ProfileRepository {
    private val dao = database.healthDao()
    override fun observe() = dao.observeProfile().map { it?.toDomain() }
    override suspend fun save(profile: Profile) = dao.saveProfile(profile.toEntity())
    override suspend fun saveWithRecalculatedMeasurements(profile: Profile, measurements: List<Measurement>) =
        dao.saveProfileAndCompositions(profile.toEntity(), measurements.map { it.toEntity() })
}

class RoomMeasurementRepository(database: AppDatabase) : MeasurementRepository {
    private val dao = database.healthDao()
    override fun observeAll() = dao.observeMeasurements().map { rows -> rows.map { it.toDomain() } }
    override fun observeExports() = dao.observeExports().map { rows -> rows.associate { it.measurementId to it.toStatus() } }
    override suspend fun saveWithPendingExport(measurement: Measurement) = dao.saveWithPendingExport(measurement.toEntity())
    override suspend fun pendingExports() = dao.pendingExports().map { it.toDomain() }
    override suspend fun setExportStatus(id: String, status: ExportStatus) {
        check(dao.setExportStatus(id, status.name) == 1) { "No export row for measurement: $id" }
    }
    override suspend fun updateCompositions(measurements: List<Measurement>) = dao.updateCompositions(measurements.map { it.toEntity() })
}
