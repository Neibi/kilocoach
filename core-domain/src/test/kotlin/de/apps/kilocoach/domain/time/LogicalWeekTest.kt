// Diese Testdatei prüft LogicalWeek: ISO-Wochen, Wochenrand um 03:00, Jahreswechsel und Teilwochen.
// Eingaben sind lokale Zeiten in Europe/Berlin bzw. LogicalDate-Werte aus der Tabelle in Aufgabe 01.
// Sie sichert die Regel [T6], auf der die Wochenaggregation (Aufgabe 04) aufbaut.
package de.apps.kilocoach.domain.time

import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogicalWeekTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun d(text: String) = LogicalDate.parse(text)

    private fun logical(local: String) =
        LogicalDay.of(LocalDateTime.parse(local).atZone(berlin).toInstant(), berlin)

    @Test fun `Montag 02_59 gehoert noch zu Sonntag und Woche 22`() {
        val date = logical("2026-06-01T02:59:00")
        assertEquals(d("2026-05-31"), date)
        assertEquals(WeekId(2026, 22), LogicalWeek.weekOf(date))
    }

    @Test fun `Montag 03_00 beginnt Woche 23`() {
        val date = logical("2026-06-01T03:00:00")
        assertEquals(d("2026-06-01"), date)
        assertEquals(WeekId(2026, 23), LogicalWeek.weekOf(date))
    }

    @Test fun `Sonntag 02_30 ist logisch Samstag in Woche 22`() {
        val date = logical("2026-05-31T02:30:00")
        assertEquals(d("2026-05-30"), date)
        assertEquals(WeekId(2026, 22), LogicalWeek.weekOf(date))
    }

    @Test fun `Jahr 2026 hat Woche 53`() {
        assertEquals(WeekId(2026, 53), LogicalWeek.weekOf(d("2026-12-31")))
        assertEquals(WeekId(2026, 53), LogicalWeek.weekOf(d("2027-01-03")))
    }

    @Test fun `4 Januar 2027 ist Woche 1 von 2027`() = assertEquals(WeekId(2027, 1), LogicalWeek.weekOf(d("2027-01-04")))

    @Test fun `1 Januar 2026 ist Woche 1 von 2026`() = assertEquals(WeekId(2026, 1), LogicalWeek.weekOf(d("2026-01-01")))

    @Test fun `Wochenbasiertes Jahr weicht vom Kalenderjahr ab`() =
        assertEquals(WeekId(2020, 53), LogicalWeek.weekOf(d("2021-01-01")))

    @Test fun `firstDay und lastDay sind Montag und Sonntag`() {
        assertEquals(d("2026-06-01"), LogicalWeek.firstDay(WeekId(2026, 23)))
        assertEquals(d("2026-06-07"), LogicalWeek.lastDay(WeekId(2026, 23)))
        assertEquals(d("2026-12-28"), LogicalWeek.firstDay(WeekId(2026, 53)))
        assertEquals(d("2027-01-03"), LogicalWeek.lastDay(WeekId(2026, 53)))
        assertEquals(d("2026-12-29"), LogicalWeek.firstDay(WeekId(2026, 53)).plusDays(1))
        assertEquals(d("2026-01-05"), LogicalWeek.firstDay(WeekId(2026, 2)))
        assertEquals(d("2024-12-30"), LogicalWeek.firstDay(WeekId(2025, 1)))
    }

    @Test fun `Teilwoche ab Mittwoch hat 5 Tage`() {
        val days = LogicalWeek.daysInWeek(WeekId(2026, 23), d("2026-06-03"))
        assertEquals(5, days.size)
        assertEquals(d("2026-06-03"), days.first())
        assertEquals(d("2026-06-07"), days.last())
    }

    @Test fun `Start Montag ergibt 7 Tage, Start Sonntag 1 Tag`() {
        assertEquals(7, LogicalWeek.daysInWeek(WeekId(2026, 23), d("2026-06-01")).size)
        assertEquals(listOf(d("2026-06-07")), LogicalWeek.daysInWeek(WeekId(2026, 23), d("2026-06-07")))
    }

    @Test fun `Woche vor dem Start ist leer`() =
        assertTrue(LogicalWeek.daysInWeek(WeekId(2026, 22), d("2026-06-03")).isEmpty())

    @Test fun `Start vor der Woche liefert alle 7 Tage`() =
        assertEquals(7, LogicalWeek.daysInWeek(WeekId(2026, 23), d("2026-01-01")).size)

    @Test fun `WeekId ist sortierbar`() =
        assertEquals(
            listOf(WeekId(2026, 53), WeekId(2027, 1)),
            listOf(WeekId(2027, 1), WeekId(2026, 53)).sorted(),
        )

    @Test fun `Wochennummer seit Start zaehlt ISO-Wochen ab 1`() {
        assertEquals(1, LogicalWeek.numberSinceStart(d("2026-11-05"), d("2026-11-05")))
        assertEquals(1, LogicalWeek.numberSinceStart(d("2026-11-05"), d("2026-11-08"))) // Sonntag der Startwoche
        assertEquals(2, LogicalWeek.numberSinceStart(d("2026-11-05"), d("2026-11-09")))
        assertEquals(6, LogicalWeek.numberSinceStart(d("2026-11-05"), d("2026-12-11"))) // KW 45 -> KW 50
        assertEquals(9, LogicalWeek.numberSinceStart(d("2026-12-31"), d("2027-02-22"))) // über den Jahreswechsel
        assertEquals(1, LogicalWeek.numberSinceStart(d("2026-11-05"), d("2026-10-01")))
    }
}
