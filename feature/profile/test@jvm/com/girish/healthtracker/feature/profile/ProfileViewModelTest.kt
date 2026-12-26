package com.girish.healthtracker.feature.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val stores = mutableListOf<ViewModelStore>()
    private val measurements = FakeMeasurements()
    private val profiles = FakeProfiles(measurements)
    private val errors = mutableListOf<Throwable>()
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2025-06-15T12:00:00Z")
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        stores.forEach { it.clear() }
        Dispatchers.resetMain()
    }

    private fun viewModel(
        handle: SavedStateHandle = SavedStateHandle(),
        mutex: Mutex = Mutex(),
        clock: Clock = this.clock,
    ): ProfileViewModel {
        val store = ViewModelStore()
        stores += store
        return ViewModelProvider.create(store, viewModelFactory {
            initializer {
                ProfileViewModel(
                    profiles, measurements, mutex, handle,
                    toComposition = { Composition(bmi = it.bmi) },
                    reportError = { errors += it },
                    clock = clock,
                )
            }
        })[ProfileViewModel::class]
    }

    @Test
    fun invalidDraftDoesNotWrite() = runTest {
        val vm = viewModel()
        runCurrent()
        vm.updateHeight("0")
        vm.updateBirthYear("1990")
        vm.save()
        runCurrent()

        assertEquals("Enter a height between 1 and 300 cm.", vm.uiState.value.validation)
        assertEquals(0, profiles.writes)
        assertFalse(vm.uiState.value.saving)
        assertFalse(vm.uiState.value.saved)
    }

    @Test
    fun saveRecalculatesWithoutChangingRawReadingsOrExportStatus() = runTest {
        val reading = Measurement("reading", 1_700_000_000_000, 3600, 75.0, 500.0, 70, Composition(bmi = 1.0))
        measurements.rows.value = listOf(reading)
        measurements.exports.value = mapOf(reading.id to ExportStatus.WRITTEN)
        val vm = viewModel()
        runCurrent()
        vm.updateHeight("175")
        vm.updateBirthYear("1990")
        vm.updateBirthMonth("5")
        vm.updateSex(BodyCompositionSex.FEMALE)
        vm.save()
        runCurrent()

        val saved = measurements.rows.value.single()
        assertEquals(reading.copy(composition = saved.composition), saved)
        assertTrue(saved.composition != null && saved.composition != reading.composition)
        assertEquals(mapOf(reading.id to ExportStatus.WRITTEN), measurements.exports.value)
        assertEquals(1, profiles.writes)
        assertEquals(BodyCompositionSex.FEMALE, profiles.profile.value?.sex)
        assertEquals(clock.now().toEpochMilliseconds(), profiles.profile.value?.updatedAtEpochMs)
        assertTrue(vm.uiState.value.saved)
        assertFalse(vm.uiState.value.saving)
        vm.consumeSaved()
        assertFalse(vm.uiState.value.saved)
    }

    @Test
    fun restoredDraftSurvivesRepositoryObservationAndBeginEditingResetsIt() = runTest {
        profiles.profile.value = Profile(175, 1990, 5, BodyCompositionSex.MALE, 1)
        val handle = SavedStateHandle()
        val first = viewModel(handle)
        runCurrent()
        first.updateHeight("181")
        first.updateBirthMonth("")
        first.updateSex(BodyCompositionSex.FEMALE)
        stores.last().clear()

        val restored = viewModel(handle)
        assertEquals("181", restored.uiState.value.height)
        runCurrent()
        assertEquals("181", restored.uiState.value.height)
        assertEquals("", restored.uiState.value.birthMonth)
        assertEquals(BodyCompositionSex.FEMALE, restored.uiState.value.sex)
        assertEquals(profiles.profile.value, restored.uiState.value.profile)

        restored.beginEditing()
        assertEquals("175", restored.uiState.value.height)
        assertEquals("5", restored.uiState.value.birthMonth)
        assertEquals(BodyCompositionSex.MALE, restored.uiState.value.sex)
    }

    @Test
    fun queuedPreSaveObservationDoesNotReplaceSavedProfile() = runTest {
        val old = Profile(165, 1980, null, BodyCompositionSex.MALE, 1)
        val observed = MutableSharedFlow<Profile?>(replay = 1)
        observed.emit(old)
        profiles.observation = observed
        val vm = viewModel()
        runCurrent()
        vm.updateHeight("175")
        vm.save()
        runCurrent()
        val saved = profiles.profile.value
        assertEquals("175", vm.uiState.value.height)

        observed.emit(old)
        runCurrent()
        assertEquals(saved, vm.uiState.value.profile)
        assertEquals("175", vm.uiState.value.height)

        observed.emit(saved)
        runCurrent()
        val newer = Profile(180, 1980, null, BodyCompositionSex.MALE, 2)
        observed.emit(newer)
        runCurrent()
        assertEquals(newer, vm.uiState.value.profile)
        assertEquals("180", vm.uiState.value.height)
    }

    @Test
    fun saveWaitsForSharedWriteLockBeforeReadingHistory() = runTest {
        val mutex = Mutex(locked = true)
        val vm = viewModel(mutex = mutex)
        runCurrent()
        vm.updateHeight("175")
        vm.updateBirthYear("1990")
        vm.save()
        vm.save()
        runCurrent()
        assertTrue(vm.uiState.value.saving)
        assertEquals(0, profiles.writes)

        val reading = Measurement("new", 1_700_000_000_000, null, 75.0, null, null)
        measurements.rows.value = listOf(reading)
        mutex.unlock()
        runCurrent()
        assertEquals(1, profiles.writes)
        assertEquals(reading.id, measurements.rows.value.single().id)
        assertTrue(measurements.rows.value.single().composition != null)
    }

    @Test
    fun clockFailureIsReportedAndClearsSaving() = runTest {
        val failure = IllegalStateException("clock failed")
        val vm = viewModel(clock = object : Clock {
            override fun now(): Instant = throw failure
        })
        runCurrent()
        vm.save()
        assertTrue(vm.uiState.value.saving)
        runCurrent()
        assertSame(failure, errors.single())
        assertEquals("clock failed", vm.uiState.value.message)
        assertFalse(vm.uiState.value.saving)
        assertEquals(0, profiles.writes)
    }

    @Test
    fun failedWriteReportsErrorAndKeepsDraft() = runTest {
        val failure = IllegalStateException("write failed")
        profiles.failure = failure
        val vm = viewModel()
        runCurrent()
        vm.updateHeight("175")
        vm.updateBirthYear("1990")
        vm.save()
        runCurrent()

        assertSame(failure, errors.single())
        assertEquals("write failed", vm.uiState.value.message)
        assertEquals("175", vm.uiState.value.height)
        assertNull(profiles.profile.value)
        assertFalse(vm.uiState.value.saving)
        assertFalse(vm.uiState.value.saved)
        vm.dismissMessage()
        assertNull(vm.uiState.value.message)
    }
}

private class FakeProfiles(private val measurements: FakeMeasurements) : ProfileRepository {
    val profile = MutableStateFlow<Profile?>(null)
    var observation: Flow<Profile?> = profile
    var failure: Throwable? = null
    var writes = 0

    override fun observe() = observation
    override suspend fun save(profile: Profile) { error("Unexpected non-atomic save") }
    override suspend fun saveWithRecalculatedMeasurements(profile: Profile, measurements: List<Measurement>) {
        failure?.let { throw it }
        writes++
        this.measurements.rows.value = measurements
        this.profile.value = profile
    }
}

private class FakeMeasurements : MeasurementRepository {
    val rows = MutableStateFlow<List<Measurement>>(emptyList())
    val exports = MutableStateFlow<Map<String, ExportStatus>>(emptyMap())

    override fun observeAll() = rows
    override fun observeExports() = exports
    override suspend fun saveWithPendingExport(measurement: Measurement) { error("Unexpected write") }
    override suspend fun pendingExports(): List<Measurement> = error("Unexpected read")
    override suspend fun setExportStatus(id: String, status: ExportStatus) { error("Unexpected write") }
    override suspend fun updateCompositions(measurements: List<Measurement>) { error("Unexpected write") }
}
