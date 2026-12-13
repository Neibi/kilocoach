// Diese Datei enthält die gemeinsame Datumsleiste ‹ Datum › (DayNavigator) und die Datumsauswahl (DayPickerDialog) für Mahlzeiten, Aktivitäten und Tagescheck.
// Die Werte (Datum, Grenzen, „heute“) kommen von den Aufrufern (IntakeScreen, ActivityScreen, DayCheckScreen), die ihr LogicalDate in java.time.LocalDate umwandeln.
// Mahlzeiten und Aktivitäten setzen rechts die Schaltfläche „Tagescheck“ als trailing-Slot in dieselbe Zeile. Die Grenzen der Pfeile (canGoBack/canGoForward) und des Pickers (min/max) legt der Aufrufer nach derselben Regel fest.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import de.apps.kilocoach.ui.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.GERMANY)

/** Datumsleiste: ‹ [Heute, ]Datum ›; ein Tipp auf das Datum ruft [onPick]. [trailing] steht rechts in derselben Zeile (Schaltfläche „Tagescheck“ in Mahlzeiten/Aktivitäten). */
@Composable
fun DayNavigator(
    date: LocalDate,
    isToday: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val formatted = dateFormat.format(date)
    val label = if (isToday) stringResource(R.string.day_navigator_today, formatted) else formatted
    val prev = stringResource(R.string.day_navigator_prev)
    val next = stringResource(R.string.day_navigator_next)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        // Ohne trailing füllt das Datum die Breite (mittig); mit trailing rückt ‹ Datum › nach links und kürzt das Datum notfalls mit „…“.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onPrevious, enabled = canGoBack, modifier = Modifier.semantics { contentDescription = prev }) {
                Text("‹", style = MaterialTheme.typography.headlineMedium)
            }
            TextButton(onClick = onPick, modifier = Modifier.weight(1f, fill = trailing == null)) {
                Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onNext, enabled = canGoForward, modifier = Modifier.semantics { contentDescription = next }) {
                Text("›", style = MaterialTheme.typography.headlineMedium)
            }
        }
        trailing?.invoke()
    }
}

/** Datumsauswahl; der DatePicker rechnet in UTC-Millisekunden, die Grenzen [min]..[max] sind inklusive (`null` = unbegrenzt). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(
    current: LocalDate,
    min: LocalDate?,
    max: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    fun toDate(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    val selectable = remember(min, max) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val d = toDate(utcTimeMillis)
                return (min == null || d >= min) && (max == null || d <= max)
            }
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { pickerState.selectedDateMillis?.let { onSelect(toDate(it)) } ?: onDismiss() }) {
                Text(stringResource(R.string.day_navigator_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.day_navigator_cancel)) } },
    ) { DatePicker(state = pickerState) }
}
