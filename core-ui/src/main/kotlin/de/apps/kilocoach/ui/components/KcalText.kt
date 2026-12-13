// Diese Datei enthält KcalText, die einheitliche Anzeige eines kcal-Werts als Text. Der Wert kommt
// vom Aufrufer (später die Feature-Screens), die Formatierung stammt aus format/Formatting.kt.
package de.apps.kilocoach.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import de.apps.kilocoach.ui.format.formatKcal

/** Zeigt [value] über [formatKcal]; [signed] fügt bei positiven Werten ein „+“ hinzu. */
@Composable
fun KcalText(
    value: Int,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(text = formatKcal(value, signed), modifier = modifier, style = style)
}
