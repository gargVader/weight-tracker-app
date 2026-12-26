package com.girish.healthtracker.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class WeightExportTest {
    private val measurement = Measurement("one", 123, null, 70.0, null, null)

    @Test
    fun localWeightOnlyReadingSurvivesMissingPermissionAndRetry() = runTest {
        val repo = FakeRepository()
        val store = FakeStore(repo)
        val coordinator = WeightExportCoordinator(repo, store)
        val result = SaveMeasurement(repo, coordinator).save(measurement)
        assertEquals(WeightWriteResult.NeedsPermission, result)
        assertEquals(listOf(measurement), repo.pendingExports())
        assertEquals(ExportStatus.NEEDS_PERMISSION, repo.statuses.value["one"])
        assertEquals(0, store.writes)

        store.permission = true
        assertEquals(WeightWriteResult.Written, coordinator.retryPending().results["one"])
        assertEquals(ExportStatus.WRITTEN, repo.statuses.value["one"])
        assertTrue(repo.pendingExports().isEmpty())
        coordinator.export(measurement)
        assertEquals(1, store.writes)
    }

    @Test
    fun failuresRemainRetryableAndCancellationPropagates() = runTest {
        val repo = FakeRepository()
        val store = FakeStore(repo).apply { permission = true; failure = true }
        val coordinator = WeightExportCoordinator(repo, store)
        assertTrue(SaveMeasurement(repo, coordinator).save(measurement) is WeightWriteResult.Failed)
        assertEquals(ExportStatus.RETRYABLE_FAILURE, repo.statuses.value["one"])
        store.failure = false
        store.cancel = true
        assertFailsWith<CancellationException> { coordinator.retryPending() }
        assertEquals(ExportStatus.RETRYABLE_FAILURE, repo.statuses.value["one"])
        store.cancel = false
        assertEquals(WeightWriteResult.Written, coordinator.retryPending().results["one"])
    }

    @Test
    fun unavailableProviderAndRevokedPermissionRemainVisible() = runTest {
        val repo = FakeRepository()
        val store = FakeStore(repo).apply { availability = HealthAvailability.NEEDS_UPDATE }
        val coordinator = WeightExportCoordinator(repo, store)
        assertTrue(SaveMeasurement(repo, coordinator).save(measurement) is WeightWriteResult.Failed)
        assertEquals(ExportStatus.RETRYABLE_FAILURE, repo.statuses.value["one"])
        store.availability = HealthAvailability.AVAILABLE
        store.permission = true
        store.revoked = true
        assertEquals(WeightWriteResult.NeedsPermission, coordinator.retryPending().results["one"])
        assertEquals(ExportStatus.NEEDS_PERMISSION, repo.statuses.value["one"])
    }

    @Test
    fun ageUsesBirthMonthWhenKnown() {
        val profile = Profile(170, 2000, 7, BodyCompositionSex.FEMALE, 0)
        assertEquals(25, profile.ageAt(LocalDate(2026, 6, 30)))
        assertEquals(26, profile.ageAt(LocalDate(2026, 7, 1)))
        assertEquals(26, profile.copy(birthMonth = null).ageAt(LocalDate(2026, 1, 1)))
    }

    @Test
    fun profileAndMeasurementValidationUseLocalDateAndFiniteWeight() = runTest {
        val date = LocalDate(2026, 6, 1)
        val valid = Profile(170, 2000, 7, BodyCompositionSex.FEMALE, 0)
        assertTrue(valid.validationErrors(date).isEmpty())
        assertEquals(listOf(ValidationError.INVALID_HEIGHT), valid.copy(heightCm = 0).validationErrors(date))
        assertEquals(listOf(ValidationError.INVALID_HEIGHT), valid.copy(heightCm = 301).validationErrors(date))
        assertTrue(valid.copy(heightCm = 300).validationErrors(date).isEmpty())
        assertEquals(listOf(ValidationError.INVALID_BIRTH_YEAR), valid.copy(birthYear = 2027).validationErrors(date))
        assertEquals(listOf(ValidationError.INVALID_BIRTH_MONTH), valid.copy(birthMonth = 13).validationErrors(date))
        assertEquals(listOf(ValidationError.INVALID_AGE), valid.copy(birthYear = 2026).validationErrors(date))
        assertEquals(listOf(ValidationError.INVALID_AGE), valid.copy(birthYear = 1800).validationErrors(date))
        for (weight in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(listOf(ValidationError.INVALID_WEIGHT), measurement.copy(weightKg = weight).validationErrors())
        }
        val repo = FakeRepository()
        val coordinator = WeightExportCoordinator(repo, FakeStore(repo))
        assertFailsWith<IllegalArgumentException> { SaveMeasurement(repo, coordinator).save(measurement.copy(weightKg = Double.NaN)) }
        assertTrue(repo.measurements.value.isEmpty())
    }

    @Test
    fun unexpectedStoreExceptionsPropagateWithoutChangingStatus() = runTest {
        val repo = FakeRepository()
        val store = FakeStore(repo).apply { permission = true; unexpected = true }
        val coordinator = WeightExportCoordinator(repo, store)
        assertFailsWith<IllegalStateException> { SaveMeasurement(repo, coordinator).save(measurement) }
        assertEquals(ExportStatus.PENDING, repo.statuses.value["one"])
    }

    @Test
    fun storeAccessFailureIsRetryable() = runTest {
        val repo = FakeRepository()
        val store = FakeStore(repo).apply { accessFailure = true }
        val coordinator = WeightExportCoordinator(repo, store)
        assertEquals(WeightWriteResult.Failed("provider disconnected"), SaveMeasurement(repo, coordinator).save(measurement))
        assertEquals(ExportStatus.RETRYABLE_FAILURE, repo.statuses.value["one"])
        store.accessFailure = false
        store.permission = true
        assertEquals(WeightWriteResult.Written, coordinator.retryPending().results["one"])
    }

    private class FakeRepository : MeasurementRepository {
        val measurements = MutableStateFlow<List<Measurement>>(emptyList())
        val statuses = MutableStateFlow<Map<String, ExportStatus>>(emptyMap())
        override fun observeAll(): Flow<List<Measurement>> = measurements
        override fun observeExports(): Flow<Map<String, ExportStatus>> = statuses
        override suspend fun saveWithPendingExport(measurement: Measurement) {
            measurements.value += measurement
            statuses.value += measurement.id to ExportStatus.PENDING
        }
        override suspend fun pendingExports() = measurements.value.filter { statuses.value[it.id] != ExportStatus.WRITTEN }
        override suspend fun setExportStatus(id: String, status: ExportStatus) { statuses.value += id to status }
        override suspend fun updateCompositions(measurements: List<Measurement>) = Unit
    }

    private class FakeStore(private val repo: FakeRepository) : WeightHealthStore {
        var permission = false
        var failure = false
        var cancel = false
        var revoked = false
        var unexpected = false
        var accessFailure = false
        var availability = HealthAvailability.AVAILABLE
        var writes = 0
        override suspend fun availability() = availability
        override suspend fun hasWritePermission(): Boolean {
            if (accessFailure) throw HealthStoreAccessException("provider disconnected")
            return permission
        }
        override suspend fun writeWeight(measurement: Measurement): WeightWriteResult {
            assertTrue(repo.measurements.value.contains(measurement))
            assertTrue(repo.statuses.value.containsKey(measurement.id))
            if (cancel) throw CancellationException()
            if (unexpected) error("unexpected")
            writes++
            if (revoked) return WeightWriteResult.NeedsPermission
            return if (failure) WeightWriteResult.Failed("offline") else WeightWriteResult.Written
        }
    }
}
