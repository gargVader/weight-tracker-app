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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.ui.StatusCard
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.sdk.cm3hm.BodyComposition
import com.girish.sdk.cm3hm.CompositionCalculator
import com.girish.sdk.cm3hm.CompositionProfile
import com.girish.sdk.cm3hm.CompositionSex
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun ProfileScreen(profile: Profile?, saving: Boolean, onSave: (Profile) -> Unit, onCancel: () -> Unit) {
    var height by rememberSaveable(profile?.updatedAtEpochMs) { mutableStateOf(profile?.heightCm?.toString() ?: "") }
    var year by rememberSaveable(profile?.updatedAtEpochMs) { mutableStateOf(profile?.birthYear?.toString() ?: "") }
    var month by rememberSaveable(profile?.updatedAtEpochMs) { mutableStateOf(profile?.birthMonth?.toString() ?: "") }
    var male by rememberSaveable(profile?.updatedAtEpochMs) { mutableStateOf(profile?.sex != BodyCompositionSex.FEMALE) }
    var validation by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(TrackerSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium),
    ) {
        StatusCard("Your profile", "Height, age, and sex are used locally to estimate body composition. Editing your profile recalculates saved estimates, not raw weights.")
        OutlinedTextField(height, { height = it }, label = { Text("Height (cm)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(year, { year = it }, label = { Text("Birth year") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(month, { month = it }, label = { Text("Birth month (optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Text("Sex input for the scale's body-composition formula")
        Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
            FilterChip(male, { male = true }, label = { Text("Male") })
            FilterChip(!male, { male = false }, label = { Text("Female") })
        }
        validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(enabled = !saving, onClick = {
            val now = Clock.System.now()
            val date = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
            val heightValue = height.toIntOrNull()
            val yearValue = year.toIntOrNull()
            val monthValue = month.takeIf { it.isNotBlank() }?.toIntOrNull()
            validation = when {
                heightValue == null || heightValue !in 1..300 -> "Enter a height between 1 and 300 cm."
                yearValue == null || yearValue !in (date.year - 130)..date.year -> "Enter a valid birth year."
                month.isNotBlank() && (monthValue == null || monthValue !in 1..12) -> "Enter a birth month between 1 and 12, or leave it blank."
                (date.year - yearValue - (if (monthValue != null && date.monthNumber < monthValue) 1 else 0)) !in 0..130 -> "Enter a birth date within the last 130 years."
                else -> null
            }
            if (validation == null && heightValue != null && yearValue != null) {
                onSave(Profile(heightValue, yearValue, monthValue, if (male) BodyCompositionSex.MALE else BodyCompositionSex.FEMALE, now.toEpochMilliseconds()))
            }
        }) { Text(if (saving) "Saving and recalculating..." else "Save profile") }
        if (profile != null) TextButton(onClick = onCancel, enabled = !saving) { Text("Cancel") }
        Text("Estimates are not medical measurements. Profile details never leave this app.")
    }
}

fun recalculateMeasurements(profile: Profile, measurements: List<Measurement>): List<Pair<Measurement, BodyComposition>> =
    measurements.map { measurement ->
        val date = Instant.fromEpochMilliseconds(measurement.measuredAtEpochMs)
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        measurement to CompositionCalculator.calculate(
            measurement.weightKg,
            measurement.impedanceOhms,
            CompositionProfile(profile.heightCm, profile.ageAt(date),
                if (profile.sex == BodyCompositionSex.MALE) CompositionSex.MALE else CompositionSex.FEMALE),
        )
    }
