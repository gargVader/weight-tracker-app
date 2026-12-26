package com.girish.healthtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToLong

object TrackerSpacing {
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF246B50),
    secondary = Color(0xFF506458),
    tertiary = Color(0xFF356477),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF91D5AF),
    secondary = Color(0xFFB4CCBC),
    tertiary = Color(0xFF9DCDE0),
)

@Composable
fun TrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

@Composable
fun StatusCard(title: String, message: String, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(TrackerSpacing.medium), verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(TrackerSpacing.medium)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

fun decimal(value: Double, digits: Int = 1): String {
    require(value.isFinite())
    require(digits in 0..3)
    val factor = when (digits) { 0 -> 1L; 1 -> 10L; 2 -> 100L; else -> 1000L }
    val rounded = (value * factor).roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val magnitude = kotlin.math.abs(rounded)
    return if (digits == 0) "$sign$magnitude" else {
        "$sign${magnitude / factor}.${(magnitude % factor).toString().padStart(digits, '0')}"
    }
}
