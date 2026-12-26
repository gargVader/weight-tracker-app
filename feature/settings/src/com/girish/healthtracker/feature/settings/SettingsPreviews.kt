package com.girish.healthtracker.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.ui.TrackerTheme

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SettingsPermissionPreview() {
    TrackerTheme {
        SettingsScreen(HealthAvailability.AVAILABLE, false, mapOf("preview" to ExportStatus.NEEDS_PERMISSION), false, {}, {}, {}, {})
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SettingsRetryingPreview() {
    TrackerTheme {
        SettingsScreen(
            HealthAvailability.AVAILABLE, true,
            mapOf("written" to ExportStatus.WRITTEN, "pending" to ExportStatus.RETRYABLE_FAILURE),
            true, {}, {}, {}, {},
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
