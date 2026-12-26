package com.girish.healthtracker.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.MetricCard
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.decimal
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun HistoryScreen(measurements: List<Measurement>, exports: Map<String, ExportStatus>, selectedId: String?, onSelect: (String?) -> Unit) {
    val selected = measurements.firstOrNull { it.id == selectedId }
    LazyColumn(
        Modifier.padding(TrackerSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
    ) {
        if (selected != null) {
            item { TextButton(onClick = { onSelect(null) }) { Text("Back to history") } }
            item { StatusCard("Measurement", measurementTime(selected)) }
            item { MetricCard("Weight", "${decimal(selected.weightKg, 2)} kg") }
            item { StatusCard("Health Connect weight", exportMessage(exports[selected.id])) }
            item { MetricCard("Impedance", selected.impedanceOhms?.let { "${decimal(it)} ohms" } ?: "Not available") }
            selected.heartRateBpm?.let { item { MetricCard("Heart rate (local only)", "$it bpm") } }
            val composition = selected.composition
            val metrics = listOf(
                "BMI" to composition?.bmi,
                "Target weight (kg)" to composition?.targetWeightKg,
                "Obesity degree (%)" to composition?.obesityDegreePct,
                "Body fat (%)" to composition?.bodyFatPct,
                "Muscle (%)" to composition?.musclePct,
                "Skeletal muscle (%)" to composition?.skeletalMusclePct,
                "Subcutaneous fat (%)" to composition?.subcutaneousFatPct,
                "Visceral fat" to composition?.visceralFat,
                "Bone mass (kg)" to composition?.boneMassKg,
                "Water (%)" to composition?.waterPct,
                "Protein (%)" to composition?.proteinPct,
                "Lean mass (kg)" to composition?.leanMassKg,
            )
            items(metrics) { (label, value) -> MetricCard(label, value?.let { decimal(it) } ?: "Not available") }
            item { MetricCard("BMR (kcal)", composition?.bmrKcal?.toString() ?: "Not available") }
            item { MetricCard("Body age", composition?.bodyAge?.toString() ?: "Not available") }
            item { Text("Calculated values are estimates, not medical measurements. All metrics except weight stay local.") }
        } else if (measurements.isEmpty()) {
            item { StatusCard("No history yet", "Start scanning on the Scale tab and take a measurement.") }
        } else {
            items(measurements, key = { it.id }) { measurement ->
                Card(Modifier.clickable(onClickLabel = "Open measurement details") { onSelect(measurement.id) }) {
                    Column(Modifier.padding(TrackerSpacing.medium), verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                        Text("${decimal(measurement.weightKg, 2)} kg")
                        Text(measurementTime(measurement))
                        measurement.composition?.bodyFatPct?.let { Text("Estimated body fat: ${decimal(it)}%") }
                        Text(exportMessage(exports[measurement.id]))
                    }
                }
            }
        }
    }
}

private fun measurementTime(measurement: Measurement): String =
    Instant.fromEpochMilliseconds(measurement.measuredAtEpochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault()).toString().replace('T', ' ')

private fun exportMessage(status: ExportStatus?): String = when (status) {
    ExportStatus.WRITTEN -> "Weight written. No other metrics are sent."
    ExportStatus.NEEDS_PERMISSION -> "Weight permission needed. Grant access in Settings."
    ExportStatus.RETRYABLE_FAILURE -> "Weight export failed. Retry in Settings."
    ExportStatus.PENDING -> "Weight export pending."
    null -> "Export status unavailable."
}
