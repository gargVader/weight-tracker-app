package com.girish.healthtracker.feature.scale

import androidx.lifecycle.ViewModelStore
import com.girish.healthtracker.bluetooth.Advertisement
import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Composition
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ScaleViewModelTest {
    @Test
    fun permissionDenialDoesNotScanAndForegroundResumesOnlyRequestedScanning() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val model = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime })
        store.put("scale", model)
        try {
            runCurrent()
            model.onForeground()
            assertTrue(model.uiState.value.requestBluetoothPermission)
            assertTrue(model.consumePermissionRequest())
            assertFalse(model.consumePermissionRequest())
            model.onBackground()
            model.onForeground()
            runCurrent()
            assertFalse(model.uiState.value.requestBluetoothPermission)
            model.onPermissionResult(false)
            runCurrent()
            assertEquals(0, scanner.starts)
            assertTrue(model.permissionDenied)
            assertTrue(model.uiState.value.message!!.contains("denied"))
            model.onBackground()
            model.onForeground()
            runCurrent()
            assertFalse(model.uiState.value.requestBluetoothPermission)
            assertEquals(0, scanner.starts)
            model.startScanning()
            assertTrue(model.consumePermissionRequest())
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(1, scanner.starts)
            assertFalse(model.permissionDenied)
            model.onBackground()
            model.startScanning()
            assertEquals(1, scanner.starts)
            model.onForeground()
            runCurrent()
            assertEquals(2, scanner.starts)
            model.stopScanning()
            model.onBackground()
            model.onForeground()
            runCurrent()
            assertEquals(2, scanner.starts)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun openingRequestsPermissionBeforeProfileSetupAndScansWhenProfileIsSaved() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val profiles = ViewModelProfiles(null)
        val model = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime }, profiles)
        store.put("scale", model)
        try {
            model.onForeground()
            assertTrue(model.uiState.value.requestBluetoothPermission)
            assertTrue(model.consumePermissionRequest())
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(0, scanner.starts)
            profiles.save(testProfile)
            runCurrent()
            assertEquals(1, scanner.starts)
            assertEquals(ScanState.Scanning, model.uiState.value.scanState)
            profiles.save(testProfile.copy(heightCm = 171))
            runCurrent()
            assertEquals(1, scanner.starts)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun stopSurvivesProfileUpdatesAndForegroundReturnButNewSessionStartsAutomatically() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val profiles = ViewModelProfiles()
        val model = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime }, profiles)
        store.put("scale", model)
        try {
            model.onForeground()
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(1, scanner.starts)
            model.stopScanning()
            profiles.save(testProfile.copy(heightCm = 171))
            model.onBackground()
            model.onForeground()
            runCurrent()
            assertEquals(1, scanner.starts)
            assertFalse(model.uiState.value.requestBluetoothPermission)
            store.clear()
            runCurrent()
            val fresh = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime }, profiles)
            store.put("scale", fresh)
            fresh.onForeground()
            fresh.onPermissionResult(true)
            runCurrent()
            assertEquals(2, scanner.starts)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun permissionGrantAfterStopDoesNotRestartScanning() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val model = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime })
        store.put("scale", model)
        try {
            runCurrent()
            model.onForeground()
            assertTrue(model.consumePermissionRequest())
            model.stopScanning()
            model.onBackground()
            model.onPermissionResult(true)
            model.onForeground()
            runCurrent()
            assertEquals(0, scanner.starts)
            model.startScanning()
            runCurrent()
            assertEquals(1, scanner.starts)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun revokedPermissionRequestsAgainWithoutRepeatedScanAttempts() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val profiles = ViewModelProfiles()
        val model = model(scanner, ViewModelMeasurements(), { testScheduler.currentTime }, profiles)
        store.put("scale", model)
        try {
            model.onForeground()
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(1, scanner.starts)
            model.onBackground()
            scanner.permissionGranted = false
            model.onForeground()
            runCurrent()
            assertEquals(2, scanner.starts)
            assertEquals(ScanState.PermissionRequired, model.uiState.value.scanState)
            assertTrue(model.consumePermissionRequest())
            profiles.save(testProfile.copy(heightCm = 171))
            runCurrent()
            assertEquals(2, scanner.starts)
            assertFalse(model.uiState.value.requestBluetoothPermission)
            scanner.permissionGranted = true
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(3, scanner.starts)
            assertEquals(ScanState.Scanning, model.uiState.value.scanState)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun finalizedReadingIsSavedOnceAndLiveWeightStaysUnsaved() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val measurements = ViewModelMeasurements()
        val model = model(scanner, measurements, { testScheduler.currentTime })
        store.put("scale", model)
        try {
            runCurrent()
            model.onForeground()
            model.onForeground()
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(1, scanner.starts)
            scanner.events.emit(weight(stable = false))
            runCurrent()
            assertEquals(70.0, model.uiState.value.session.liveWeightKg)
            assertTrue(measurements.history.value.isEmpty())
            scanner.events.emit(weight(stable = true))
            runCurrent()
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(1, measurements.history.value.size)
            assertEquals(ExportStatus.NEEDS_PERMISSION, measurements.exports.value["reading"])
            assertTrue(model.uiState.value.message!!.contains("saved locally"))
            scanner.events.emit(weight(stable = true))
            runCurrent()
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(1, measurements.history.value.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun backgroundDiscardsPartialReadingAndClearingStopsScanner() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        val scanner = ViewModelScanner()
        val measurements = ViewModelMeasurements()
        val model = model(scanner, measurements, { testScheduler.currentTime })
        store.put("scale", model)
        try {
            runCurrent()
            model.onForeground()
            model.onPermissionResult(true)
            runCurrent()
            scanner.events.emit(weight(stable = true))
            runCurrent()
            model.onBackground()
            advanceTimeBy(5_000)
            runCurrent()
            assertTrue(measurements.history.value.isEmpty())
            assertEquals(ScanState.Idle, model.uiState.value.scanState)
            assertFalse(model.uiState.value.session.waitingForImpedance)
            model.onForeground()
            runCurrent()
            assertEquals(ScanState.Scanning, scanner.state.value)
            store.clear()
            assertEquals(ScanState.Idle, scanner.state.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private fun model(
        scanner: ViewModelScanner,
        measurements: ViewModelMeasurements,
        elapsedMs: () -> Long,
        profiles: ProfileRepository = ViewModelProfiles(),
    ): ScaleViewModel =
        ScaleViewModel(
            scanner, profiles, measurements, WeightExportCoordinator(measurements, NoPermissionStore), Mutex(),
            createMeasurement = { reading, composition ->
                Measurement("reading", reading.measuredAtEpochMs, 0, reading.weightKg, reading.impedanceOhms, reading.heartRateBpm, Composition(bmi = composition.bmi))
            },
            reportError = { throw AssertionError("Unexpected ViewModel failure", it) },
            elapsedMs = elapsedMs,
        )
}

private class ViewModelScanner : ScaleScanner {
    override val state = MutableStateFlow<ScanState>(ScanState.Idle)
    val events = MutableSharedFlow<Advertisement>()
    override val advertisements = events
    var starts = 0
    var permissionGranted = true
    override fun start() {
        starts++
        state.value = if (permissionGranted) ScanState.Scanning else ScanState.PermissionRequired
    }
    override fun stop() { state.value = ScanState.Idle }
}

private val testProfile = Profile(170, 1990, null, BodyCompositionSex.MALE, 0)

private class ViewModelProfiles(initial: Profile? = testProfile) : ProfileRepository {
    private val profile = MutableStateFlow(initial)
    override fun observe() = profile
    override suspend fun save(profile: Profile) { this.profile.value = profile }
    override suspend fun saveWithRecalculatedMeasurements(profile: Profile, measurements: List<Measurement>) { save(profile) }
}

private class ViewModelMeasurements : MeasurementRepository {
    val history = MutableStateFlow<List<Measurement>>(emptyList())
    val exports = MutableStateFlow<Map<String, ExportStatus>>(emptyMap())
    override fun observeAll() = history
    override fun observeExports() = exports
    override suspend fun saveWithPendingExport(measurement: Measurement) {
        history.value += measurement
        exports.value += measurement.id to ExportStatus.PENDING
    }
    override suspend fun pendingExports() = history.value.filter { exports.value[it.id] != ExportStatus.WRITTEN }
    override suspend fun setExportStatus(id: String, status: ExportStatus) { exports.value += id to status }
    override suspend fun updateCompositions(measurements: List<Measurement>) { history.value = measurements }
}

private object NoPermissionStore : WeightHealthStore {
    override suspend fun availability() = HealthAvailability.AVAILABLE
    override suspend fun hasWritePermission() = false
    override suspend fun writeWeight(measurement: Measurement) = WeightWriteResult.NeedsPermission
}
