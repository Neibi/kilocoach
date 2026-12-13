// Diese Datei enthält SectionHeader, die einheitliche Abschnittsüberschrift mit kcal-Summe rechts. Titel und Summe kommen vom Aufrufer
// (Tagescheck in feature-dashboard für Mahlzeiten und Aktivitäten, Getränke-Abschnitt in feature-intake); die Formatierung stammt aus format/Formatting.kt.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.format.formatKcal

/** Überschrift links ([title], `titleMedium`) und Summe rechts ([sumKcal] mit Einheit, `FontWeight.Medium`). */
@Composable
fun SectionHeader(title: String, sumKcal: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            formatKcal(sumKcal),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
