package com.girish.healthtracker.feature.scale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import com.girish.healthtracker.domain.SaveMeasurement
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightWriteResult
import com.girish.sdk.cm3hm.BodyComposition
import com.girish.sdk.cm3hm.ScaleReading
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ScaleUiState(
    val scanState: ScanState = ScanState.Idle,
    val session: ScaleSessionState = ScaleSessionState(),
    val latest: Measurement? = null,
    val message: String? = null,
)

class ScaleViewModel(
    private val scanner: ScaleScanner,
    profiles: ProfileRepository,
    measurements: MeasurementRepository,
    exporter: WeightExportCoordinator,
    localWrites: Mutex,
    createMeasurement: (ScaleReading, BodyComposition) -> Measurement,
    reportError: (Throwable) -> Unit,
    elapsedMs: () -> Long = monotonicClock(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(ScaleUiState())
    val uiState = mutableState.asStateFlow()
    private var profile: Profile? = null
    private var foreground = false
    private var scanRequested = false
    private var sessionJob: Job? = null
    var permissionDenied: Boolean = false
        private set
    private val errors = CoroutineExceptionHandler { _, error ->
        reportError(error)
        scanner.stop()
        session.pause()
        mutableState.update { it.copy(message = error.message ?: "Scale processing failed. Tap Scan to retry.") }
    }
    private val save = SaveMeasurement(measurements, exporter)
    private val session = ScaleSession(scanner, { profile }, { reading, composition ->
        val result = localWrites.withLock { save.save(createMeasurement(reading, composition)) }
        mutableState.update { it.copy(message = when (result) {
            WeightWriteResult.Written -> "Measurement saved. Weight written to Health Connect."
            WeightWriteResult.NeedsPermission -> "Measurement saved locally. Allow weight writes in Settings to export."
            is WeightWriteResult.Failed -> "Measurement saved locally. ${result.message}"
        }) }
    }, elapsedMs)

    init {
        viewModelScope.launch(errors) {
            combine(profiles.observe(), measurements.observeAll(), scanner.state, session.state) { currentProfile, history, scan, reading ->
                profile = currentProfile
                Triple(history.firstOrNull(), scan, reading)
            }.collect { (latest, scan, reading) ->
                mutableState.update { it.copy(latest = latest, scanState = scan, session = reading) }
            }
        }
    }

    fun onForeground() {
        if (foreground) return
        foreground = true
        ensureSession()
        if (scanRequested && profile != null) scanner.start()
    }

    fun onBackground() {
        foreground = false
        scanner.stop()
        session.pause()
        sessionJob?.cancel()
        sessionJob = null
    }

    fun startScanning() {
        if (profile == null) {
            mutableState.update { it.copy(message = "Set up a profile before scanning.") }
            return
        }
        permissionDenied = false
        scanRequested = true
        if (foreground) {
            ensureSession()
            scanner.start()
        }
    }

    fun stopScanning() {
        scanRequested = false
        scanner.stop()
        session.pause()
    }

    fun onPermissionResult(granted: Boolean) {
        permissionDenied = !granted
        if (granted) startScanning()
        else mutableState.update {
            it.copy(message = "Bluetooth access was denied. Allow it in Android app settings, then tap Scan.")
        }
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private fun ensureSession() {
        if (sessionJob?.isActive != true) {
            sessionJob = viewModelScope.launch(errors) { session.run() }
        }
    }

    override fun onCleared() {
        onBackground()
        super.onCleared()
    }
}
