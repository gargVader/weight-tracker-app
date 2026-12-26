package com.girish.healthtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.TrackerTheme

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TrackerTheme {
                Column(Modifier.padding(TrackerSpacing.large)) {
                    StatusCard(
                        "Weight Tracker privacy",
                        "Profile and scale measurements are stored only on this device. With your permission, finalized weight and measurement time are written to Health Connect. No health records are read. No impedance, heart rate, profile details, or body-composition estimates are exported. There is no cloud sync, advertising, or analytics. You can revoke weight-write permission in Health Connect at any time.",
                    )
                    Button(onClick = { finish() }) { Text("Close") }
                }
            }
        }
    }
}
