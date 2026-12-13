// Diese Datei enthält den gemeinsamen Platzhalter-Screen für noch nicht umgesetzte Ziele. Den Titel
// liefern die Feature-Graphen (z. B. DashboardGraph), der Rand-Abstand zu den System-Leisten kommt vom
// umgebenden Scaffold in :app.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.R

/** Platzhalter: [title] groß, darunter „Noch nicht verfügbar“. */
@Composable
fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
        Text(
            text = stringResource(R.string.placeholder_not_available),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
