package com.girish.healthtracker.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.TrackerTheme

private val previewMeasurement = Measurement(
    id = "preview",
    measuredAtEpochMs = 1_700_000_000_000,
    zoneOffsetSeconds = 32_400,
    weightKg = 70.25,
    impedanceOhms = 500.0,
    heartRateBpm = 72,
    composition = Composition(bmi = 24.3, bodyFatPct = 20.0, musclePct = 45.0, waterPct = 55.0, bmrKcal = 1_600),
)

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun HistoryEmptyPreview() {
    TrackerTheme {
        HistoryScreen(emptyList(), emptyMap(), null, {})
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun HistoryListPreview() {
    TrackerTheme {
        HistoryScreen(listOf(previewMeasurement), mapOf("preview" to ExportStatus.WRITTEN), null, {})
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun MeasurementDetailsPreview() {
    TrackerTheme {
        HistoryScreen(listOf(previewMeasurement), mapOf("preview" to ExportStatus.NEEDS_PERMISSION), "preview", {})
    }
}
