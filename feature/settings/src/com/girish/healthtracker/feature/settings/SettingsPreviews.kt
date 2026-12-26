package com.girish.healthtracker.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.ui.TrackerTheme

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SettingsPermissionPreview() {
    TrackerTheme {
        SettingsScreen(
            HealthAvailability.AVAILABLE, false, mapOf("preview" to ExportStatus.NEEDS_PERMISSION),
            false, {}, {}, {}, {},
            profile = Profile(175, 1991, null, BodyCompositionSex.MALE, 0),
            onDarkThemeChange = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SettingsRetryingPreview() {
    TrackerTheme(darkTheme = true) {
        SettingsScreen(
            HealthAvailability.AVAILABLE, true,
            mapOf("written" to ExportStatus.WRITTEN, "pending" to ExportStatus.RETRYABLE_FAILURE),
            true, {}, {}, {}, {},
            darkTheme = true,
            onDarkThemeChange = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SettingsUnavailablePreview() {
    TrackerTheme {
        SettingsScreen(HealthAvailability.UNAVAILABLE, false, emptyMap(), false, {}, {}, {}, {})
    }
}
