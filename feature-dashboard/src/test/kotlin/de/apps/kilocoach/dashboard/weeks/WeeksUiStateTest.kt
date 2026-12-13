// Diese Testdatei prüft den Mapper buildWeeksState und formatWeekPeriod mit handgebauten DaySummary-Listen, die durch WeekAggregator und CumulativeBalance (core-domain) laufen.
// Sie deckt die Testfälle der Aufgabe 21 ab: Kontrollbeispiel [T9], 3 von 7, zu wenig Daten, Start am Donnerstag, kumuliert Soll/Ist/Differenz, Periodenwechsel,
// leere Historie sowie Formatierung (Minuszeichen U+2212, Tausenderpunkt). Aufgabe 30c ergänzt die Tagesleiste (Zellzustand je Kategorie, Grenzen −500/−501/−1/+1,
// Teilwoche, Antippbarkeit) und die Wochenplaketten (P1, P4, P7, P8, W5/W6, laufende Woche). Rechnungen selbst werden in core-domain getestet.
package de.apps.kilocoach.dashboard.weeks

import de.apps.kilocoach.domain.balance.CumulativeBalance
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.balance.WeekAggregator
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import de.apps.kilocoach.ui.format.formatKcal
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeeksUiStateTest {
    // 2026-11-23 ist ein Montag.
    private val mon = LogicalDate.parse("2026-11-23")

    private fun day(date: LogicalDate, balance: Int, status: DayStatus = DayStatus.CLOSED, deficit: Int = 300) =
        DaySummary(date, 80.0, 1730.0, 1.2, deficit, 0.0, 2076, 2076 + balance, 1530, balance, status)

    private fun build(days: List<DaySummary>, start: LogicalDate, today: LogicalDate): WeeksUiState.Content {
        val first = LogicalWeek.weekOf(start)
        val last = LogicalWeek.weekOf(today)
        val weeks = generateSequence(first) { w -> LogicalWeek.weekOf(LogicalWeek.firstDay(w).plusDays(7)) }
            .takeWhile { it <= last }.toList()
            .map { WeekAggregator.summarize(it, days, start, today) }
        return buildWeeksState(weeks, CumulativeBalance.of(days.filter { it.date in start..today }), start, today, days)
    }

    private val three = listOf(
        day(mon, -150), day(mon.plusDays(1), -120), day(mon.plusDays(2), 30),
    )

    @Test fun `T9 laufende Woche heute Mittwoch zeigt Durchschnitt -80 Summe -240 und 3 von 3`() {
        val s = build(three, mon, mon.plusDays(2)).weeks.single().summary
        assertEquals(-80, s.avgBalance)
        assertEquals(-240, s.sumBalance)
        assertEquals(3, s.closedDays)
        assertEquals(3, s.daysInWeek)
        assertTrue(s.enoughData)
    }

    @Test fun `vergangene volle Woche mit 3 gueltigen und 4 offenen Tagen zeigt 3 von 7`() {
        val days = three + (3..6).map { day(mon.plusDays(it.toLong()), 0, DayStatus.OPEN) }
        val state = build(days, mon, mon.plusDays(10))
        assertEquals(2, state.weeks.size)
        val old = state.weeks.last() // neueste zuerst
        assertEquals(3, old.summary.closedDays)
        assertEquals(7, old.summary.daysInWeek)
        assertEquals(-80, old.summary.avgBalance)
        assertEquals("Mo 23.11. – So 29.11.", formatWeekPeriod(old.from, old.to))
    }

    @Test fun `zwei gueltige und ein ungueltiger Tag ergeben zu wenig Daten`() {
        val days = three.take(2) + day(mon.plusDays(2), 0, DayStatus.INVALID)
        val s = build(days, mon, mon.plusDays(8)).weeks.last().summary
        assertFalse(s.enoughData)
        assertEquals(2, s.closedDays)
        assertEquals(7, s.daysInWeek)
        assertNull(s.avgBalance)
        assertNull(s.sumBalance)
    }

    @Test fun `Start am Donnerstag ergibt 4 Tage und der Zeitraum beginnt am Starttag`() {
        val start = mon.plusDays(3)
        val state = build(listOf(day(start, -100)), start, mon.plusDays(10))
        val first = state.weeks.last()
        assertEquals(4, first.summary.daysInWeek)
        assertEquals("Do 26.11. – So 29.11.", formatWeekPeriod(first.from, first.to))
    }

    @Test fun `laufende Woche endet im Zeitraum bei heute und steht oben`() {
        val state = build(three, mon, mon.plusDays(9)) // Mittwoch der Folgewoche
        assertEquals("Mo 30.11. – Mi 02.12.", state.weeks.first().let { formatWeekPeriod(it.from, it.to) })
    }

    @Test fun `kumuliert Soll -900 Ist -240 Differenz +660`() {
        val c = build(three, mon, mon.plusDays(3)).cumulative
        assertEquals(3, c.closedDays)
        assertEquals(-900, c.soll)
        assertEquals(-240, c.ist)
        assertEquals(660, c.differenz)
    }

    @Test fun `Periodenwechsel des Zieldefizits ergibt Soll -1000`() {
        val days = listOf(day(mon, -150), day(mon.plusDays(1), -120, deficit = 300), day(mon.plusDays(2), 30, deficit = 400))
        assertEquals(-1000, build(days, mon, mon.plusDays(3)).cumulative.soll)
    }

    @Test fun `leere Historie ergibt keine abgeschlossenen Tage ohne Division durch 0`() {
        val c = build(listOf(day(mon, 0, DayStatus.OPEN)), mon, mon).cumulative
        assertEquals(0, c.closedDays)
        assertEquals(0, c.differenz)
        assertNull(c.avgBalance)
    }

    @Test fun `Formatierung mit Minuszeichen und Tausenderpunkt`() {
        assertEquals("−80 kcal", formatKcal(-80, signed = true))
        assertEquals("−1.250 kcal", formatKcal(-1250, signed = true))
        assertEquals("+660 kcal", formatKcal(660, signed = true))
        assertEquals('−', formatKcal(-80).first())
    }

    // --- Aufgabe 30c: Tagesleiste und Wochenplaketten ---

    private fun cells(days: List<DaySummary>, start: LogicalDate, today: LogicalDate, weekIndexFromNewest: Int = 0) =
        build(days, start, today).weeks[weekIndexFromNewest].days

    @Test fun `Beispielwoche Ziel 300 ergibt die sieben Zellen laut Konzept`() {
        val days = listOf(
            day(mon, -150), day(mon.plusDays(1), 320), day(mon.plusDays(2), 0), day(mon.plusDays(3), -650),
            day(mon.plusDays(4), -900, DayStatus.INVALID), day(mon.plusDays(5), 0, DayStatus.OPEN),
        )
        val c = cells(days, mon, mon.plusDays(6))
        assertEquals(7, c.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), c.map { it.weekday })
        assertEquals(
            listOf(
                DayCellKind.DEFICIT, DayCellKind.SURPLUS, DayCellKind.BALANCED, DayCellKind.VERY_LARGE_DEFICIT,
                DayCellKind.INVALID, DayCellKind.OPEN_PAST, DayCellKind.EMPTY,
            ),
            c.map { it.kind },
        )
        assertEquals(listOf(-150, 320, 0, -650, -900, 0, 0), c.map { it.kcal })
    }

    @Test fun `Zellgrenzen minus 500 gruen, minus 501 grau, minus 1 gruen, plus 1 rot`() {
        fun kind(balance: Int) = cells(listOf(day(mon, balance)), mon, mon.plusDays(1)).first().kind
        assertEquals(DayCellKind.DEFICIT, kind(-500))
        assertEquals(DayCellKind.VERY_LARGE_DEFICIT, kind(-501))
        assertEquals(DayCellKind.DEFICIT, kind(-1))
        assertEquals(DayCellKind.SURPLUS, kind(1))
        assertEquals(DayCellKind.SURPLUS, kind(201))
        assertEquals(DayCellKind.BALANCED, kind(0))
    }

    @Test fun `erste Woche ab Donnerstag zeigt Montag bis Mittwoch leer und nicht antippbar`() {
        val start = mon.plusDays(3)
        val c = cells(listOf(day(start, -100), day(start.plusDays(1), 50)), start, start.plusDays(3)) // heute Sonntag
        assertEquals(listOf(DayCellKind.EMPTY, DayCellKind.EMPTY, DayCellKind.EMPTY), c.take(3).map { it.kind })
        assertEquals(listOf(false, false, false), c.take(3).map { it.tappable })
        assertEquals(listOf(DayCellKind.DEFICIT, DayCellKind.SURPLUS, DayCellKind.OPEN_PAST, DayCellKind.EMPTY), c.drop(3).map { it.kind })
    }

    @Test fun `antippbar sind Starttag bis gestern, heute und Zukunft nicht`() {
        val c = cells(listOf(day(mon, -100), day(mon.plusDays(1), -100)), mon, mon.plusDays(2)) // heute Mittwoch
        assertEquals(listOf(true, true, false, false, false, false, false), c.map { it.tappable })
        assertEquals(mon, c.first().date)
        assertEquals(mon.plusDays(6), c.last().date)
    }

    @Test fun `Wochenplaketten P7 leicht im Minus ohne Tagesziel, Woche noch nicht gepflegt`() {
        val b = build(three, mon, mon.plusDays(3)).weeks.single().badges
        assertTrue(b.slightlyNegative)
        assertEquals(0, b.goalDays)
        assertFalse(b.tended) // 3 von min(5, 7)
    }

    @Test fun `Wochenplaketten P4 nur 2 gueltige Tage ergeben kein Leicht im Minus`() {
        val b = build(three.take(2), mon, mon.plusDays(3)).weeks.single().badges
        assertFalse(b.slightlyNegative)
    }

    @Test fun `Wochenplaketten P8 zwei Tagesziel-Tage und Leicht im Minus`() {
        val days = listOf(day(mon, -261), day(mon.plusDays(1), -300), day(mon.plusDays(2), -100), day(mon.plusDays(3), -510))
        val w = build(days, mon, mon.plusDays(4)).weeks.single()
        assertEquals(2, w.badges.goalDays)
        assertEquals(-293, w.summary.avgBalance)
        assertTrue(w.badges.slightlyNegative)
    }

    @Test fun `Wochenplakette gepflegt bei abgelaufener erster Teilwoche W5 und W6, laufende Woche zaehlt bis gestern`() {
        val start = mon.plusDays(3) // Do, n = 4
        val full = (0..3).map { day(start.plusDays(it.toLong()), -100) }
        // heute Mo der Folgewoche: Do–So eingetragen, Woche abgelaufen
        assertTrue(build(full, start, mon.plusDays(7)).weeks.last().badges.tended)
        // heute So: Sonntag zählt noch nicht (W4)
        assertFalse(build(full.take(3), start, mon.plusDays(6)).weeks.single().badges.tended)
        val sat = mon.plusDays(5) // Start Sa, n = 2
        val two = listOf(day(sat, -100), day(sat.plusDays(1), -100))
        assertTrue(build(two, sat, mon.plusDays(7)).weeks.last().badges.tended)
        // laufende volle Woche: Mo–Fr eingetragen, heute Sa (W1)
        val fri = (0..4).map { day(mon.plusDays(it.toLong()), -100) }
        assertTrue(build(fri, mon, mon.plusDays(5)).weeks.single().badges.tended)
    }

    @Test fun `plus 80 und plus 320 haben beide einen roten Pfeil nach oben`() {
        val c = cells(listOf(day(mon, 80), day(mon.plusDays(1), 320)), mon, mon.plusDays(2))
        assertEquals(listOf(DayCellKind.SURPLUS, DayCellKind.SURPLUS), c.take(2).map { it.kind })
        assertEquals(listOf(80, 320), c.take(2).map { it.kcal })
    }

    @Test fun `Zellwert ohne Einheit mit Minuszeichen und Tausenderpunkt`() {
        assertEquals("−1.250", formatKcal(-1250, signed = true, includeUnit = false))
        assertEquals("+320", formatKcal(320, signed = true, includeUnit = false))
        assertEquals("−150 kcal", formatKcal(-150, signed = true))
    }

    @Test fun `Leiste aendert die Statistik nicht, T9 bleibt -80, -240, 3 von 3`() {
        val s = build(three, mon, mon.plusDays(2)).weeks.single().summary
        assertEquals(-80, s.avgBalance)
        assertEquals(-240, s.sumBalance)
        assertEquals(3, s.closedDays)
    }
}
