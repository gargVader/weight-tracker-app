package com.girish.healthtracker.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.ui.TrackerButton
import com.girish.healthtracker.ui.TrackerButtonStyle
import com.girish.healthtracker.ui.TrackerDivider
import com.girish.healthtracker.ui.TrackerPage
import com.girish.healthtracker.ui.TrackerSpacing
import com.girish.healthtracker.ui.TrackerText
import com.girish.healthtracker.ui.TrackerTextRole

private val InputShape = RoundedCornerShape(14.dp)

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
    var showSexInfo by remember { mutableStateOf(false) }
    TrackerPage {
        Column(
            Modifier
                .fillMaxSize()
                .padding(TrackerSpacing.large),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(TrackerSpacing.large),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                    TrackerText("A little about you", TrackerTextRole.Headline)
                    TrackerText(
                        "Used to calculate body-composition estimates from your scale.",
                        TrackerTextRole.Body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                    ProfileTextInput(
                        label = "Height (cm)",
                        accessibilityLabel = "Height in centimeters",
                        value = state.height,
                        placeholder = "Height in cm",
                        enabled = !state.saving,
                        keyboardType = KeyboardType.Number,
                        onValueChange = onHeightChange,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.medium)) {
                        ProfileTextInput(
                            modifier = Modifier.weight(1f),
                            label = "Birth year",
                            accessibilityLabel = "Birth year",
                            value = state.birthYear,
                            placeholder = "YYYY",
                            enabled = !state.saving,
                            keyboardType = KeyboardType.Number,
                            onValueChange = onBirthYearChange,
                        )
                        ProfileMonthSelector(
                            modifier = Modifier.weight(1f),
                            month = state.birthMonth,
                            enabled = !state.saving,
                            onMonthChange = onBirthMonthChange,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackerText(
                                "Sex for body-composition estimates",
                                TrackerTextRole.Label,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { showSexInfo = true }, enabled = !state.saving) {
                                TrackerText("Why?", TrackerTextRole.Caption, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                            ProfileSexOption(
                                modifier = Modifier.weight(1f),
                                label = "Female",
                                selected = state.sex == BodyCompositionSex.FEMALE,
                                enabled = !state.saving,
                                onClick = { onSexChange(BodyCompositionSex.FEMALE) },
                            )
                            ProfileSexOption(
                                modifier = Modifier.weight(1f),
                                label = "Male",
                                selected = state.sex == BodyCompositionSex.MALE,
                                enabled = !state.saving,
                                onClick = { onSexChange(BodyCompositionSex.MALE) },
                            )
                        }
                    }
                }

                state.validation?.let { validation ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(TrackerSpacing.medium)
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall),
                    ) {
                        TrackerText(
                            "Please check your details",
                            TrackerTextRole.Title,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TrackerText(validation, TrackerTextRole.Body, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            TrackerDivider(Modifier.padding(vertical = TrackerSpacing.medium))

            Column(verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small)) {
                if (state.saving) {
                    TrackerText(
                        "Saving your profile and recalculating estimates…",
                        TrackerTextRole.Label,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                TrackerButton(
                    text = if (state.saving) "Saving…" else "Save and continue",
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.loaded && !state.saving,
                )
                if (state.profile != null) {
                    TrackerButton(
                        text = "Cancel",
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.saving,
                        style = TrackerButtonStyle.Secondary,
                    )
                }
                TrackerText(
                    "Your information stays on this phone.",
                    TrackerTextRole.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    if (showSexInfo) {
        AlertDialog(
            onDismissRequest = { showSexInfo = false },
            title = { TrackerText("Why we ask", TrackerTextRole.Title) },
            text = {
                TrackerText(
                    "This helps estimate body composition from your scale reading. It is optional profile information stored on this phone.",
                    TrackerTextRole.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSexInfo = false }) {
                    TrackerText("Got it", TrackerTextRole.Title, color = MaterialTheme.colorScheme.primary)
                }
            },
        )
    }
}

@Composable
private fun ProfileTextInput(
    label: String,
    accessibilityLabel: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
        TrackerText(label, TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(InputShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, InputShape)
                .semantics { contentDescription = accessibilityLabel },
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            decorationBox = { innerTextField ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = TrackerSpacing.medium),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        TrackerText(
                            placeholder,
                            TrackerTextRole.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun ProfileMonthSelector(
    month: String,
    enabled: Boolean,
    onMonthChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall)) {
        TrackerText("Birth month (optional)", TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(InputShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, InputShape)
                    .clickable(enabled = enabled, role = Role.Button) { expanded = true }
                    .semantics {
                        contentDescription = "Birth month, optional"
                        stateDescription = if (month.isBlank()) "Not selected" else monthLabel(month)
                    }
                    .padding(horizontal = TrackerSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TrackerText(
                    monthLabel(month),
                    TrackerTextRole.Body,
                    color = if (month.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                TrackerText("⌄", TrackerTextRole.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { TrackerText("Leave blank", TrackerTextRole.Body) },
                    onClick = {
                        onMonthChange("")
                        expanded = false
                    },
                    enabled = enabled,
                )
                MonthNames.forEachIndexed { index, monthName ->
                    DropdownMenuItem(
                        text = { TrackerText(monthName, TrackerTextRole.Body) },
                        onClick = {
                            onMonthChange((index + 1).toString())
                            expanded = false
                        },
                        enabled = enabled,
                    )
                }
            }
        }
    }
}

private val MonthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private fun monthLabel(month: String): String {
    val monthNumber = month.toIntOrNull()
    return monthNumber?.takeIf { it in 1..12 }?.let { MonthNames[it - 1] } ?: "Optional"
}

@Composable
private fun ProfileSexOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    val background = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val foreground = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier
            .height(48.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { stateDescription = if (selected) "Selected" else "Not selected" },
        contentAlignment = Alignment.Center,
    ) {
        TrackerText(label, TrackerTextRole.Label, color = foreground)
    }
}
