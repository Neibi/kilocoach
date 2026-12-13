// Diese Datei zeigt eine Zeile der Bearbeiten-Seite: Name und Herkunft-Chip (Tipp öffnet das Sheet), Gramm-Feld, kcal/100 g, kcal des Bestandteils, Schloss und Löschen.
// Die Werte kommen aus MealComponent (kcal() aus core-domain) und dem Kappungshinweis aus PhotoViewModel.edit; Eingaben gehen über die Lambdas an ComponentEditScreen.
// CommitNumberField hält den Text lokal und übergibt ihn erst bei Fokusverlust oder der Tastatur-Aktion „Fertig“ (ComponentEditScreen nutzt es auch für das Gesamtgewicht).
package de.apps.kilocoach.intake.photo.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.meal.MealComponent
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.ClampHint
import de.apps.kilocoach.intake.photo.sourceLabel
import java.util.Locale

/** Ganzzahl-Feld, das erst bei Fokusverlust oder „Fertig“ [onCommit] aufruft; danach zeigt es wieder [value] (den Wert der Domain). */
@Composable
internal fun CommitNumberField(
    value: Int,
    onCommit: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    var hadFocus by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun commit() {
        val parsed = text.toIntOrNull()
        if (parsed != null && parsed != value) onCommit(parsed)
        text = value.toString()
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.filter(Char::isDigit).take(5) },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = modifier.onFocusChanged {
            if (hadFocus && !it.isFocused) commit()
            hadFocus = it.isFocused
        },
    )
}

@Composable
internal fun ComponentRow(
    component: MealComponent,
    hint: ClampHint?,
    canDelete: Boolean,
    onGrams: (Int) -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit,
    onChangeFood: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                component.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).clickable(onClickLabel = stringResource(R.string.intake_edit_change_food_cd, component.name), onClick = onChangeFood),
            )
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.clickable(onClick = onChangeFood)) {
                Text(
                    stringResource(sourceLabel(component.source)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CommitNumberField(component.grams, onGrams, stringResource(R.string.intake_edit_grams_label), Modifier.width(112.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.intake_edit_component_kcal, component.kcal()), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.intake_edit_kcal_per_100g, formatKcal(component.kcalPer100g)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleLock) {
                Icon(
                    painterResource(if (component.locked) R.drawable.ic_lock else R.drawable.ic_lock_open),
                    contentDescription = stringResource(if (component.locked) R.string.intake_edit_lock_cd else R.string.intake_edit_unlock_cd, component.name),
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.intake_edit_delete_cd, component.name))
                }
            }
        }
        if (hint != null) {
            Text(
                stringResource(R.string.intake_edit_clamped, hint.max, hint.total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** kcal/100 g ohne unnötige Nachkommastelle (nur Anzeige). */
internal fun formatKcal(value: Double): String =
    if (value == Math.rint(value)) value.toInt().toString() else String.format(Locale.GERMAN, "%.1f", value)
