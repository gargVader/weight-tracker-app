package com.girish.healthtracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightWriteResult
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val profile: Profile? = null,
    val loaded: Boolean = false,
    val message: String? = null,
)

class AppViewModel(
    profiles: ProfileRepository,
    private val exporter: WeightExportCoordinator,
    reportError: (Throwable) -> Unit,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppUiState())
    val uiState = mutableState.asStateFlow()
    private var foreground = false
    private var retryJob: Job? = null
    private val errors = CoroutineExceptionHandler { _, error ->
        reportError(error)
        mutableState.update { it.copy(message = error.message ?: "The operation failed. Your saved measurements are preserved.") }
    }

    init {
        viewModelScope.launch(errors) {
            profiles.observe().collect { profile ->
                mutableState.update { it.copy(profile = profile, loaded = true) }
            }
        }
    }

    fun onForeground() {
        if (foreground) return
        foreground = true
        if (retryJob?.isActive == true) return
        retryJob = viewModelScope.launch(errors) {
            val failure = exporter.retryPending().results.values.filterIsInstance<WeightWriteResult.Failed>().firstOrNull()
            if (failure != null) mutableState.update { it.copy(message = failure.message) }
        }
    }

    fun onBackground() {
        foreground = false
        retryJob?.cancel()
        retryJob = null
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }
}
