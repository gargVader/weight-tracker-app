package com.girish.healthtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Preview
@Composable
private fun MeasurementComponentsPreview() {
    TrackerTheme {
        Column(
            Modifier.padding(TrackerSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
        ) {
            MetricCard("Latest weight", "70.25 kg")
            StatusCard("Weight-only Health Connect", "Weight written. All other metrics remain local.")
            StatusCard("Permission needed", "Allow Bluetooth access to receive measurements.")
        }
    }
}
