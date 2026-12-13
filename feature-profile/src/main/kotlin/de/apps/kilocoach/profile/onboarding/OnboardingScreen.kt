// Diese Datei zeigt das Onboarding: Begrüßung, die vier Eingabefelder (ProfileFormFields) und „Weiter“. Der Zustand kommt aus
// OnboardingViewModel; „Weiter“ ist nur bei gültigen Eingaben aktiv. Nach dem Speichern wechselt :app (resolveStart) auf Home,
// der Screen hat deshalb keinen eigenen Navigationsschritt und keine Zurück-Möglichkeit dorthin.
package de.apps.kilocoach.profile.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.profile.ProfileFormFields
import de.apps.kilocoach.profile.R

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.profile_title_onboarding), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.profile_onboarding_intro), style = MaterialTheme.typography.bodyLarge)
        ProfileFormFields(
            formUi = state.formUi,
            enabled = !state.saving,
            onHeightChange = viewModel::onHeightChange,
            onBirthYearChange = viewModel::onBirthYearChange,
            onSexChange = viewModel::onSexChange,
            onWeightChange = viewModel::onWeightChange,
        )
        if (state.saveFailed) {
            Text(
                stringResource(R.string.profile_onboarding_save_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = viewModel::onContinue,
            enabled = state.formUi.canSubmit && !state.saving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.profile_onboarding_continue))
        }
    }
}
