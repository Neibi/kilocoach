// Diese Datei zeigt den Profilscreen (Größe, Geburtsjahr mit Alter, Geschlecht, Ist mit BMI, Trend, Grundumsatz, Startgewicht)
// und den Bearbeiten-Dialog. Die Werte kommen fertig berechnet aus ProfileViewModel (ProfileOverview aus core-domain);
// hier wird nur formatiert und angezeigt. Erreichbar über „Mehr“ in :app (ProfileGraph).
package de.apps.kilocoach.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.profile.ProfileOverview
import de.apps.kilocoach.ui.components.HintCard
import de.apps.kilocoach.ui.format.formatKcal

@Composable
fun ProfileScreen(viewModel: ProfileViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.profile_title_profile), style = MaterialTheme.typography.headlineMedium)
        val profile = state.profile
        val overview = state.overview
        if (profile != null && overview != null) {
            ProfileValues(heightCm = profile.heightCm, birthYear = profile.birthYear, sex = profile.sex, overview = overview)
            Button(onClick = viewModel::onEditClick) { Text(stringResource(R.string.profile_edit)) }
        } else if (state.loaded && profile != null) {
            HintCard(stringResource(R.string.profile_no_weight))
        }
    }
    state.edit?.let { edit ->
        AlertDialog(
            onDismissRequest = viewModel::onEditDismiss,
            title = { Text(stringResource(R.string.profile_edit_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileFormFields(
                        formUi = edit.formUi,
                        enabled = !edit.saving,
                        onHeightChange = viewModel::onHeightChange,
                        onBirthYearChange = viewModel::onBirthYearChange,
                        onSexChange = viewModel::onSexChange,
                        onWeightChange = {},
                        showWeight = false,
                    )
                    if (edit.saveFailed) {
                        Text(
                            stringResource(R.string.profile_onboarding_save_failed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::onEditSave, enabled = edit.formUi.canSubmit && !edit.saving) {
                    Text(stringResource(R.string.profile_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onEditDismiss) { Text(stringResource(R.string.profile_cancel)) }
            },
        )
    }
}

@Composable
private fun ProfileValues(heightCm: Int, birthYear: Int, sex: Sex, overview: ProfileOverview) {
    val style = MaterialTheme.typography.bodyLarge
    Text(stringResource(R.string.profile_value_height, heightCm), style = style)
    Text(stringResource(R.string.profile_value_birth_year, birthYear, overview.age), style = style)
    val sexText = stringResource(if (sex == Sex.MALE) R.string.profile_sex_male else R.string.profile_sex_female)
    Text(stringResource(R.string.profile_value_sex, sexText), style = style)
    Text(
        stringResource(R.string.profile_value_current, formatKg(overview.istKg), formatOneDecimal(overview.istBmi)),
        style = style,
    )
    Text(stringResource(R.string.profile_value_trend, formatKg(overview.trendKg)), style = style)
    Text(stringResource(R.string.profile_value_bmr, formatKcal(overview.bmrKcal)), style = style)
    val startKg = overview.startWeightKg
    val startDate = overview.startDate
    if (startKg != null && startDate != null) {
        Text(stringResource(R.string.profile_value_start_weight, formatKg(startKg), formatDate(startDate)), style = style)
    }
}
