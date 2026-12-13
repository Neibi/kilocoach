// Diese Datei enthält NumberField, ein Textfeld für Zahlen mit Dezimal-Tastatur. Der Text gehört dem
// Aufrufer (State-Hoisting); geprüft wird mit parseDecimalDe aus format/Formatting.kt, optional mit Fachfehlertext. Genutzt wird es
// von den Feature-Screens (Gewicht, Größe, kcal usw.).
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import de.apps.kilocoach.ui.R
import de.apps.kilocoach.ui.format.parseDecimalDe

/**
 * Zahlenfeld mit Dezimal-Tastatur; Komma und Punkt sind erlaubt. Ist [text] nicht leer und nicht lesbar
 * ([parseDecimalDe] liefert `null`), zeigt das Feld den Fehlerzustand. Die Auswertung des Werts macht der Aufrufer.
 * Mit [errorText] zeigt das Feld stattdessen diese Fachmeldung (z. B. Bereichsfehler) und den Fehlerzustand.
 */
@Composable
fun NumberField(
    text: String,
    onTextChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
) {
    val unreadable = text.isNotBlank() && parseDecimalDe(text) == null
    val isError = unreadable || errorText != null
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier,
        enabled = enabled,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = if (isError) {
            { Text(errorText ?: stringResource(R.string.number_field_invalid)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}
