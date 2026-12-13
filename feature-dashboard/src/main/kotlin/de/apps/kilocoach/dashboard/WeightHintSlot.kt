// Diese Datei zeigt den dezenten Gewichtshinweis [G1] auf dem Dashboard: „Letzte Wägung vor n Tagen“ mit Knopf „Gewicht eintragen“.
// DashboardScreen übergibt die Tage aus DashboardViewModel.weightHintDays (null = nichts fällig, dann erscheint nichts) und den Callback,
// den :app auf den Gewicht-Tab legt.
package de.apps.kilocoach.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Hinweiskarte für die fällige Wägung; zeigt nichts, wenn [days] `null` ist. */
@Composable
fun WeightHintSlot(days: Int?, onOpenWeight: () -> Unit) {
    if (days == null) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 8.dp)) {
            Text(
                pluralStringResource(R.plurals.dashboard_weight_hint, days, days),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onOpenWeight) { Text(stringResource(R.string.dashboard_weight_enter)) }
        }
    }
}
