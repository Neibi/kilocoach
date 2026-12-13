// Diese Datei zeigt den Portionsregler klein/mittel/groß als SegmentedButtons mit Gramm und kcal je Stufe („klein · ca. 315 g · 495 kcal“, D-57).
// Die Werte je Stufe kommen fertig aus PhotoState.Suggestion.rows (gerechnet von MealComposition); bei Auswahl ADJUSTED ist keine Stufe gewählt und „angepasst“ steht darunter.
// PhotoEntryScreen bindet ihn ein; ohne Bestandteile (Fallback) zeigt er nur kcal.
package de.apps.kilocoach.intake.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.meal.PortionChoice
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.ui.format.formatKcal

@Composable
fun PortionSelector(
    rows: List<PortionRow>,
    selected: PortionChoice,
    showGrams: Boolean,
    onSelect: (PortionChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, row ->
                val label = stringResource(portionLabel(row.choice))
                val kcal = formatKcal(row.kcal)
                val description = if (showGrams) {
                    stringResource(R.string.intake_photo_portion_description, label, row.grams, kcal)
                } else {
                    stringResource(R.string.intake_photo_portion_description_kcal_only, label, kcal)
                }
                SegmentedButton(
                    selected = row.choice == selected,
                    onClick = { onSelect(row.choice) },
                    shape = SegmentedButtonDefaults.itemShape(index, rows.size),
                    modifier = Modifier.semantics { contentDescription = description },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                        if (showGrams) {
                            Text(stringResource(R.string.intake_photo_portion_grams, row.grams), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                        }
                        Text(kcal, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (selected == PortionChoice.ADJUSTED) {
            Text(
                stringResource(R.string.intake_photo_adjusted),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun portionLabel(choice: PortionChoice): Int = when (choice) {
    PortionChoice.SMALL -> R.string.intake_photo_portion_small
    PortionChoice.MEDIUM, PortionChoice.ADJUSTED -> R.string.intake_photo_portion_medium
    PortionChoice.LARGE -> R.string.intake_photo_portion_large
}
