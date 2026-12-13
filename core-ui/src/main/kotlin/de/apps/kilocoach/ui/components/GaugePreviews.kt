// Diese Datei enthält die @Preview-Funktionen für DayRainbow und WeekFan in Android Studio, jeweils hell und dunkel.
// Sie dient nur der Sichtprüfung mit Beispielwerten und wird in der App nicht verwendet.
package de.apps.kilocoach.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.theme.KilocoachTheme
import de.apps.kilocoach.ui.theme.LocalStatusColors

@Composable
private fun GaugeRow() {
    KilocoachTheme {
        Surface {
            val status = LocalStatusColors.current
            val days = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
            val segments = days.mapIndexed { i, label ->
                when (i) {
                    0 -> FanSegment(label, status.deficit, 0.6f, outlined = false, highlighted = false)
                    1 -> FanSegment(label, status.surplus, 0.3f, outlined = false, highlighted = false)
                    2 -> FanSegment(label, status.muted, 1f, outlined = false, highlighted = false)
                    3 -> FanSegment(label, status.deficit, 0.4f, outlined = false, highlighted = true)
                    else -> FanSegment(label, null, 0f, outlined = true, highlighted = false)
                }
            }
            Row(Modifier.width(412.dp).padding(16.dp)) {
                WeekFan(segments, "⌀ −320", "KW 50 · 3 von 4 Tagen", "Vorschau", Modifier.weight(0.6f))
                DayRainbow(2500, 2300, 400, 200, status.surplus, Modifier.weight(0.4f))
            }
        }
    }
}

@Preview(name = "Bögen hell", showBackground = true)
@Preview(name = "Bögen dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Bögen Schrift 1,5", fontScale = 1.5f, showBackground = true)
@Composable
private fun GaugePreview() = GaugeRow()
