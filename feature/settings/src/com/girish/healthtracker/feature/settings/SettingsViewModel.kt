package com.girish.healthtracker.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.HealthStoreAccessException
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightHealthStore
import com.girish.healthtracker.domain.WeightWriteResult
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val availability: HealthAvailability? = null,
    val hasPermission: Boolean = false,
    val exports: Map<String, ExportStatus> = emptyMap(),
    val busy: Boolean = false,
    val message: String? = null,
)

class SettingsViewModel(
    measurements: MeasurementRepository,
    private val healthStore: WeightHealthStore,
    private val exporter: WeightExportCoordinator,
    reportError: (Throwable) -> Unit,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = mutableState.asStateFlow()
    private val errors = CoroutineExceptionHandler { _, error ->
        mutableState.update { it.copy(message = error.message ?: "Unable to update settings.") }
        reportError(error)
    }

    init {
        viewModelScope.launch(errors) {
            measurements.observeExports().collect { exports ->
                mutableState.update { it.copy(exports = exports) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch(errors) { refreshStatus() }
    }

    fun retry() {
        while (true) {
            val current = mutableState.value
            if (current.busy) return
            if (mutableState.compareAndSet(current, current.copy(busy = true))) break
        }
        viewModelScope.launch(errors) {
            try {
                val summary = exporter.retryPending()
                refreshStatus()
                val failure = summary.results.values.filterIsInstance<WeightWriteResult.Failed>().firstOrNull()
                if (failure != null) mutableState.update { it.copy(message = failure.message) }
            } catch (error: HealthStoreAccessException) {
                mutableState.update { it.copy(message = error.message ?: "Health store unavailable.") }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            mutableState.update { it.copy(hasPermission = true) }
            retry()
        } else {
            mutableState.update {
                it.copy(hasPermission = false, message = "Weight access was not granted. Measurements remain local.")
            }
        }
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private suspend fun refreshStatus() {
        try {
            val availability = healthStore.availability()
            val hasPermission = availability == HealthAvailability.AVAILABLE && healthStore.hasWritePermission()
            mutableState.update { it.copy(availability = availability, hasPermission = hasPermission) }
        } catch (error: HealthStoreAccessException) {
            mutableState.update { it.copy(hasPermission = false, message = error.message ?: "Health store unavailable.") }
        }
    }
}
