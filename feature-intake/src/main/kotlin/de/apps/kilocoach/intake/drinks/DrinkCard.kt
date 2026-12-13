// Diese Datei enthält die gemeinsame Getränke-Karte (D-101): Name, Liter und kcal, die Mengen-Knöpfe des Typs mit Tageszähler ("+ 0,5 l ×2", ohne Zähler bei 0),
// "Zurücksetzen", "Rückgängig" und Papierkorb. Die Daten kommen als DrinkRow aus DrinksViewModel, die Aktionen reicht der Aufrufer weiter.
// DrinksSection (Tagescheck) und DrinksTab (Reiter Getränke) nutzen dieselbe Karte, damit der Zähler nur an einer Stelle gezeichnet wird.
package de.apps.kilocoach.intake.drinks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.ui.format.formatKcal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrinkCard(
    row: DrinkRow,
    onAmount: (Int) -> Unit,
    onReset: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val words = stringArrayResource(R.array.drinks_tap_words)
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.drinks_row_total, DrinkAmounts.formatLiters(row.liters), formatKcal(row.kcal)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.amountsMl.forEach { ml ->
                    val taps = row.tapCount(ml)
                    val liters = DrinkAmounts.formatMl(ml)
                    val description = if (taps >= 1) {
                        val word = words.getOrNull(taps - 1) ?: stringResource(R.string.drinks_tap_words_many, taps)
                        stringResource(R.string.drinks_amount_cd_taps, liters, word)
                    } else {
                        stringResource(R.string.drinks_amount_cd, liters)
                    }
                    AssistChip(
                        onClick = { onAmount(ml) },
                        label = {
                            Text(
                                if (taps >= 1) stringResource(R.string.drinks_amount_chip_taps, liters, taps)
                                else stringResource(R.string.drinks_amount_chip, liters),
                            )
                        },
                        modifier = Modifier.semantics { contentDescription = description },
                    )
                }
            }
            Row {
                TextButton(onClick = onReset, enabled = row.liters > 0.0) { Text(stringResource(R.string.drinks_reset)) }
                TextButton(onClick = onUndo, enabled = row.canUndo) { Text(stringResource(R.string.intake_undo)) }
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.drinks_delete_cd, row.name))
                }
            }
        }
    }
}
