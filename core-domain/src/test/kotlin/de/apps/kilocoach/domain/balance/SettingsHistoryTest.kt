// Diese Testdatei prüft SettingsHistory.settingsAt: gültige Periode je Tag, Tag vor der ersten Periode, leere Liste.
// Sie sichert D-8 (vergangene Tage behalten ihre Periode) und die Unabhängigkeit von der Listenreihenfolge.
// Darauf baut ObserveDaySummaries auf.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsHistoryTest {
    private fun d(text: String) = LogicalDate.parse(text)
    private fun p(id: String, from: String, factor: Double, deficit: Int) =
        SettingsPeriod(id, Instant.EPOCH, d(from), factor, deficit)

    private val first = p("p1", "2026-06-01", 1.2, 300)
    private val second = p("p2", "2026-06-03", 1.3, 400)

    @Test fun `Periode mit groesstem validFrom kleiner gleich Datum`() {
        val periods = listOf(first, second)
        assertEquals(first, SettingsHistory.settingsAt(d("2026-06-02"), periods))
        assertEquals(second, SettingsHistory.settingsAt(d("2026-06-03"), periods))
        assertEquals(second, SettingsHistory.settingsAt(d("2026-07-01"), periods))
        assertEquals(first, SettingsHistory.settingsAt(d("2026-06-01"), periods))
    }

    @Test fun `Datum vor allen Perioden liefert die fruehste`() {
        assertEquals(first, SettingsHistory.settingsAt(d("2026-05-30"), listOf(first, second)))
    }

    @Test fun `leere Liste liefert null`() {
        assertNull(SettingsHistory.settingsAt(d("2026-06-01"), emptyList()))
    }

    @Test fun `Reihenfolge der Liste ist egal`() {
        val reversed = listOf(second, first)
        assertEquals(first, SettingsHistory.settingsAt(d("2026-06-02"), reversed))
        assertEquals(second, SettingsHistory.settingsAt(d("2026-06-03"), reversed))
        assertEquals(first, SettingsHistory.settingsAt(d("2026-05-30"), reversed))
    }
}
