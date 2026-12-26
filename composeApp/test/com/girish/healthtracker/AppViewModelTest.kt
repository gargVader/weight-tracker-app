package com.girish.healthtracker

import androidx.lifecycle.ViewModelStore
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightHealthStore
import com.girish.healthtracker.domain.WeightWriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    @Test
    fun retriesOncePerForegroundEntryAndSurfacesFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val measurements = AppMeasurements()
        val model = AppViewModel(AppProfiles(), WeightExportCoordinator(measurements, FailedHealthStore)) { throw AssertionError(it) }
        store.put("app", model)
        try {
            model.onForeground()
            model.onForeground()
            runCurrent()
            assertTrue(model.uiState.value.loaded)
            assertEquals(1, measurements.retries)
            assertEquals("Provider offline", model.uiState.value.message)
            model.dismissMessage()
            model.onForeground()
            runCurrent()
            assertEquals(1, measurements.retries)
            model.onBackground()
            model.onForeground()
            runCurrent()
            assertEquals(2, measurements.retries)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }
}

private class AppProfiles : ProfileRepository {
    override fun observe() = MutableStateFlow<Profile?>(null)
    override suspend fun save(profile: Profile) = Unit
    override suspend fun saveWithRecalculatedMeasurements(profile: Profile, measurements: List<Measurement>) = Unit
}

private class AppMeasurements : MeasurementRepository {
    private val reading = Measurement("pending", 123, null, 70.0, null, null)
    private val statuses = MutableStateFlow(mapOf("pending" to ExportStatus.PENDING))
    var retries = 0
    override fun observeAll() = MutableStateFlow(listOf(reading))
    override fun observeExports() = statuses
    override suspend fun pendingExports(): List<Measurement> { retries++; return listOf(reading) }
    override suspend fun setExportStatus(id: String, status: ExportStatus) { statuses.value += id to status }
    override suspend fun saveWithPendingExport(measurement: Measurement) = Unit
    override suspend fun updateCompositions(measurements: List<Measurement>) = Unit
}

private object FailedHealthStore : WeightHealthStore {
    override suspend fun availability() = HealthAvailability.AVAILABLE
    override suspend fun hasWritePermission() = true
    override suspend fun writeWeight(measurement: Measurement) = WeightWriteResult.Failed("Provider offline")
}
