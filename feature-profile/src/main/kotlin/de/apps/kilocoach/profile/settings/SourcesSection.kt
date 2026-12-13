// Diese Datei zeigt den Abschnitt „Quellen“ der Einstellungen: die Namensnennung für den Bundeslebensmittelschlüssel (CC BY 4.0, Hinweis auf übernommene Energiewerte) den DOI-Link und die Zeile zu den Produktdaten von Open Food Facts (ODbL, Aufgabe 26b).
// Die Texte stehen in strings.xml; der Link öffnet über LocalUriHandler den Browser. SettingsScreen ruft die Funktion auf, es gibt keinen Zustand.
// Die Angabe ist Pflichtbestandteil der Lizenz (Aufgabe 25a, D-59).
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.profile.R

@Composable
fun SourcesSection() {
    val uriHandler = LocalUriHandler.current
    val doiUrl = stringResource(R.string.profile_sources_doi_url)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_sources_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.profile_sources_bls), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { uriHandler.openUri(doiUrl) }) { Text(doiUrl) }
        Text(stringResource(R.string.profile_sources_off), style = MaterialTheme.typography.bodyMedium)
    }
}
