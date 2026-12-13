// Diese Datei zeigt die Prognosekarte im Gewicht-Tab (Plan und aktueller Verlauf mit Band, Aufgabe 23, D-83) unter dem Diagramm.
// Die Texte wählt forecastLines (ForecastLines.kt) aus dem ForecastState des WeightViewModel; hier werden sie nur aufgelöst und angezeigt.
// Ohne Zeilen (noch keine Messung) wird nichts gezeichnet. WeightScreen bindet die Karte ein.
package de.apps.kilocoach.weight

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.forecast.ForecastState

@Composable
fun ForecastCard(state: ForecastState, modifier: Modifier = Modifier) {
    val lines = forecastLines(state)
    if (lines.isEmpty()) return
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lines.forEach { line ->
                Text(stringResource(line.resId, *line.args.toTypedArray()), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
