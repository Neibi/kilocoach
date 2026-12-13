// Diese Datei enthält HintCard, eine einfache Karte für Hinweise (z. B. gesperrtes Defizit, fehlende
// Daten). Der Text kommt vom Aufrufer; genutzt wird sie von den Feature-Screens.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Karte mit einem Hinweistext in den Container-Farben von Material 3. */
@Composable
fun HintCard(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
