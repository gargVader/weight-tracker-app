package com.girish.healthtracker.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.ui.TrackerButton
import com.girish.healthtracker.ui.TrackerButtonStyle
import com.girish.healthtracker.ui.TrackerDivider
import com.girish.healthtracker.ui.TrackerPage
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.TrackerText
import com.girish.healthtracker.ui.TrackerTextRole

private val noThemeChange: (Boolean) -> Unit = {}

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
    profile: Profile? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    onDarkThemeChange: (Boolean) -> Unit = noThemeChange,
) {
    val written = exports.values.count { it == ExportStatus.WRITTEN }
    val pending = exports.size - written
    val connectionMessage = when (availability) {
        null -> "Checking Health Connect…"
        HealthAvailability.UNAVAILABLE -> "Not available on this phone. Local measurements still work."
        HealthAvailability.NEEDS_UPDATE -> "Install or update Health Connect to export weights."
        HealthAvailability.AVAILABLE -> if (hasPermission) {
            "Connected · Weight only"
        } else {
            "Connect Health Connect to save your weight."
        }
    }

    TrackerPage {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(TrackerSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TrackerSpacing.large),
        ) {
            TrackerText("Settings", TrackerTextRole.Headline)

            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                SectionLabel("Profile")
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onEditProfile)
                        .padding(vertical = TrackerSpacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
                        TrackerText("Edit profile", TrackerTextRole.Title)
                        TrackerText(
                            profile?.let { "${it.heightCm} cm · Born ${it.birthYear}" } ?: "Add your profile details",
                            TrackerTextRole.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TrackerText("›", TrackerTextRole.Headline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TrackerDivider()
            }

            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                SectionLabel("Health Connect")
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(TrackerSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small),
                ) {
                    TrackerText(connectionMessage, TrackerTextRole.Title)
                    TrackerText(
                        "Save your weight to Health Connect. No health data is read.",
                        TrackerTextRole.Label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (availability == HealthAvailability.AVAILABLE && !hasPermission) {
                        TrackerButton("Allow weight writes", onAuthorize, enabled = !busy)
                    }
                    if (availability != null && availability != HealthAvailability.UNAVAILABLE) {
                        TrackerButton("Open Health Connect", onOpenHealthConnect, style = TrackerButtonStyle.Secondary)
                    }
                }
                TrackerText("Weight exports", TrackerTextRole.Title)
                TrackerText(
                    "$written written, $pending waiting for export.",
                    TrackerTextRole.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TrackerButton(
                    text = if (busy) "Retrying..." else "Retry pending weights",
                    onClick = onRetry,
                    enabled = !busy && pending > 0 && hasPermission,
                    style = TrackerButtonStyle.Secondary,
                )
                TrackerText(
                    "Retries happen when the app enters the foreground, after granting access, or when you tap Retry. No background exports or cloud sync.",
                    TrackerTextRole.Label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TrackerDivider()
            }

            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                SectionLabel("App")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TrackerText("Dark theme", TrackerTextRole.Title, Modifier.weight(1f))
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = onDarkThemeChange,
                        enabled = onDarkThemeChange !== noThemeChange,
                        modifier = Modifier.semantics { contentDescription = "Dark theme" },
                    )
                }
                TrackerDivider()
                SettingsDetail(
                    "Privacy and estimates",
                    "Profile, impedance, heart rate and body-composition estimates stay local. Body-composition values are estimates, not medical measurements.",
                )
                TrackerDivider()
                SettingsDetail(
                    "Scale & permission states",
                    "Scale scanning needs nearby devices access, or location permission on Android 11 and earlier. Health Connect access is separate.",
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    TrackerText(text, TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SettingsDetail(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
        TrackerText(title, TrackerTextRole.Title)
        TrackerText(detail, TrackerTextRole.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
