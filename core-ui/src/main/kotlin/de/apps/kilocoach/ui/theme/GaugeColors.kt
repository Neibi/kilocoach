// Diese Datei definiert die Farben der Heute-Bögen (Verbrauch Grund, Verbrauch Aktivität, Zufuhr) als Theme-Tokens, hell und dunkel.
// KilocoachTheme (Theme.kt) stellt sie über LocalGaugeColors bereit; DayRainbow (components/DayRainbow.kt) liest sie.
// Blau und Orange sind auch bei Farbschwäche gut zu trennen; die Aktivität ist ein deutlich helleres Cyan-Blau. Die Zahlen tragen die Aussage, nie die Farbe allein.
package de.apps.kilocoach.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/** Bandfarben des Tagesbogens: [base] = Grundverbrauch, [activity] = Aktivitätsanteil, [intake] = Zufuhr. */
@Immutable
data class GaugeColors(val base: Color, val activity: Color, val intake: Color)

/** Werte für das helle Theme. */
val LightGaugeColors = GaugeColors(
    base = Color(0xFF1F5FA8),
    activity = Color(0xFF5BC0DE),
    intake = Color(0xFFD9730D),
)

/** Werte für das dunkle Theme. */
val DarkGaugeColors = GaugeColors(
    base = Color(0xFF7AA9E6),
    activity = Color(0xFFB4E4F2),
    intake = Color(0xFFF2A65A),
)

/** Aktuelle Bogenfarben; Standard hell, [KilocoachTheme] setzt je nach System. */
val LocalGaugeColors = compositionLocalOf { LightGaugeColors }
