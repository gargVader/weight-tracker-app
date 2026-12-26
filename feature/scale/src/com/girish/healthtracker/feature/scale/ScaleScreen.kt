package com.girish.healthtracker.feature.scale

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.TrackerButton
import com.girish.healthtracker.ui.TrackerButtonStyle
import com.girish.healthtracker.ui.TrackerPage
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.TrackerText
import com.girish.healthtracker.ui.TrackerTextRole
import com.girish.healthtracker.ui.decimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.cos
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun ScaleScreen(
    scanState: ScanState,
    session: ScaleSessionState,
    latest: Measurement?,
    onScan: () -> Unit,
    onStop: () -> Unit,
) {
    val displayTypography = MaterialTheme.typography.copy(
        displayLarge = MaterialTheme.typography.displayLarge.copy(
            fontSize = 96.sp,
            lineHeight = 100.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
    )

    MaterialTheme(typography = displayTypography) {
        ScaleScreenContent(scanState, session, latest, onScan, onStop)
    }
}

@Composable
private fun ScaleScreenContent(
    scanState: ScanState,
    session: ScaleSessionState,
    latest: Measurement?,
    onScan: () -> Unit,
    onStop: () -> Unit,
) {
    val liveWeight = session.liveWeightKg
    val displayedWeight = liveWeight ?: latest?.weightKg
    val isScanning = scanState == ScanState.Scanning
    val status = when (scanState) {
        ScanState.Idle -> "Ready"
        ScanState.Scanning -> "Searching"
        ScanState.PermissionRequired -> "Permission needed"
        ScanState.BluetoothDisabled -> "Bluetooth off"
        ScanState.LocationDisabled -> "Location off"
        ScanState.Unsupported -> "Unavailable"
        is ScanState.Failed -> "Connection issue"
    }
    val stateMessage = when (scanState) {
        ScanState.Idle -> null
        ScanState.Scanning -> null
        ScanState.PermissionRequired ->
            "Allow Nearby devices permission to connect to your scale. Android 11 and earlier use Location permission."
        ScanState.BluetoothDisabled ->
            "Turn on Bluetooth in your phone settings, then start weighing."
        ScanState.LocationDisabled ->
            "Turn on Location in settings to scan on this Android version."
        ScanState.Unsupported ->
            "Bluetooth LE isn't available on this device."
        is ScanState.Failed -> scanState.message
    }

    TrackerPage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = TrackerSpacing.large, vertical = TrackerSpacing.medium),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TrackerText(
                    formatDate(currentDateTime().date),
                    TrackerTextRole.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.small),
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isScanning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    )
                    TrackerText(
                        status,
                        TrackerTextRole.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TrackerText(
                        "Step onto your scale",
                        TrackerTextRole.Headline,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(TrackerSpacing.small))
                    ScaleGauge(displayedWeight)

                    if (displayedWeight != null) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            TrackerText(
                                decimal(displayedWeight, 1),
                                TrackerTextRole.Display,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            TrackerText(
                                "kg",
                                TrackerTextRole.Title,
                                modifier = Modifier.padding(start = TrackerSpacing.small, bottom = 14.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        val lastWeighed = latest?.let { formatLastWeighed(it) }
                        TrackerText(
                            lastWeighed ?: "Hold still for a moment",
                            TrackerTextRole.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        TrackerText(
                            "No readings yet",
                            TrackerTextRole.Headline,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                        TrackerText(
                            "Stand on your scale whenever you're ready.",
                            TrackerTextRole.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (session.waitingForImpedance) {
                        Spacer(Modifier.height(TrackerSpacing.small))
                        TrackerText(
                            "Hold still for a moment while we finish saving.",
                            TrackerTextRole.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (stateMessage != null) {
                        Spacer(Modifier.height(TrackerSpacing.large))
                        TrackerText(
                            stateMessage,
                            TrackerTextRole.Body,
                            modifier = Modifier.fillMaxWidth(),
                            color = if (scanState is ScanState.Failed) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(TrackerSpacing.medium))
            TrackerButton(
                text = if (isScanning) "Stop scanning" else "Start weighing",
                onClick = if (isScanning) onStop else onScan,
                modifier = Modifier.fillMaxWidth(),
                enabled = scanState != ScanState.Unsupported,
                style = if (isScanning) TrackerButtonStyle.Secondary else TrackerButtonStyle.Primary,
            )
            TrackerText(
                when {
                    isScanning -> "Keep this screen open while your scale is searching."
                    latest != null -> "Your latest reading is saved on this device."
                    else -> "No pairing needed. Keep the app open while weighing."
                },
                TrackerTextRole.Caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = TrackerSpacing.small),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ScaleGauge(weightKg: Double?) {
    val gaugeColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeTickColor = MaterialTheme.colorScheme.primary
    val minimumWeight = weightKg?.let { floor(it).toInt() - 4 }
    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .semantics { hideFromAccessibility() },
        ) {
            val centerX = size.width / 2
            val centerY = size.height * 1.02f
            val radiusX = size.width * .39f
            val radiusY = size.height * .78f
            val arcSize = Size(radiusX * 2, radiusY * 2)

            drawArc(
                color = gaugeColor,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(centerX - radiusX, centerY - radiusY),
                size = arcSize,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            repeat(21) { index ->
                val angle = (205.0 + index * 6.5) * (PI / 180.0)
                val cosAngle = cos(angle).toFloat()
                val sinAngle = sin(angle).toFloat()
                val isMajor = index % 5 == 0
                val innerScale = if (isMajor) 1.0f else .985f
                val outerScale = if (isMajor) 1.12f else 1.065f
                drawLine(
                    color = tickColor,
                    start = Offset(
                        centerX + radiusX * cosAngle * innerScale,
                        centerY + radiusY * sinAngle * innerScale,
                    ),
                    end = Offset(
                        centerX + radiusX * cosAngle * outerScale,
                        centerY + radiusY * sinAngle * outerScale,
                    ),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            weightKg?.let { value ->
                val minimum = minimumWeight ?: return@let
                val fraction = ((value - minimum) / 8.0).coerceIn(0.0, 1.0)
                val angle = (205.0 + 130.0 * fraction) * (PI / 180.0)
                val markerX = centerX + radiusX * 1.12f * cos(angle).toFloat()
                val markerY = centerY + radiusY * 1.12f * sin(angle).toFloat()
                val arrow = Path().apply {
                    moveTo(markerX - 5.dp.toPx(), markerY - 10.dp.toPx())
                    lineTo(markerX + 5.dp.toPx(), markerY - 10.dp.toPx())
                    lineTo(markerX, markerY)
                    close()
                }
                drawPath(arrow, activeTickColor)
            }
        }
        minimumWeight?.let { minimum ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (0..8).forEach { offset ->
                    TrackerText(
                        (minimum + offset).toString(),
                        TrackerTextRole.Caption,
                        color = tickColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun currentDateTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

private fun measurementDateTime(measurement: Measurement): LocalDateTime =
    Instant.fromEpochMilliseconds(measurement.measuredAtEpochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())

private fun formatDate(date: LocalDate): String =
    "${dayNames[date.dayOfWeek.ordinal]} ${date.day} ${monthNames[date.month.ordinal]}"

private fun formatLastWeighed(measurement: Measurement): String {
    val measuredAt = measurementDateTime(measurement)
    val date = if (measuredAt.date == currentDateTime().date) {
        "today"
    } else {
        "${measuredAt.day} ${monthNames[measuredAt.month.ordinal]}"
    }
    return "Last weighed $date, ${measuredAt.hour.toString().padStart(2, '0')}:${measuredAt.minute.toString().padStart(2, '0')}"
}

private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)
