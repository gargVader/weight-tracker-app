package com.girish.healthtracker.feature.settings

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.HealthStoreAccessException
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightHealthStore
import com.girish.healthtracker.domain.WeightWriteResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Test
    fun denialAndRefreshNeverExport() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repo = FakeRepository()
            val health = FakeHealthStore()
            val model = createModel(store, repo, health)
            runCurrent()
            assertEquals(0, health.writes)
            assertEquals(mapOf("one" to ExportStatus.PENDING), model.uiState.value.exports)
            model.onPermissionResult(false)
            assertFalse(model.uiState.value.hasPermission)
            assertEquals("Weight access was not granted. Measurements remain local.", model.uiState.value.message)
            model.dismissMessage()
            assertNull(model.uiState.value.message)
            health.permission = true
            model.refresh()
            runCurrent()
            assertEquals(HealthAvailability.AVAILABLE, model.uiState.value.availability)
            assertTrue(model.uiState.value.hasPermission)
            assertEquals(0, health.writes)
            assertEquals(0, repo.pendingCalls)
        } finally {
            try {
                store.clear()
                runCurrent()
            } finally {
                Dispatchers.resetMain()
            }
        }
    }

    @Test
    fun authorizationRetriesOnceAndUpdatesStatus() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repo = FakeRepository()
            val health = FakeHealthStore().apply { permission = true }
            val model = createModel(store, repo, health)
            model.onPermissionResult(true)
            runCurrent()
            assertEquals(1, repo.pendingCalls)
            assertEquals(1, health.writes)
            assertEquals(ExportStatus.WRITTEN, model.uiState.value.exports["one"])
            assertTrue(model.uiState.value.hasPermission)
            assertFalse(model.uiState.value.busy)
        } finally {
            try {
                store.clear()
                runCurrent()
            } finally {
                Dispatchers.resetMain()
            }
        }
    }

    @Test
    fun overlappingRetriesAreSuppressedAndFailureIsVisible() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repo = FakeRepository()
            val gate = CompletableDeferred<Unit>()
            val health = FakeHealthStore().apply {
                permission = true
                writeGate = gate
                result = WeightWriteResult.Failed("offline")
            }
            val model = createModel(store, repo, health)
            model.retry()
            model.retry()
            runCurrent()
            assertTrue(model.uiState.value.busy)
            model.retry()
            gate.complete(Unit)
            runCurrent()
            assertEquals(1, repo.pendingCalls)
            assertEquals(1, health.writes)
            assertEquals("offline", model.uiState.value.message)
            assertEquals(ExportStatus.RETRYABLE_FAILURE, model.uiState.value.exports["one"])
            assertFalse(model.uiState.value.busy)
        } finally {
            try {
                store.clear()
                runCurrent()
            } finally {
                Dispatchers.resetMain()
            }
        }
    }

    @Test
    fun expectedAndUnexpectedErrorsAreVisible() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repo = FakeRepository()
            val health = FakeHealthStore()
            val reported = mutableListOf<Throwable>()
            val model = createModel(store, repo, health) { reported.add(it) }
            health.error = HealthStoreAccessException("disconnected")
            model.refresh()
            runCurrent()
            assertEquals("disconnected", model.uiState.value.message)
            assertTrue(reported.isEmpty())
            val unexpected = IllegalStateException("unexpected")
            health.error = unexpected
            model.retry()
            runCurrent()
            assertEquals("unexpected", model.uiState.value.message)
            assertEquals(listOf<Throwable>(unexpected), reported)
            assertFalse(model.uiState.value.busy)
        } finally {
            try {
                store.clear()
                runCurrent()
            } finally {
                Dispatchers.resetMain()
            }
        }
    }

    private fun createModel(
        store: ViewModelStore,
        repo: FakeRepository,
        health: FakeHealthStore,
        reportError: (Throwable) -> Unit = { throw it },
    ): SettingsViewModel = ViewModelProvider.create(store, viewModelFactory {
        initializer { SettingsViewModel(repo, health, WeightExportCoordinator(repo, health), reportError) }
    })[SettingsViewModel::class]

    private class FakeRepository : MeasurementRepository {
        private val measurement = Measurement("one", 123, null, 70.0, null, null)
        val exports = MutableStateFlow(mapOf("one" to ExportStatus.PENDING))
        var pendingCalls = 0
        override fun observeAll(): Flow<List<Measurement>> = MutableStateFlow(listOf(measurement))
        override fun observeExports(): Flow<Map<String, ExportStatus>> = exports
        override suspend fun saveWithPendingExport(measurement: Measurement) = Unit
        override suspend fun pendingExports(): List<Measurement> {
            pendingCalls++
            return if (exports.value["one"] != ExportStatus.WRITTEN) listOf(measurement) else emptyList()
        }
        override suspend fun setExportStatus(id: String, status: ExportStatus) {
            exports.value += id to status
        }
        override suspend fun updateCompositions(measurements: List<Measurement>) = Unit
    }

    private class FakeHealthStore : WeightHealthStore {
        var permission = false
        var writes = 0
        var writeGate: CompletableDeferred<Unit>? = null
        var result: WeightWriteResult = WeightWriteResult.Written
        var error: Exception? = null
        override suspend fun availability(): HealthAvailability {
            error?.let { throw it }
            return HealthAvailability.AVAILABLE
        }
        override suspend fun hasWritePermission() = permission
        override suspend fun writeWeight(measurement: Measurement): WeightWriteResult {
            writes++
            writeGate?.await()
            return result
        }
    }
}
