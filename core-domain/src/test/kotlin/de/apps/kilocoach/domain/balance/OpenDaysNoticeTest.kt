// Diese Testdatei prüft OpenDaysNotice.openPastDays mit den Zeilen der Testtabelle aus Aufgabe 15.
// Sie sichert das 7-Tage-Fenster, die Grenze am Starttag, den Ausschluss von heute und die aufsteigende Reihenfolge.
// Darauf baut der Hinweis „offene Vortage“ im Dashboard auf.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class OpenDaysNoticeTest {
    private fun d(text: String) = LogicalDate.parse(text)

    private fun day(date: String, status: DayStatus) = DaySummary(
        date = d(date), trendKg = 80.0, bmr = 1730.0, baseFactor = 1.2, targetDeficit = 300, activityKcal = 0.0,
        tdee = 2076, intakeKcal = 1800, minIntake = 1530, balance = -276, status = status,
    )

    private fun range(from: String, to: String, open: Set<String>): List<DaySummary> {
        val result = mutableListOf<DaySummary>()
        var date = d(from)
        while (date <= d(to)) {
            result += day(date.toString(), if (date.toString() in open) DayStatus.OPEN else DayStatus.CLOSED)
            date = date.plusDays(1)
        }
        return result
    }

    @Test fun `Fenster 06-03 bis 06-09 liefert die offenen Tage aufsteigend`() {
        val summaries = range("2026-06-03", "2026-06-10", setOf("2026-06-05", "2026-06-03"))
        assertEquals(
            listOf(d("2026-06-03"), d("2026-06-05")),
            OpenDaysNotice.openPastDays(summaries.reversed(), d("2026-06-10"), d("2026-06-01")),
        )
    }

    @Test fun `Tage vor dem Starttag zaehlen nicht`() {
        val summaries = range("2026-06-07", "2026-06-10", setOf("2026-06-07", "2026-06-08"))
        assertEquals(listOf(d("2026-06-08")), OpenDaysNotice.openPastDays(summaries, d("2026-06-10"), d("2026-06-08")))
    }

    @Test fun `offener Tag ausserhalb des Fensters ergibt leer`() {
        val summaries = range("2026-06-02", "2026-06-10", setOf("2026-06-02"))
        assertEquals(emptyList(), OpenDaysNotice.openPastDays(summaries, d("2026-06-10"), d("2026-06-01")))
    }

    @Test fun `heute zaehlt nie, auch wenn offen`() {
        val summaries = range("2026-06-03", "2026-06-10", setOf("2026-06-10"))
        assertEquals(emptyList(), OpenDaysNotice.openPastDays(summaries, d("2026-06-10"), d("2026-06-01")))
    }

    @Test fun `genau today minus 7 liegt noch im Fenster`() {
        val summaries = range("2026-06-03", "2026-06-10", setOf("2026-06-03"))
        assertEquals(listOf(d("2026-06-03")), OpenDaysNotice.openPastDays(summaries, d("2026-06-10"), d("2026-06-01")))
    }
}
