package com.girish.healthtracker.feature.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.TrackerButton
import com.girish.healthtracker.ui.TrackerButtonStyle
import com.girish.healthtracker.ui.TrackerDivider
import com.girish.healthtracker.ui.TrackerPage
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.TrackerText
import com.girish.healthtracker.ui.TrackerTextRole
import com.girish.healthtracker.ui.decimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun HistoryScreen(measurements: List<Measurement>, exports: Map<String, ExportStatus>, selectedId: String?, onSelect: (String?) -> Unit) {
    val selected = measurements.firstOrNull { it.id == selectedId }
    TrackerPage {
        if (selected == null) {
            HistoryList(measurements, exports, onSelect)
        } else {
            MeasurementDetails(selected, exports[selected.id], onSelect)
        }
    }
}

@Composable
private fun HistoryList(measurements: List<Measurement>, exports: Map<String, ExportStatus>, onSelect: (String?) -> Unit) {
    val sorted = measurements.sortedByDescending { it.measuredAtEpochMs }
    val now = Clock.System.now().toEpochMilliseconds()
    val recent = sorted.filter { it.measuredAtEpochMs <= now && it.measuredAtEpochMs >= now - 21L * 24 * 60 * 60 * 1000 }
        .sortedBy { it.measuredAtEpochMs }
    val groups = sorted.groupBy { measurementDateTime(it).date }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TrackerSpacing.large),
    ) {
        item {
            TrackerText("History", TrackerTextRole.Headline, modifier = Modifier.padding(top = TrackerSpacing.large, bottom = TrackerSpacing.large))
        }
        if (measurements.isEmpty()) {
            item {
                TrackerText("No history yet. Start scanning on the Scale tab and take a measurement.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            item {
                Column(Modifier.padding(bottom = TrackerSpacing.large), verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                    if (recent.size >= 2 && recent.first().measuredAtEpochMs != recent.last().measuredAtEpochMs) {
                        WeightTrend(recent)
                    }
                    TrackerText("Last 3 weeks", TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { TrackerText("All measurements", TrackerTextRole.Title, modifier = Modifier.padding(bottom = TrackerSpacing.small).semantics { heading() }) }
            groups.forEach { (date, entries) ->
                item(key = "date-$date") {
                    TrackerText(formatDate(date), TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = TrackerSpacing.medium, bottom = TrackerSpacing.small).semantics { heading() })
                }
                items(entries, key = { it.id }) { measurement ->
                    Column {
                        Row(
                            Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                .clickable(role = Role.Button, onClickLabel = "Open measurement details") { onSelect(measurement.id) }
                                .padding(vertical = TrackerSpacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
                                TrackerText("${weight(measurement.weightKg)} kg", TrackerTextRole.Title)
                                TrackerText(formatTime(measurementDateTime(measurement)), TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TrackerText(exportMessage(exports[measurement.id]), TrackerTextRole.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TrackerText("›", TrackerTextRole.Title, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TrackerDivider()
                    }
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.height(TrackerSpacing.large)) }
    }
}

@Composable
private fun WeightTrend(measurements: List<Measurement>) {
    val color = MaterialTheme.colorScheme.primary
    val first = measurements.first().measuredAtEpochMs
    val duration = (measurements.last().measuredAtEpochMs - first).toDouble()
    val low = measurements.minOf { it.weightKg }
    val high = measurements.maxOf { it.weightKg }
    Canvas(
        Modifier.fillMaxWidth().height(48.dp).semantics {
            contentDescription = "Weight trend for ${measurements.size} measurements over the last 3 weeks"
        },
    ) {
        val inset = 4.dp.toPx()
        fun point(measurement: Measurement): Offset {
            val x = inset + ((measurement.measuredAtEpochMs - first) / duration).toFloat() * (size.width - 2 * inset)
            val fraction = if (high == low) .5f else ((measurement.weightKg - low) / (high - low)).toFloat()
            return Offset(x, size.height - inset - fraction * (size.height - 2 * inset))
        }
        measurements.zipWithNext().forEach { (start, end) ->
            drawLine(color, point(start), point(end), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        measurements.forEach { drawCircle(color, radius = 3.dp.toPx(), center = point(it)) }
    }
}

@Composable
private fun MeasurementDetails(measurement: Measurement, export: ExportStatus?, onSelect: (String?) -> Unit) {
    var expanded by rememberSaveable(measurement.id) { mutableStateOf(false) }
    val composition = measurement.composition
    val additional = listOf(
        "Target weight" to composition?.targetWeightKg?.let { "${decimal(it)} kg" },
        "Obesity degree" to composition?.obesityDegreePct?.let { "${decimal(it)}%" },
        "Skeletal muscle" to composition?.skeletalMusclePct?.let { "${decimal(it)}%" },
        "Subcutaneous fat" to composition?.subcutaneousFatPct?.let { "${decimal(it)}%" },
        "Visceral fat" to composition?.visceralFat?.let { decimal(it) },
        "Bone mass" to composition?.boneMassKg?.let { "${decimal(it)} kg" },
        "Protein" to composition?.proteinPct?.let { "${decimal(it)}%" },
        "Lean mass" to composition?.leanMassKg?.let { "${decimal(it)} kg" },
        "BMR" to composition?.bmrKcal?.let { "$it kcal" },
        "Body age" to composition?.bodyAge?.toString(),
        "Impedance" to measurement.impedanceOhms?.let { "${decimal(it)} ohms" },
        "Heart rate (local only)" to measurement.heartRateBpm?.let { "$it bpm" },
    )
    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TrackerSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.large),
    ) {
        item {
            TrackerButton("Back to history", onClick = { onSelect(null) }, modifier = Modifier.padding(top = TrackerSpacing.medium), style = TrackerButtonStyle.Secondary)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                TrackerText("Measurement details", TrackerTextRole.Headline)
                TrackerText("${formatDate(measurementDateTime(measurement).date)} · ${formatTime(measurementDateTime(measurement))}", TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.Bottom) {
                    TrackerText(weight(measurement.weightKg), TrackerTextRole.Display)
                    TrackerText("kg", TrackerTextRole.Title, modifier = Modifier.padding(start = TrackerSpacing.small, bottom = TrackerSpacing.medium))
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.large)) {
                Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                    DetailMetric("Body fat", composition?.bodyFatPct?.let { "${decimal(it)}%" }, Modifier.weight(1f))
                    DetailMetric("Muscle", composition?.musclePct?.let { "${decimal(it)}%" }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                    DetailMetric("Water", composition?.waterPct?.let { "${decimal(it)}%" }, Modifier.weight(1f))
                    DetailMetric("BMI", composition?.bmi?.let { decimal(it) }, Modifier.weight(1f))
                }
            }
        }
        item {
            Column {
                TrackerDivider()
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        .clickable(role = Role.Button, onClickLabel = if (expanded) "Hide more estimates" else "Show more estimates") { expanded = !expanded }
                        .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackerText("More estimates", TrackerTextRole.Title, modifier = Modifier.weight(1f))
                    TrackerText(if (expanded) "−" else "+", TrackerTextRole.Title)
                }
                TrackerDivider()
            }
        }
        if (expanded) {
            items(additional) { (label, value) ->
                DetailMetric(label, value)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                TrackerText("Health Connect weight", TrackerTextRole.Title)
                TrackerText(exportMessage(export), TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TrackerText("Body-composition values are estimates, not medical measurements.", TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TrackerText("All metrics except weight stay local.", TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.height(TrackerSpacing.large)) }
    }
}

@Composable
private fun DetailMetric(label: String, value: String?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
        TrackerText(label, TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TrackerText(value ?: "Not available", TrackerTextRole.Title)
    }
}

private fun measurementDateTime(measurement: Measurement): LocalDateTime =
    Instant.fromEpochMilliseconds(measurement.measuredAtEpochMs).toLocalDateTime(TimeZone.currentSystemDefault())

private fun formatDate(date: LocalDate): String {
    val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    return "${months[date.month.ordinal]} ${date.day}, ${date.year}"
}

private fun formatTime(dateTime: LocalDateTime): String =
    "${dateTime.hour.toString().padStart(2, '0')}:${dateTime.minute.toString().padStart(2, '0')}"

private fun weight(value: Double): String = decimal(value, 2).removeSuffix("0").removeSuffix(".")

private fun exportMessage(status: ExportStatus?): String = when (status) {
    ExportStatus.WRITTEN -> "Weight written. No other metrics are sent."
    ExportStatus.NEEDS_PERMISSION -> "Weight permission needed. Grant access in Settings."
    ExportStatus.RETRYABLE_FAILURE -> "Weight export failed. Retry in Settings."
    ExportStatus.PENDING -> "Weight export pending."
    null -> "Export status unavailable."
}
