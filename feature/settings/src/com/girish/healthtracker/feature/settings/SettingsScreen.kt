package com.girish.healthtracker.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing

@Composable
fun SettingsScreen(
    availability: HealthAvailability?,
    hasPermission: Boolean,
    exports: Map<String, ExportStatus>,
    busy: Boolean,
    onEditProfile: () -> Unit,
    onAuthorize: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(TrackerSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
    ) {
        Button(onClick = onEditProfile) { Text("Edit profile") }
        StatusCard("Weight-only Health Connect", "Only finalized scale weight and its measurement time are written. No health data is read. Impedance, heart rate, profile, and body-composition estimates stay local.")
        val message = when (availability) {
            null -> "Checking Health Connect..."
            HealthAvailability.UNAVAILABLE -> "Health Connect is unavailable on this device. Local measurements still work."
            HealthAvailability.NEEDS_UPDATE -> "Install or update Health Connect to export weights."
            HealthAvailability.AVAILABLE -> if (hasPermission) "Weight-write permission granted." else "Weight-write permission is required."
        }
        StatusCard("Access", message)
        if (availability == HealthAvailability.AVAILABLE && !hasPermission) {
            Button(onClick = onAuthorize, enabled = !busy) { Text("Allow weight writes") }
        }
        if (availability != null && availability != HealthAvailability.UNAVAILABLE) {
            Button(onClick = onOpenHealthConnect) { Text("Open Health Connect") }
        }
        val written = exports.values.count { it == ExportStatus.WRITTEN }
        val pending = exports.size - written
        StatusCard("Weight exports", "$written written, $pending waiting for export.")
        Button(onClick = onRetry, enabled = !busy && pending > 0 && hasPermission) {
            Text(if (busy) "Retrying..." else "Retry pending weights")
        }
        Text("Retries happen once when this app enters the foreground, after granting access, or when you tap Retry. No background exports or cloud sync.")
    }
}
