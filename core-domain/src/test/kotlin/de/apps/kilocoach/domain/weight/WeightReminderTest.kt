// Diese Testdatei prüft WeightReminder (fällig ab 2 Tagen, ohne Messung zählt der Profiltag) und die Tageszahl für die Hinweiskarte.
// Sie sichert Akzeptanzkriterium 6 der Aufgabe 19 ([G1], D-29).
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeightReminderTest {
    private fun d(s: String) = LogicalDate.parse(s)
    private val today = d("2026-12-03")
    private val created = d("2026-11-30")

    @Test fun `zwei Tage ist faellig`() = assertTrue(WeightReminder.isDue(d("2026-12-01"), today, created))
    @Test fun `ein Tag ist nicht faellig`() = assertFalse(WeightReminder.isDue(d("2026-12-02"), today, created))
    @Test fun `heute gemessen ist nicht faellig`() = assertFalse(WeightReminder.isDue(today, today, created))
    @Test fun `ohne Messung zaehlt der Profiltag`() = assertTrue(WeightReminder.isDue(null, today, created))
    @Test fun `ohne Messung am Profiltag nicht faellig`() = assertFalse(WeightReminder.isDue(null, created, created))

    @Test fun `Tageszahl nur wenn faellig`() {
        assertEquals(2, WeightReminder.dueDays(d("2026-12-01"), today, created))
        assertEquals(3, WeightReminder.dueDays(null, today, created))
        assertNull(WeightReminder.dueDays(d("2026-12-02"), today, created))
    }
}
