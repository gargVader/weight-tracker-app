package com.girish.healthtracker

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.girish.healthtracker.data.createDatabase
import com.girish.healthtracker.data.RoomMeasurementRepository
import com.girish.healthtracker.data.RoomProfileRepository
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.SaveMeasurement
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightWriteResult
import com.girish.healthtracker.domain.validationErrors
import com.girish.healthtracker.feature.profile.recalculateMeasurements
import com.girish.healthtracker.feature.scale.ScaleSession
import com.girish.healthtracker.platform.AndroidScaleScanner
import com.girish.healthtracker.platform.AndroidWeightHealthStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val local = MutableStateFlow(LocalState())
    private val message = MutableStateFlow<String?>(null)
    private val busy = MutableStateFlow(false)
    private val availability = MutableStateFlow<HealthAvailability?>(null)
    private val permission = MutableStateFlow(false)
    private val errorHandler = CoroutineExceptionHandler { _, error ->
        Log.e("WeightTracker", "App operation failed", error)
        message.value = error.message ?: "The operation failed. Your saved measurements are preserved."
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + errorHandler)
    private lateinit var scanner: AndroidScaleScanner
    private lateinit var healthStore: AndroidWeightHealthStore
    private lateinit var exporter: WeightExportCoordinator
    private lateinit var profiles: RoomProfileRepository
    private lateinit var measurements: RoomMeasurementRepository
    private val localWrites = Mutex()
    private var scanRequested = false
    private var permissionDenied = false
    private val database by lazy { createDatabase(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        scanner = AndroidScaleScanner(this)
        healthStore = AndroidWeightHealthStore(this)
        profiles = RoomProfileRepository(database)
        measurements = RoomMeasurementRepository(database)
        exporter = WeightExportCoordinator(measurements, healthStore)
        val save = SaveMeasurement(measurements, exporter)
        val session = ScaleSession(scanner, { local.value.profile }, onCompleted = { reading, calculated ->
            val instant = Instant.ofEpochMilli(reading.measuredAtEpochMs)
            val measurement = Measurement(
                id = UUID.randomUUID().toString(),
                measuredAtEpochMs = reading.measuredAtEpochMs,
                zoneOffsetSeconds = ZoneId.systemDefault().rules.getOffset(instant).totalSeconds,
                weightKg = reading.weightKg,
                impedanceOhms = reading.impedanceOhms,
                heartRateBpm = reading.heartRateBpm,
                composition = calculated.toDomain(),
            )
            localWrites.withLock { showExportResult(save.save(measurement)) }
        })
        scope.launch {
            combine(profiles.observe(), measurements.observeAll(), measurements.observeExports()) { profile, history, exports ->
                LocalState(profile, history, exports, loaded = true)
            }.collect { local.value = it }
        }
        scope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { session.run() }
                launch { refreshAndRetry() }
                if (scanRequested && local.value.profile != null) scanner.start()
                try {
                    awaitCancellation()
                } finally {
                    scanner.stop()
                    session.pause()
                }
            }
        }
        setContent {
            val state by local.collectAsStateWithLifecycle()
            val scanState by scanner.state.collectAsStateWithLifecycle()
            val sessionState by session.state.collectAsStateWithLifecycle()
            val healthAvailability by availability.collectAsStateWithLifecycle()
            val hasPermission by permission.collectAsStateWithLifecycle()
            val working by busy.collectAsStateWithLifecycle()
            val statusMessage by message.collectAsStateWithLifecycle()
            val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
                if (AndroidScaleScanner.requiredPermissions().all { result[it] == true }) {
                    permissionDenied = false
                    scanRequested = true
                    scanner.start()
                } else {
                    permissionDenied = true
                    message.value = "Bluetooth access was denied. Allow it in Android app settings, then tap Scan."
                }
            }
            val healthLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
                if (granted.containsAll(AndroidWeightHealthStore.weightPermissions)) {
                    scope.launch { refreshAndRetry() }
                } else {
                    permission.value = false
                    message.value = "Weight access was not granted. Measurements remain local."
                }
            }
            TrackerApp(
                state, scanState, sessionState, healthAvailability, hasPermission, working, statusMessage,
                onDismissMessage = { message.value = null },
                onSaveProfile = ::saveProfile,
                onScan = {
                    if (AndroidScaleScanner.requiredPermissions().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                        permissionDenied = false
                        scanRequested = true
                        scanner.start()
                    } else if (permissionDenied) {
                        startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                    } else {
                        bluetoothLauncher.launch(AndroidScaleScanner.requiredPermissions())
                    }
                },
                onStop = { scanRequested = false; scanner.stop(); session.pause() },
                onAuthorize = { healthLauncher.launch(AndroidWeightHealthStore.weightPermissions) },
                onOpenHealthConnect = {
                    if (healthAvailability == HealthAvailability.NEEDS_UPDATE) {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")))
                    } else {
                        startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
                    }
                },
                onRetry = { scope.launch { refreshAndRetry() } },
            )
        }
    }

    private fun saveProfile(profile: Profile) {
        scope.launch {
            busy.value = true
            try {
                val date = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                require(profile.validationErrors(date).isEmpty()) { "Profile values are invalid." }
                localWrites.withLock {
                    val recalculated = recalculateMeasurements(profile, measurements.observeAll().first())
                        .map { (measurement, calculated) -> measurement.copy(composition = calculated.toDomain()) }
                    profiles.saveWithRecalculatedMeasurements(profile, recalculated)
                }
                message.value = "Profile saved. Local body-composition estimates recalculated."
            } finally {
                busy.value = false
            }
        }
    }

    private suspend fun refreshAndRetry() {
        if (busy.value) return
        busy.value = true
        try {
            val results = exporter.retryPending().results.values
            results.filterIsInstance<WeightWriteResult.Failed>().firstOrNull()?.let { message.value = it.message }
            availability.value = healthStore.availability()
            permission.value = healthStore.hasWritePermission()
        } finally {
            busy.value = false
        }
    }

    private fun showExportResult(result: WeightWriteResult) {
        message.value = when (result) {
            WeightWriteResult.Written -> "Measurement saved. Weight written to Health Connect."
            WeightWriteResult.NeedsPermission -> "Measurement saved locally. Allow weight writes in Settings to export."
            is WeightWriteResult.Failed -> "Measurement saved locally. ${result.message}"
        }
    }

    override fun onDestroy() {
        scope.cancel()
        scanner.stop()
        database.close()
        super.onDestroy()
    }
}
