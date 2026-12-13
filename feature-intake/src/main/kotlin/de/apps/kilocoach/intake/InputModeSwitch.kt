// Diese Datei enthält den Umschalter für den Erfassungsweg (InputMode). Er zeigt nur die übergebenen verfügbaren Wege
// und rendert nichts, wenn es höchstens einen gibt. IntakeScreen bindet ihn ein; neue Wege brauchen nur einen Eintrag in availableModes.
package de.apps.kilocoach.intake

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun InputModeSwitch(
    available: List<InputMode>,
    selected: InputMode,
    onSelect: (InputMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (available.size <= 1) return
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        available.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, available.size),
            ) { Text(stringResource(modeLabel(mode)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

private fun modeLabel(mode: InputMode): Int = when (mode) {
    InputMode.MANUAL -> R.string.intake_mode_manual
    InputMode.LIST -> R.string.intake_mode_list
    InputMode.PHOTO -> R.string.intake_mode_photo
    InputMode.DRINKS -> R.string.intake_mode_drinks
}
