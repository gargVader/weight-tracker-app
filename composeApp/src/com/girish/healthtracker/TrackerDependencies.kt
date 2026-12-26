package com.girish.healthtracker

import androidx.compose.runtime.Composable
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.ProfileRepository
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.domain.WeightHealthStore
import com.girish.healthtracker.feature.history.HistoryViewModel
import com.girish.healthtracker.feature.profile.ProfileViewModel
import com.girish.healthtracker.feature.scale.ScaleViewModel
import com.girish.healthtracker.feature.settings.SettingsViewModel
import com.girish.sdk.cm3hm.BodyComposition
import com.girish.sdk.cm3hm.ScaleReading
import kotlinx.coroutines.sync.Mutex

class TrackerDependencies(
    val profiles: ProfileRepository,
    val measurements: MeasurementRepository,
    val scanner: ScaleScanner,
    val healthStore: WeightHealthStore,
    val exporter: WeightExportCoordinator,
    val localWrites: Mutex,
    val createMeasurement: (ScaleReading, BodyComposition) -> Measurement,
    val reportError: (Throwable) -> Unit,
)

class TrackerViewModels(
    val app: AppViewModel,
    val profile: ProfileViewModel,
    val scale: ScaleViewModel,
    val history: HistoryViewModel,
    val settings: SettingsViewModel,
)

@Composable
fun trackerViewModels(dependencies: TrackerDependencies): TrackerViewModels = with(dependencies) {
    TrackerViewModels(
        app = viewModel(key = "app") { AppViewModel(profiles, exporter, reportError) },
        profile = viewModel(key = "profile") {
            ProfileViewModel(profiles, measurements, localWrites, createSavedStateHandle(), BodyComposition::toDomain, reportError)
        },
        scale = viewModel(key = "scale") {
            ScaleViewModel(scanner, profiles, measurements, exporter, localWrites, createMeasurement, reportError)
        },
        history = viewModel(key = "history") { HistoryViewModel(measurements, createSavedStateHandle(), reportError) },
        settings = viewModel(key = "settings") { SettingsViewModel(measurements, healthStore, exporter, reportError) },
    )
}
