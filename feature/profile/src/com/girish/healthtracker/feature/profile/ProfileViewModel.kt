package com.girish.healthtracker.feature.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.MeasurementRepository
import com.girish.healthtracker.domain.Profile
import com.girish.healthtracker.domain.ProfileRepository
import com.girish.healthtracker.domain.validationErrors
import com.girish.sdk.cm3hm.BodyComposition
import com.girish.sdk.cm3hm.CompositionCalculator
import com.girish.sdk.cm3hm.CompositionProfile
import com.girish.sdk.cm3hm.CompositionSex
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class ProfileUiState(
    val profile: Profile? = null,
    val loaded: Boolean = false,
    val height: String = "",
    val birthYear: String = "",
    val birthMonth: String = "",
    val sex: BodyCompositionSex = BodyCompositionSex.MALE,
    val saving: Boolean = false,
    val validation: String? = null,
    val message: String? = null,
    val saved: Boolean = false,
)

class ProfileViewModel(
    private val profiles: ProfileRepository,
    private val measurements: MeasurementRepository,
    private val localWrites: Mutex,
    private val savedState: SavedStateHandle,
    private val toComposition: (BodyComposition) -> Composition,
    private val reportError: (Throwable) -> Unit,
    private val clock: Clock = Clock.System,
) : ViewModel() {
    private var hasDraft = savedState.get<Boolean>(DRAFT) == true
    // Ignore the pre-save snapshot if it is delivered after the commit.
    private var awaitingSavedProfile: Pair<Profile?, Profile>? = null
    private val mutableState = MutableStateFlow(
        ProfileUiState(
            height = if (hasDraft) savedState[HEIGHT] ?: "" else "",
            birthYear = if (hasDraft) savedState[YEAR] ?: "" else "",
            birthMonth = if (hasDraft) savedState[MONTH] ?: "" else "",
            sex = if (hasDraft && savedState.get<String>(SEX) == BodyCompositionSex.FEMALE.name) BodyCompositionSex.FEMALE else BodyCompositionSex.MALE,
        ),
    )
    val uiState: StateFlow<ProfileUiState> = mutableState.asStateFlow()

    private val errorHandler = CoroutineExceptionHandler { _, error ->
        mutableState.update { it.copy(message = error.message ?: "Unable to save profile.") }
        reportError(error)
    }

    init {
        viewModelScope.launch(errorHandler) {
            profiles.observe().collect { profile ->
                val awaiting = awaitingSavedProfile
                if (awaiting != null && profile == awaiting.first && profile != awaiting.second) return@collect
                awaitingSavedProfile = null
                mutableState.update { current ->
                    val updated = current.copy(profile = profile, loaded = true)
                    if (hasDraft) updated else updated.withProfileDraft(profile)
                }
            }
        }
    }

    fun updateHeight(value: String) = updateDraft { it.copy(height = value) }
    fun updateBirthYear(value: String) = updateDraft { it.copy(birthYear = value) }
    fun updateBirthMonth(value: String) = updateDraft { it.copy(birthMonth = value) }
    fun updateSex(value: BodyCompositionSex) = updateDraft { it.copy(sex = value) }

    fun beginEditing() {
        if (uiState.value.saving || !uiState.value.loaded) return
        val draft = uiState.value.withProfileDraft(uiState.value.profile).copy(validation = null, saved = false)
        persistDraft(draft)
        mutableState.value = draft
    }

    fun save() {
        val current = claimSave() ?: return
        viewModelScope.launch(errorHandler) {
            try {
                val now = clock.now()
                val date = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
                val height = current.height.toIntOrNull()
                val year = current.birthYear.toIntOrNull()
                val month = current.birthMonth.takeIf { it.isNotBlank() }?.toIntOrNull()
                val validation = when {
                    height == null || height !in 1..300 -> "Enter a height between 1 and 300 cm."
                    year == null || year !in (date.year - 130)..date.year -> "Enter a valid birth year."
                    current.birthMonth.isNotBlank() && (month == null || month !in 1..12) -> "Enter a birth month between 1 and 12, or leave it blank."
                    (date.year - year - (if (month != null && date.monthNumber < month) 1 else 0)) !in 0..130 -> "Enter a birth date within the last 130 years."
                    else -> null
                }
                if (validation != null) {
                    mutableState.update { it.copy(validation = validation) }
                    return@launch
                }
                val profile = Profile(requireNotNull(height), requireNotNull(year), month, current.sex, now.toEpochMilliseconds())
                if (profile.validationErrors(date).isNotEmpty()) {
                    mutableState.update { it.copy(validation = "Profile values are invalid.") }
                    return@launch
                }
                localWrites.withLock {
                    val recalculated = recalculateMeasurements(profile, measurements.observeAll().first())
                        .map { (measurement, calculated) -> measurement.copy(composition = toComposition(calculated)) }
                    profiles.saveWithRecalculatedMeasurements(profile, recalculated)
                }
                val observed = mutableState.value.profile
                awaitingSavedProfile = if (observed != profile) observed to profile else null
                hasDraft = false
                savedState[DRAFT] = false
                mutableState.update {
                    it.withProfileDraft(profile).copy(
                        profile = profile,
                        message = "Profile saved. Local body-composition estimates recalculated.",
                        saved = true,
                    )
                }
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }

    fun consumeSaved() { mutableState.update { it.copy(saved = false) } }
    fun dismissMessage() { mutableState.update { it.copy(message = null) } }

    private fun claimSave(): ProfileUiState? {
        while (true) {
            val current = mutableState.value
            if (!current.loaded || current.saving) return null
            val saving = current.copy(saving = true, validation = null, message = null, saved = false)
            if (mutableState.compareAndSet(current, saving)) return current
        }
    }

    private fun updateDraft(change: (ProfileUiState) -> ProfileUiState) {
        if (uiState.value.saving) return
        val draft = change(uiState.value).copy(validation = null, saved = false)
        persistDraft(draft)
        mutableState.value = draft
    }

    private fun persistDraft(draft: ProfileUiState) {
        hasDraft = true
        savedState[HEIGHT] = draft.height
        savedState[YEAR] = draft.birthYear
        savedState[MONTH] = draft.birthMonth
        savedState[SEX] = draft.sex.name
        savedState[DRAFT] = true
    }

    private fun ProfileUiState.withProfileDraft(profile: Profile?) = copy(
        height = profile?.heightCm?.toString() ?: "",
        birthYear = profile?.birthYear?.toString() ?: "",
        birthMonth = profile?.birthMonth?.toString() ?: "",
        sex = profile?.sex ?: BodyCompositionSex.MALE,
    )

    private companion object {
        const val DRAFT = "profile.draft"
        const val HEIGHT = "profile.height"
        const val YEAR = "profile.birthYear"
        const val MONTH = "profile.birthMonth"
        const val SEX = "profile.sex"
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
