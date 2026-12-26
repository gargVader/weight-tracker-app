package com.girish.healthtracker.feature.scale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.MetricCard
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.decimal

@Composable
fun ScaleScreen(
    scanState: ScanState,
    session: ScaleSessionState,
    latest: Measurement?,
    onScan: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(TrackerSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
    ) {
        val status = when (scanState) {
            ScanState.Idle -> "Scan while this app is visible. Nearby devices access is needed to receive scale broadcasts; Android 11 and earlier require Location permission instead. No pairing is required."
            ScanState.Scanning -> "Listening for CM3-HM broadcasts. Step onto the scale."
            ScanState.PermissionRequired -> "Bluetooth permission is needed. On Android 11 or earlier, allow location access for scanning."
            ScanState.BluetoothDisabled -> "Enable Bluetooth in your phone settings, then tap Start weighing."
            ScanState.LocationDisabled -> "Enable Location in your phone settings for Bluetooth scanning on this Android version."
            ScanState.Unsupported -> "This device does not support Bluetooth LE."
            is ScanState.Failed -> scanState.message
        }
        StatusCard("Scale", status)
        if (scanState == ScanState.Scanning) {
            Button(onClick = onStop) { Text("Stop scanning") }
        } else {
            Button(onClick = onScan, enabled = scanState != ScanState.Unsupported) { Text("Start weighing") }
        }
        session.liveWeightKg?.let { MetricCard("Live weight", "${decimal(it, 2)} kg") }
        if (session.waitingForImpedance) {
            StatusCard("Stable weight received", "Waiting up to five seconds for impedance. Weight will be saved even if impedance is unavailable.")
        }
        if (latest == null) {
            StatusCard("No measurements yet", "Your completed readings will appear here and in History.")
        } else {
            MetricCard("Latest weight", "${decimal(latest.weightKg, 2)} kg")
            latest.composition?.bmi?.let { MetricCard("BMI", decimal(it)) }
            latest.composition?.bodyFatPct?.let { MetricCard("Estimated body fat", "${decimal(it)}%") }
        }
        Text("Body-composition values are estimates, not medical measurements. Only finalized weight is sent to Health Connect.")
    }
}
