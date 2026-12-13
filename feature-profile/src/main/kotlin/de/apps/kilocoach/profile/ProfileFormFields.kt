// Diese Datei enthält die gemeinsamen Eingabefelder (Größe, Geburtsjahr, Geschlecht, Gewicht) für Onboarding und Bearbeiten-Dialog
// und die Zuordnung der Fehlerschlüssel aus core-domain auf Texte aus strings.xml. Genutzt wird sie von OnboardingScreen und
// ProfileScreen; der Zustand kommt als ProfileFormUi aus den ViewModels, die Grenzen aus ProfileLimits.
package de.apps.kilocoach.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.profile.ProfileError
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.profile.ProfileLimits
import de.apps.kilocoach.ui.components.NumberField

/** Vier Eingabefelder untereinander (ohne [showWeight] drei, Bearbeiten-Dialog); Fehler erscheinen am jeweiligen Feld. */
@Composable
fun ProfileFormFields(
    formUi: ProfileFormUi,
    enabled: Boolean,
    onHeightChange: (String) -> Unit,
    onBirthYearChange: (String) -> Unit,
    onSexChange: (Sex) -> Unit,
    onWeightChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showWeight: Boolean = true,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberField(
            text = formUi.form.heightText,
            onTextChange = onHeightChange,
            label = stringResource(R.string.profile_field_height),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            errorText = errorText(ProfileField.HEIGHT, formUi.visibleError(ProfileField.HEIGHT), formUi),
        )
        NumberField(
            text = formUi.form.birthYearText,
            onTextChange = onBirthYearChange,
            label = stringResource(R.string.profile_field_birth_year),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            errorText = errorText(ProfileField.BIRTH_YEAR, formUi.visibleError(ProfileField.BIRTH_YEAR), formUi),
        )
        Text(stringResource(R.string.profile_field_sex), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = formUi.form.sex == Sex.MALE,
                onClick = { onSexChange(Sex.MALE) },
                label = { Text(stringResource(R.string.profile_sex_male)) },
                enabled = enabled,
            )
            FilterChip(
                selected = formUi.form.sex == Sex.FEMALE,
                onClick = { onSexChange(Sex.FEMALE) },
                label = { Text(stringResource(R.string.profile_sex_female)) },
                enabled = enabled,
            )
        }
        if (showWeight) NumberField(
            text = formUi.form.weightText,
            onTextChange = onWeightChange,
            label = stringResource(R.string.profile_field_weight),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            errorText = errorText(ProfileField.WEIGHT, formUi.visibleError(ProfileField.WEIGHT), formUi),
        )
    }
}

/** Text zum Fehlerschlüssel; `null` ohne Fehler. Grenzen kommen aus [ProfileLimits], die Altersgrenzen aus dem logischen Jahr der Auswertung. */
@Composable
private fun errorText(field: ProfileField, error: ProfileError?, formUi: ProfileFormUi): String? {
    error ?: return null
    return when (error) {
        ProfileError.REQUIRED -> stringResource(R.string.profile_error_required)
        ProfileError.INVALID -> stringResource(
            if (field == ProfileField.WEIGHT) R.string.profile_error_invalid_number else R.string.profile_error_invalid_whole_number,
        )
        ProfileError.OUT_OF_RANGE -> when (field) {
            ProfileField.HEIGHT -> stringResource(R.string.profile_error_height_range, ProfileLimits.HEIGHT_MIN_CM, ProfileLimits.HEIGHT_MAX_CM)
            ProfileField.WEIGHT -> stringResource(
                R.string.profile_error_weight_range,
                formatOneDecimal(ProfileLimits.WEIGHT_MIN_KG).removeSuffix(",0"),
                formatOneDecimal(ProfileLimits.WEIGHT_MAX_KG).removeSuffix(",0"),
            )
            ProfileField.BIRTH_YEAR -> {
                val range = formUi.birthYearRange
                stringResource(R.string.profile_error_birth_year_range, range.first, range.last)
            }
            ProfileField.SEX -> stringResource(R.string.profile_error_required)
        }
    }
}
