// Diese Datei zeigt die Wochenauswertung: oben die Kopfkarte „Seit Start“ (CumulativeCard), darunter die Wochenkarten (WeekCard), neueste zuerst, in einer LazyColumn.
// Der Zustand kommt als WeeksUiState aus WeeksViewModel, Ereignisse (Zurück) gehen über onEvent, der Tipp auf einen Tag über onOpenDay an DashboardGraph.kt (Tagescheck). Es wird nichts berechnet.
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.domain.time.LogicalDate

/** Verbindet das ViewModel mit dem zustandslosen [WeeksScreen]. */
@Composable
fun WeeksScreen(viewModel: WeeksViewModel, onEvent: (WeeksEvent) -> Unit, onOpenDay: (LogicalDate) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WeeksScreen(state, onEvent, onOpenDay)
}

@Composable
fun WeeksScreen(state: WeeksUiState, onEvent: (WeeksEvent) -> Unit, onOpenDay: (LogicalDate) -> Unit) {
    when (state) {
        WeeksUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is WeeksUiState.Content -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    TextButton(onClick = { onEvent(WeeksEvent.Back) }) { Text(stringResource(R.string.weeks_back)) }
                    Text(stringResource(R.string.weeks_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                }
            }
            item { CumulativeCard(state.cumulative) }
            items(state.weeks, key = { it.summary.week.toString() }) { WeekCard(it, onOpenDay) }
        }
    }
}
