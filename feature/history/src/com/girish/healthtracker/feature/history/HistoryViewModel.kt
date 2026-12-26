package com.girish.healthtracker.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val measurements: List<Measurement> = emptyList(),
    val exports: Map<String, ExportStatus> = emptyMap(),
    val selectedId: String? = null,
    val loaded: Boolean = false,
    val message: String? = null,
)

class HistoryViewModel(
    measurements: MeasurementRepository,
    private val savedState: SavedStateHandle,
    reportError: (Throwable) -> Unit,
) : ViewModel() {
    private val selectedId = savedState.getStateFlow<String?>(SELECTED_ID, null)
    private val mutableState = MutableStateFlow(HistoryUiState(selectedId = selectedId.value))
    val uiState: StateFlow<HistoryUiState> = mutableState.asStateFlow()
    private val errors = CoroutineExceptionHandler { _, error ->
        mutableState.update { it.copy(message = error.message ?: "Unable to load history.") }
        reportError(error)
    }

    init {
        viewModelScope.launch(errors) {
            combine(measurements.observeAll(), measurements.observeExports(), selectedId) { all, exports, selected ->
                Triple(all, exports, selected)
            }.collect { (all, exports, selected) ->
                mutableState.update {
                    it.copy(measurements = all, exports = exports, selectedId = selected, loaded = true)
                }
            }
        }
    }

    fun select(id: String?) {
        savedState[SELECTED_ID] = id
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private companion object {
        const val SELECTED_ID = "selectedId"
    }
}
