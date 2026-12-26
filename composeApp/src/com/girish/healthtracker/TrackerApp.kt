package com.girish.healthtracker

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.feature.history.HistoryScreen
import com.girish.healthtracker.feature.profile.ProfileScreen
import com.girish.healthtracker.feature.scale.ScaleScreen
import com.girish.healthtracker.feature.scale.ScaleSessionState
import com.girish.healthtracker.feature.settings.SettingsScreen
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerTheme
import com.girish.sdk.cm3hm.BodyComposition

data class LocalState(
    val profile: Profile? = null,
    val measurements: List<Measurement> = emptyList(),
    val exports: Map<String, ExportStatus> = emptyMap(),
    val loaded: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerApp(
    local: LocalState,
    scanState: ScanState,
    session: ScaleSessionState,
    healthAvailability: HealthAvailability?,
    healthPermission: Boolean,
    busy: Boolean,
    message: String?,
    onDismissMessage: () -> Unit,
    onSaveProfile: (Profile) -> Unit,
    onScan: () -> Unit,
    onStop: () -> Unit,
    onAuthorize: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onRetry: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf("Scale") }
    var editProfile by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(local.profile?.updatedAtEpochMs) { editProfile = false }
    TrackerTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Weight Tracker") }) },
            bottomBar = {
                if (local.profile != null && !editProfile) {
                    NavigationBar {
                        listOf("Scale", "History", "Settings").forEach { destination ->
                            NavigationBarItem(
                                selected = tab == destination,
                                onClick = { tab = destination; selectedId = null },
                                icon = { Text(destination.take(1)) },
                                label = { Text(destination) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                message?.let {
                    StatusCard("Status", it)
                    TextButton(onClick = onDismissMessage) { Text("Dismiss") }
                }
                if (!local.loaded) {
                    StatusCard("Loading", "Opening your local profile and measurement history.")
                } else if (local.profile == null || editProfile) {
                    ProfileScreen(
                        local.profile, busy,
                        onSave = onSaveProfile,
                        onCancel = { editProfile = false },
                    )
                } else when (tab) {
                    "Scale" -> ScaleScreen(scanState, session, local.measurements.firstOrNull(), onScan, onStop)
                    "History" -> HistoryScreen(local.measurements, local.exports, selectedId) { selectedId = it }
                    else -> SettingsScreen(
                        healthAvailability, healthPermission, local.exports, busy,
                        onEditProfile = { onStop(); editProfile = true },
                        onAuthorize, onOpenHealthConnect, onRetry,
                    )
                }
            }
        }
    }
}

fun BodyComposition.toDomain(): Composition = Composition(
    bmi = bmi,
    targetWeightKg = targetWeightKg,
    obesityDegreePct = obesityDegreePct,
    bodyFatPct = bodyFatPct,
    musclePct = musclePct,
    skeletalMusclePct = skeletalMusclePct,
    subcutaneousFatPct = subcutaneousFatPct,
    visceralFat = visceralFat,
    boneMassKg = boneMassKg,
    waterPct = waterPct,
    proteinPct = proteinPct,
    leanMassKg = leanMassKg,
    bmrKcal = bmrKcal,
    bodyAge = bodyAge,
)
