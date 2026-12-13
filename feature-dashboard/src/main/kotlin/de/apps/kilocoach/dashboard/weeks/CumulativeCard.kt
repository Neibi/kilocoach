// Diese Datei zeigt die Kopfkarte „Seit Start“ mit Soll, Ist und Differenz zum Plan (Differenz = Ist − Soll, positiv = weniger Defizit als geplant, D-36).
// Die Werte kommen unverändert als CumulativeSummary (CumulativeBalance in core-domain) über WeeksUiState aus WeeksViewModel; hier wird nur formatiert.
// Ohne abgeschlossene Tage steht „Noch keine abgeschlossenen Tage“. WeeksScreen setzt die Karte an den Listenanfang.
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.domain.balance.CumulativeSummary
import de.apps.kilocoach.ui.format.formatKcal

@Composable
fun CumulativeCard(summary: CumulativeSummary, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.weeks_since_start), style = MaterialTheme.typography.titleMedium)
            if (summary.closedDays == 0) {
                Text(stringResource(R.string.weeks_cumulative_empty), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(stringResource(R.string.weeks_soll, formatKcal(summary.soll)), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.weeks_ist, formatKcal(summary.ist)), style = MaterialTheme.typography.bodyMedium)
                val diff = stringResource(R.string.weeks_diff, formatKcal(summary.differenz, signed = true))
                val note = when {
                    summary.differenz > 0 -> " " + stringResource(R.string.weeks_diff_less)
                    summary.differenz < 0 -> " " + stringResource(R.string.weeks_diff_more)
                    else -> ""
                }
                Text(diff + note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
