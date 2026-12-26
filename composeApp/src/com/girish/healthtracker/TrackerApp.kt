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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.feature.history.HistoryScreen
import com.girish.healthtracker.feature.profile.ProfileScreen
import com.girish.healthtracker.feature.scale.ScaleScreen
import com.girish.healthtracker.feature.settings.SettingsScreen
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerApp(
    models: TrackerViewModels,
    onScan: () -> Unit,
    onAuthorize: () -> Unit,
    onOpenHealthConnect: (HealthAvailability?) -> Unit,
) {
    val app by models.app.uiState.collectAsStateWithLifecycle()
    val profile by models.profile.uiState.collectAsStateWithLifecycle()
    val scale by models.scale.uiState.collectAsStateWithLifecycle()
    val history by models.history.uiState.collectAsStateWithLifecycle()
    val settings by models.settings.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("Scale") }
    var editProfile by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(profile.saved) {
        if (profile.saved) {
            editProfile = false
            models.profile.consumeSaved()
        }
    }
    TrackerTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Weight Tracker") }) },
            bottomBar = {
                if (app.profile != null && !editProfile) {
                    NavigationBar {
                        listOf("Scale", "History", "Settings").forEach { destination ->
                            NavigationBarItem(
                                selected = tab == destination,
                                onClick = { tab = destination; models.history.select(null) },
                                icon = { Text(destination.take(1)) },
                                label = { Text(destination) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                listOf(
                    app.message to models.app::dismissMessage,
                    profile.message to models.profile::dismissMessage,
                    scale.message to models.scale::dismissMessage,
                    history.message to models.history::dismissMessage,
                    settings.message to models.settings::dismissMessage,
                ).forEach { (message, dismiss) ->
                    message?.let {
                        StatusCard("Status", it)
                        TextButton(onClick = dismiss) { Text("Dismiss") }
                    }
                }
                if (!app.loaded || !profile.loaded) {
                    StatusCard("Loading", "Opening your local profile and measurement history.")
                } else if (app.profile == null || editProfile) {
                    ProfileScreen(
                        profile,
                        onHeightChange = models.profile::updateHeight,
                        onBirthYearChange = models.profile::updateBirthYear,
                        onBirthMonthChange = models.profile::updateBirthMonth,
                        onSexChange = models.profile::updateSex,
                        onSave = models.profile::save,
                        onCancel = { models.profile.beginEditing(); editProfile = false },
                    )
                } else when (tab) {
                    "Scale" -> ScaleScreen(scale.scanState, scale.session, scale.latest, onScan, models.scale::stopScanning)
                    "History" -> if (history.loaded) {
                        HistoryScreen(history.measurements, history.exports, history.selectedId, models.history::select)
                    } else StatusCard("Loading", "Opening your measurement history.")
                    else -> SettingsScreen(
                        settings.availability, settings.hasPermission, settings.exports, settings.busy,
                        onEditProfile = {
                            models.scale.stopScanning()
                            models.profile.beginEditing()
                            editProfile = true
                        },
                        onAuthorize = onAuthorize,
                        onOpenHealthConnect = { onOpenHealthConnect(settings.availability) },
                        onRetry = models.settings::retry,
                    )
                }
            }
        }
    }
}
