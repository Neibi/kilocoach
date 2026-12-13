// Diese Testdatei prüft WeekAggregator mit direkt gebauten DaySummary-Werten (Kontrollbeispiel [T9], Teilwochen, Rundung).
// Die Woche 2026-06-01..06-07 (ISO-Woche 23) dient als Referenz; Start und heute variieren je Test.
// Sie sichert [T3], [T7], D-15 und D-24.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekAggregatorTest {
    private fun d(text: String) = LogicalDate.parse(text)
    private val week = LogicalWeek.weekOf(d("2026-06-01"))
    private val monday = d("2026-06-01")
    private val sunday = d("2026-06-07")

    private fun day(date: String, balance: Int, status: DayStatus = DayStatus.CLOSED) = DaySummary(
        date = d(date), trendKg = 80.0, bmr = 1730.0, baseFactor = 1.2, targetDeficit = 300, activityKcal = 0.0,
        tdee = 2076, intakeKcal = 2076 + balance, minIntake = 1530, balance = balance, status = status,
    )

    @Test fun `T9 Kontrollbeispiel`() {
        val days = listOf(
            day("2026-06-01", -150), day("2026-06-02", -120), day("2026-06-03", 30),
            day("2026-06-04", 500, DayStatus.OPEN), day("2026-06-05", -900, DayStatus.INVALID),
        )
        val s = WeekAggregator.summarize(week, days, monday, sunday)
        assertEquals(7, s.daysInWeek)
        assertEquals(3, s.closedDays)
        assertTrue(s.enoughData)
        assertEquals(-80, s.avgBalance)
        assertEquals(-240, s.sumBalance)
        assertEquals(week, s.week)
    }

    @Test fun `heute nach der Woche zaehlt weiter 7 Tage`() {
        assertEquals(7, WeekAggregator.summarize(week, emptyList(), monday, d("2026-06-20")).daysInWeek)
    }

    @Test fun `nur 2 CLOSED Tage ergeben zu wenig Daten`() {
        val s = WeekAggregator.summarize(week, listOf(day("2026-06-01", -100), day("2026-06-02", -200)), monday, sunday)
        assertEquals(2, s.closedDays)
        assertFalse(s.enoughData)
        assertNull(s.avgBalance)
        assertNull(s.sumBalance)
    }

    @Test fun `Summe -402 ueber 4 Tage ergibt Durchschnitt -100`() {
        val days = listOf(day("2026-06-01", -100), day("2026-06-02", -100), day("2026-06-03", -100), day("2026-06-04", -102))
        val s = WeekAggregator.summarize(week, days, monday, sunday)
        assertEquals(-402, s.sumBalance)
        assertEquals(-100, s.avgBalance)
    }

    @Test fun `Start Mittwoch ergibt n 5`() {
        val s = WeekAggregator.summarize(week, emptyList(), d("2026-06-03"), sunday)
        assertEquals(5, s.daysInWeek)
        assertEquals(0, s.closedDays)
    }

    @Test fun `laufende Woche zaehlt nur bis heute`() {
        assertEquals(4, WeekAggregator.summarize(week, emptyList(), monday, d("2026-06-04")).daysInWeek)
    }

    @Test fun `Start Mittwoch und heute Donnerstag ergibt n 2`() {
        assertEquals(2, WeekAggregator.summarize(week, emptyList(), d("2026-06-03"), d("2026-06-04")).daysInWeek)
    }

    @Test fun `Woche vor dem Start hat n 0`() {
        val s = WeekAggregator.summarize(week, listOf(day("2026-06-02", -100)), d("2026-06-08"), d("2026-06-14"))
        assertEquals(0, s.daysInWeek)
        assertEquals(0, s.closedDays)
        assertFalse(s.enoughData)
    }

    @Test fun `Woche nach heute hat n 0`() {
        assertEquals(0, WeekAggregator.summarize(week, emptyList(), d("2026-05-25"), d("2026-05-31")).daysInWeek)
    }

    @Test fun `Tage ausserhalb der Woche, vor Start und nach heute werden ignoriert`() {
        val days = listOf(
            day("2026-05-31", -100), day("2026-06-08", -100), // andere Woche
            day("2026-06-01", -100), // vor Start
            day("2026-06-03", -100), day("2026-06-04", -100), day("2026-06-05", -100),
            day("2026-06-06", -100), // nach heute
        )
        val s = WeekAggregator.summarize(week, days, d("2026-06-02"), d("2026-06-05"))
        assertEquals(3, s.closedDays)
        assertEquals(-300, s.sumBalance)
    }
}
