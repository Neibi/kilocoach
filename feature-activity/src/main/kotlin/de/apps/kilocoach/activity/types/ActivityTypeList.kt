// Diese Datei zeigt die Typenverwaltung: Knopf „Neuer Typ“ und die Liste aller Aktivitätstypen mit ihrem MET-Wert.
// Zustand und Aktionen kommen aus ActivityTypeViewModel; tippen auf einen Typ öffnet den ActivityTypeEditor. Erreichbar über ActivityTypesRoute (ActivityGraph).
package de.apps.kilocoach.activity.types

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.activity.R
import de.apps.kilocoach.activity.inputText
import de.apps.kilocoach.domain.model.ActivityType

@Composable
fun ActivityTypeScreen(viewModel: ActivityTypeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.activity_types_title), style = MaterialTheme.typography.headlineSmall)
            Button(onClick = viewModel::onNew, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.activity_type_new)) }
            LazyColumn {
                items(state.types, key = { it.id }) { type ->
                    ListItem(
                        modifier = Modifier.clickable { viewModel.onEdit(type) },
                        headlineContent = { Text(type.name) },
                        supportingContent = { Text(typeSummary(type)) },
                    )
                }
            }
        }
    }
    state.edit?.let { edit ->
        ActivityTypeEditor(
            state = edit,
            onNameChange = viewModel::onNameChange,
            onMetChange = viewModel::onMetChange,
            onSave = viewModel::onSave,
            onDelete = viewModel::onDelete,
            onDismiss = viewModel::onDismiss,
        )
    }
}

@Composable
private fun typeSummary(type: ActivityType): String = stringResource(R.string.activity_type_met, type.met?.let(::inputText) ?: "-")
