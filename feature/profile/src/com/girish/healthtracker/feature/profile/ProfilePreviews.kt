package com.girish.healthtracker.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.ui.TrackerTheme

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ProfileSetupPreview() {
    ProfilePreview(ProfileUiState(loaded = true))
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ProfileEditingPreview() {
    ProfilePreview(
        ProfileUiState(
            profile = Profile(170, 1990, 6, BodyCompositionSex.MALE, 0),
            loaded = true,
            height = "170",
            birthYear = "1990",
            birthMonth = "6",
        ),
    )
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun ProfileValidationPreview() {
    ProfilePreview(
        ProfileUiState(
            loaded = true,
            height = "0",
            birthYear = "1990",
            validation = "Enter a height between 1 and 300 cm.",
        ),
    )
}

@Composable
private fun ProfilePreview(state: ProfileUiState) {
    TrackerTheme {
        ProfileScreen(state, {}, {}, {}, {}, {}, {})
    }
}
