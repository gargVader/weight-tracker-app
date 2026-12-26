package com.girish.healthtracker.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onHeightChange: (String) -> Unit,
    onBirthYearChange: (String) -> Unit,
    onBirthMonthChange: (String) -> Unit,
    onSexChange: (BodyCompositionSex) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(TrackerSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
    ) {
        StatusCard("Your profile", "Height, age, and sex are used locally to estimate body composition. Editing your profile recalculates saved estimates, not raw weights.")
        OutlinedTextField(state.height, onHeightChange, label = { Text("Height (cm)") }, singleLine = true, enabled = !state.saving, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(state.birthYear, onBirthYearChange, label = { Text("Birth year") }, singleLine = true, enabled = !state.saving, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(state.birthMonth, onBirthMonthChange, label = { Text("Birth month (optional)") }, singleLine = true, enabled = !state.saving, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Text("Sex input for the scale's body-composition formula")
        Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
            FilterChip(state.sex == BodyCompositionSex.MALE, { onSexChange(BodyCompositionSex.MALE) }, enabled = !state.saving, label = { Text("Male") })
            FilterChip(state.sex == BodyCompositionSex.FEMALE, { onSexChange(BodyCompositionSex.FEMALE) }, enabled = !state.saving, label = { Text("Female") })
        }
        state.validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(enabled = state.loaded && !state.saving, onClick = onSave) {
            Text(if (state.saving) "Saving and recalculating..." else "Save profile")
        }
        if (state.profile != null) TextButton(onClick = onCancel, enabled = !state.saving) { Text("Cancel") }
        Text("Estimates are not medical measurements. Profile details never leave this app.")
    }
}
