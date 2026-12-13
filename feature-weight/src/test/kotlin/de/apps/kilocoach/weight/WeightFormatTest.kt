// Diese Testdatei prüft die Anzeigeformate des Gewicht-Tabs: kg mit einer, kg/Woche mit zwei Nachkommastellen, Vorzeichen, „–“ und Datum.
// Sie sichert Akzeptanzkriterium 4 und 5 der Aufgabe 19.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.time.LogicalDate
import org.junit.Test
import kotlin.test.assertEquals

class WeightFormatTest {
    @Test fun `kg mit einer Nachkommastelle`() {
        assertEquals("79,6 kg", formatKg(79.6))
        assertEquals("80,0 kg", formatKg(80.0))
        assertEquals("79,6 kg", formatKg(79.64))
        assertEquals("–", formatKg(null))
    }

    @Test fun `Wochenveraenderung mit Vorzeichen`() {
        assertEquals("−0,40 kg/Woche", formatWeeklyChange(-0.40))
        assertEquals("+0,05 kg/Woche", formatWeeklyChange(0.05))
        assertEquals("0,00 kg/Woche", formatWeeklyChange(-0.004))
        assertEquals("0,00 kg/Woche", formatWeeklyChange(0.0))
        assertEquals("–", formatWeeklyChange(null))
    }

    @Test fun `Datum`() = assertEquals("03.12.2026", formatDate(LogicalDate.parse("2026-12-03")))
}
