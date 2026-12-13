// Diese Testdatei prüft die Mapper-Funktion buildDashboardState mit den Zeilen der Testtabelle aus Aufgabe 15 (Mann, 80 kg, Faktor 1,2, Zieldefizit 300).
// Sie sichert Bilanz, gerundete Aktivität, Leerzustand, die Vortage ohne Einträge (nicht heute, nicht vor dem Start) den Zustand ohne Tageswerte die Wochenwerte und die Tageszellen der laufenden Woche für den Fächer.
// Die Eingaben sind handgebaute DaySummary-Werte, es gibt keine Fakes.
package de.apps.kilocoach.dashboard

import de.apps.kilocoach.dashboard.weeks.DayCellKind
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.time.LogicalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DashboardUiStateTest {
    private val today = LogicalDate.parse("2026-06-10")

    private fun day(
        date: LogicalDate = today,
        tdee: Int = 2328,
        intake: Int = 1900,
        activity: Double = 252.29,
        status: DayStatus = DayStatus.OPEN,
    ) = DaySummary(date, 80.0, 1730.0, 1.2, 300, activity, tdee, intake, 1530, intake - tdee, status)

    private fun content(summaries: List<DaySummary>) =
        assertIs<DashboardUiState.Content>(buildDashboardState(summaries, today))

    @Test fun `Zufuhr 1900 ergibt Bilanz minus 428 und gerundete Aktivitaet`() {
        val state = content(listOf(day()))
        assertEquals(252, state.activityKcal)
        assertEquals(300, state.targetDeficit)
        assertEquals(-428, state.balanceKcal)
        assertEquals(1900, state.intakeKcal)
        assertEquals(2328, state.tdeeKcal)
        assertFalse(state.nothingLogged)
    }

    @Test fun `leerer Tag ergibt Bilanz minus 2076 und Noch nichts erfasst`() {
        val state = content(listOf(day(tdee = 2076, intake = 0, activity = 0.0)))
        assertEquals(-2076, state.balanceKcal)
        assertTrue(state.nothingLogged)
    }

    @Test fun `nur Aktivitaet ist nicht leer`() {
        assertFalse(content(listOf(day(intake = 0, activity = 100.0))).nothingLogged)
    }

    @Test fun `Vortage ohne Eintraege aufsteigend, heute und CLOSED ausgenommen`() {
        val summaries = listOf(
            day(today.minusDays(5), status = DayStatus.OPEN),
            day(today.minusDays(7), status = DayStatus.OPEN),
            day(today.minusDays(3), status = DayStatus.CLOSED),
            day(today),
        )
        assertEquals(listOf(today.minusDays(7), today.minusDays(5)), content(summaries).openDays)
    }

    @Test fun `Tage vor dem Starttag erscheinen nicht, weil ObserveDaySummaries sie nicht liefert`() {
        val start = today.minusDays(2)
        val summaries = listOf(day(start, status = DayStatus.OPEN), day(start.plusDays(1), status = DayStatus.CLOSED), day(today))
        assertEquals(listOf(start), content(summaries).openDays)
    }

    @Test fun `ohne Tageswerte fuer heute ist der Zustand Loading`() {
        assertEquals(DashboardUiState.Loading, buildDashboardState(emptyList(), today))
        assertEquals(DashboardUiState.Loading, buildDashboardState(listOf(day(today.minusDays(1))), today))
    }

    @Test fun `Karte Diese Woche bekommt die laufende Woche aus dem WeekAggregator`() {
        // 2026-06-10 ist ein Mittwoch; Mo −150, Di −120 geschlossen, heute offen.
        val monday = today.minusDays(2)
        val summaries = listOf(
            day(monday, intake = 0, status = DayStatus.CLOSED).copy(balance = -150),
            day(monday.plusDays(1), intake = 0, status = DayStatus.CLOSED).copy(balance = -120),
            day(today),
        )
        val week = content(summaries).week
        assertEquals(2, week.closedDays)
        assertEquals(3, week.daysInWeek)
        assertFalse(week.enoughData)
        assertEquals(null, week.avgBalance)
    }

    @Test fun `Wochenzellen Mo bis So, heute leer, Vortag mit Zahl`() {
        // 2026-06-10 = Mittwoch
        val monday = today.minusDays(2)
        val summaries = listOf(
            day(monday, status = DayStatus.CLOSED).copy(balance = -300),
            day(today),
        )
        val cells = content(summaries).weekCells
        assertEquals(7, cells.size)
        assertEquals(monday, cells[0].date)
        assertEquals(DayCellKind.DEFICIT, cells[0].kind)
        assertEquals(-300, cells[0].kcal)
        assertEquals(DayCellKind.OPEN_PAST, cells[1].kind) // Di fehlt in der Liste
        assertEquals(DayCellKind.EMPTY, cells[2].kind) // heute
        assertEquals(DayCellKind.EMPTY, cells[6].kind)
    }
}
