package com.girish.healthtracker

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.girish.healthtracker.ui.TrackerBottomNavigation
import com.girish.healthtracker.ui.TrackerTheme

private data class AppFeedbackMessage(
    val source: String,
    val text: String,
    val dismiss: () -> Unit,
)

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
    var tab by rememberSaveable { mutableStateOf("Weigh") }
    var editProfile by rememberSaveable { mutableStateOf(false) }
    val systemDarkTheme = isSystemInDarkTheme()
    var darkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackMessage = listOfNotNull(
        app.message?.let { AppFeedbackMessage("app", it, models.app::dismissMessage) },
        profile.message?.let { AppFeedbackMessage("profile", it, models.profile::dismissMessage) },
        scale.message?.let { AppFeedbackMessage("scale", it, models.scale::dismissMessage) },
        history.message?.let { AppFeedbackMessage("history", it, models.history::dismissMessage) },
        settings.message?.let { AppFeedbackMessage("settings", it, models.settings::dismissMessage) },
    ).firstOrNull()

    LaunchedEffect(feedbackMessage?.source, feedbackMessage?.text) {
        feedbackMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message.text,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            message.dismiss()
        }
    }

    LaunchedEffect(profile.saved) {
        if (profile.saved) {
            editProfile = false
            models.profile.consumeSaved()
        }
    }
    TrackerTheme(darkTheme = darkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (app.profile != null && !editProfile && !(tab == "History" && history.selectedId != null)) {
                    TrackerBottomNavigation(
                        selectedDestination = tab,
                        onDestinationSelected = { destination ->
                            tab = destination
                            if (destination == "History") models.history.select(null)
                        },
                    )
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.weight(1f).fillMaxSize()) {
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
                        "Weigh" -> ScaleScreen(scale.scanState, scale.session, scale.latest, onScan, models.scale::stopScanning)
                        "History" -> if (history.loaded) {
                            HistoryScreen(history.measurements, history.exports, history.selectedId, models.history::select)
                        } else StatusCard("Loading", "Opening your measurement history.")
                        else -> SettingsScreen(
                            profile = app.profile,
                            availability = settings.availability,
                            hasPermission = settings.hasPermission,
                            exports = settings.exports,
                            busy = settings.busy,
                            darkTheme = darkTheme,
                            onDarkThemeChange = { darkTheme = it },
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
}
