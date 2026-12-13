// Diese Datei enthält den Screen des Tabs „Mehr“: eine Liste mit Profil, Zielmarke und Einstellungen.
// Die Ziele sind Routen aus feature-profile; der Screen liegt in :app, damit die Tab-Struktur an einer Stelle bleibt. KilocoachNavHost übernimmt das Navigieren.
// „Auswertung“ kommt in einer späteren Aufgabe dazu.
package de.apps.kilocoach

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.profile.ProfileRoute
import de.apps.kilocoach.profile.SettingsRoute
import de.apps.kilocoach.profile.TargetMarkRoute

/** [onOpen] bekommt die typsichere Route des gewählten Eintrags. */
@Composable
fun MoreScreen(onOpen: (Any) -> Unit, modifier: Modifier = Modifier) {
    val entries = listOf(
        R.string.more_profile to ProfileRoute,
        R.string.more_target_mark to TargetMarkRoute,
        R.string.more_settings to SettingsRoute,
    )
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.tab_more),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        )
        entries.forEach { (label, route) ->
            ListItem(
                headlineContent = { Text(stringResource(label)) },
                modifier = Modifier.clickable { onOpen(route) },
            )
            HorizontalDivider()
        }
    }
}
