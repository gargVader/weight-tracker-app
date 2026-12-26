package com.girish.healthtracker.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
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
class HistoryViewModelTest {
    @Test
    fun observesUpdatesAndRestoresSelection() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeRepository()
            val savedState = SavedStateHandle(mapOf("selectedId" to "restored"))
            val model = ViewModelProvider.create(store, viewModelFactory {
                initializer { HistoryViewModel(repository, savedState) { throw it } }
            })[HistoryViewModel::class]
            assertFalse(model.uiState.value.loaded)
            assertEquals("restored", model.uiState.value.selectedId)
            runCurrent()
            assertTrue(model.uiState.value.loaded)

            val measurement = Measurement("one", 123, null, 70.0, null, null)
            repository.measurements.value = listOf(measurement)
            repository.exports.value = mapOf("one" to ExportStatus.PENDING)
            model.select("one")
            runCurrent()
            assertEquals(listOf(measurement), model.uiState.value.measurements)
            assertEquals(mapOf("one" to ExportStatus.PENDING), model.uiState.value.exports)
            assertEquals("one", model.uiState.value.selectedId)
            assertEquals("one", savedState.get<String>("selectedId"))

            model.select(null)
            runCurrent()
            assertNull(model.uiState.value.selectedId)
            assertNull(savedState.get<String>("selectedId"))
        } finally {
            try {
                store.clear()
                runCurrent()
            } finally {
                Dispatchers.resetMain()
            }
        }
    }

    private class FakeRepository : MeasurementRepository {
        val measurements = MutableStateFlow<List<Measurement>>(emptyList())
        val exports = MutableStateFlow<Map<String, ExportStatus>>(emptyMap())
        override fun observeAll(): Flow<List<Measurement>> = measurements
        override fun observeExports(): Flow<Map<String, ExportStatus>> = exports
        override suspend fun saveWithPendingExport(measurement: Measurement) = Unit
        override suspend fun pendingExports(): List<Measurement> = emptyList()
        override suspend fun setExportStatus(id: String, status: ExportStatus) = Unit
        override suspend fun updateCompositions(measurements: List<Measurement>) = Unit
    }
}
