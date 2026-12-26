package com.girish.healthtracker.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.TrackerTheme
import kotlin.time.Clock

private val previewMeasurement = Measurement(
    id = "preview",
    measuredAtEpochMs = Clock.System.now().toEpochMilliseconds(),
    zoneOffsetSeconds = 32_400,
    weightKg = 72.4,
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
        HistoryScreen(
            listOf(
                previewMeasurement,
                previewMeasurement.copy(id = "previous", measuredAtEpochMs = previewMeasurement.measuredAtEpochMs - 86_400_000, weightKg = 72.6),
                previewMeasurement.copy(id = "older", measuredAtEpochMs = previewMeasurement.measuredAtEpochMs - 172_800_000, weightKg = 72.8),
            ),
            mapOf("preview" to ExportStatus.WRITTEN),
            null,
            {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun MeasurementDetailsPreview() {
    TrackerTheme {
        HistoryScreen(listOf(previewMeasurement), mapOf("preview" to ExportStatus.NEEDS_PERMISSION), "preview", {})
    }
}
