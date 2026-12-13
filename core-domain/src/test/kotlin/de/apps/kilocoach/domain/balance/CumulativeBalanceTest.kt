// Diese Testdatei prüft CumulativeBalance mit direkt gebauten DaySummary-Werten.
// Sie sichert die Vorzeichen nach D-36, den Ausschluss von OPEN/INVALID [T3], den leeren Fall und die Rundung (D-15).
// Die Werte stammen aus dem Testfall der Aufgabe 04b.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CumulativeBalanceTest {
    private var counter = 0

    private fun day(balance: Int, deficit: Int, status: DayStatus = DayStatus.CLOSED) = DaySummary(
        date = LogicalDate.parse("2026-06-01").plusDays(counter++.toLong()), trendKg = 80.0, bmr = 1730.0, baseFactor = 1.2,
        targetDeficit = deficit, activityKcal = 0.0, tdee = 2076, intakeKcal = 2076 + balance, minIntake = 1530,
        balance = balance, status = status,
    )

    @Test fun `Soll Ist Differenz und Durchschnitt`() {
        val s = CumulativeBalance.of(listOf(day(-150, 300), day(-120, 300), day(30, 400)))
        assertEquals(3, s.closedDays)
        assertEquals(-1000, s.soll)
        assertEquals(-240, s.ist)
        assertEquals(760, s.differenz)
        assertEquals(-80, s.avgBalance)
    }

    @Test fun `OPEN und INVALID werden ignoriert`() {
        val s = CumulativeBalance.of(
            listOf(
                day(-150, 300), day(-120, 300), day(30, 400),
                day(500, 300, DayStatus.OPEN), day(-900, 300, DayStatus.INVALID),
            ),
        )
        assertEquals(CumulativeBalance.of(listOf(day(-150, 300), day(-120, 300), day(30, 400))), s)
    }

    @Test fun `leer ergibt Nullen und keinen Durchschnitt`() {
        assertEquals(CumulativeSummary(0, 0, 0, 0, null), CumulativeBalance.of(emptyList()))
        assertNull(CumulativeBalance.of(listOf(day(10, 300, DayStatus.OPEN))).avgBalance)
    }

    @Test fun `kein Minimum an Tagen`() {
        val s = CumulativeBalance.of(listOf(day(-500, 300)))
        assertEquals(1, s.closedDays)
        assertEquals(-500, s.avgBalance)
        assertEquals(-200, s.differenz)
    }

    @Test fun `Durchschnitt rundet mit roundToInt`() {
        assertEquals(-100, CumulativeBalance.of(listOf(day(-100, 0), day(-100, 0), day(-100, 0), day(-102, 0))).avgBalance)
        assertEquals(-33, CumulativeBalance.of(listOf(day(-100, 0), day(0, 0), day(0, 0))).avgBalance)
        assertEquals(34, CumulativeBalance.of(listOf(day(101, 0), day(0, 0), day(0, 0))).avgBalance)
    }
}
