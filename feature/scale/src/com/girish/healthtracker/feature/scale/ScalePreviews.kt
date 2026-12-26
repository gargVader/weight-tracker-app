package com.girish.healthtracker.feature.scale

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.bluetooth.ScanState
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.ui.TrackerTheme

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ScaleEmptyPreview() {
    TrackerTheme {
        ScaleScreen(ScanState.Idle, ScaleSessionState(), null, {}, {})
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ScaleAwaitingImpedancePreview() {
    TrackerTheme {
        ScaleScreen(
            ScanState.Scanning,
            ScaleSessionState(liveWeightKg = 70.25, waitingForImpedance = true),
            Measurement("preview", 1_700_000_000_000, 32_400, 70.0, 500.0, null, Composition(bmi = 24.2, bodyFatPct = 20.0)),
            {}, {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ScalePermissionPreview() {
    TrackerTheme {
        ScaleScreen(ScanState.PermissionRequired, ScaleSessionState(), null, {}, {})
    }
}
