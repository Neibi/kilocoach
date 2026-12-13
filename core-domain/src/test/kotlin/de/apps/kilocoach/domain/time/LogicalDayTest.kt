// Diese Testdatei prüft LogicalDay und LogicalDate: 03:00-Wechsel, Jahreswechsel, Zeitumstellung und Collections.
// Eingaben sind feste Instants in Europe/Berlin, Erwartungen stammen aus der Tabelle in Aufgabe 01.
// Sie sichert die Regel [T1], auf die alle späteren Tagesberechnungen aufbauen.
package de.apps.kilocoach.domain.time

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogicalDayTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun local(text: String): Instant = LocalDateTime.parse(text).atZone(berlin).toInstant()

    private fun logical(instant: Instant) = LogicalDay.of(instant, berlin)

    private fun d(text: String) = LogicalDate.parse(text)

    @Test fun `02_59_59 gehoert zum Vortag`() = assertEquals(d("2026-06-09"), logical(local("2026-06-10T02:59:59")))

    @Test fun `03_00_00 beginnt den neuen Tag`() = assertEquals(d("2026-06-10"), logical(local("2026-06-10T03:00:00")))

    @Test fun `Mitternacht gehoert zum Vortag`() = assertEquals(d("2026-06-09"), logical(local("2026-06-10T00:00:00")))

    @Test fun `Jahreswechsel 01_00 am 1 Januar ist 31 Dezember`() =
        assertEquals(d("2025-12-31"), logical(local("2026-01-01T01:00:00")))

    @Test fun `Sommerzeit vor der Umstellung 01_59_59 MEZ`() =
        assertEquals(d("2026-03-28"), logical(Instant.parse("2026-03-29T00:59:59Z")))

    @Test fun `Sommerzeit 03_00 MESZ beginnt neuen Tag`() =
        assertEquals(d("2026-03-29"), logical(Instant.parse("2026-03-29T01:00:00Z")))

    @Test fun `Winterzeit doppelte Stunde gehoert komplett zum Vortag`() {
        listOf("2026-10-24T23:30:00Z", "2026-10-25T00:30:00Z", "2026-10-25T01:30:00Z").forEach {
            assertEquals(d("2026-10-24"), logical(Instant.parse(it)), it)
        }
    }

    @Test fun `Winterzeit 03_00 MEZ beginnt neuen Tag`() =
        assertEquals(d("2026-10-25"), logical(Instant.parse("2026-10-25T02:00:00Z")))

    @Test fun `nextBoundary am Sommerzeittag dauert 23 Stunden`() {
        val next = LogicalDay.nextBoundary(Instant.parse("2026-03-28T12:00:00Z"), berlin)
        assertEquals(Instant.parse("2026-03-29T01:00:00Z"), next)
    }

    @Test fun `nextBoundary am Winterzeittag dauert 25 Stunden`() {
        val next = LogicalDay.nextBoundary(Instant.parse("2026-10-24T12:00:00Z"), berlin)
        assertEquals(Instant.parse("2026-10-25T02:00:00Z"), next)
    }

    @Test fun `nextBoundary liegt strikt nach dem Instant`() {
        val boundary = local("2026-06-10T03:00:00")
        assertEquals(local("2026-06-11T03:00:00"), LogicalDay.nextBoundary(boundary, berlin))
        assertEquals(boundary, LogicalDay.nextBoundary(boundary.minusMillis(1), berlin))
    }

    @Test fun `nextBoundary nach Mitternacht liegt am selben Kalendertag`() =
        assertEquals(local("2026-06-10T03:00:00"), LogicalDay.nextBoundary(local("2026-06-10T00:30:00"), berlin))

    @Test fun `LogicalDate rechnet, vergleicht und formatiert`() {
        val date = d("2026-12-31")
        assertEquals(d("2027-01-01"), date.plusDays(1))
        assertEquals(d("2026-12-30"), date.minusDays(1))
        assertTrue(date < date.plusDays(1))
        assertEquals("2026-12-31", date.toString())
    }

    @Test fun `LogicalDate funktioniert in Set und Map`() {
        val set = setOf(d("2026-06-10"), d("2026-06-10"), d("2026-06-11"))
        assertEquals(2, set.size)
        assertTrue(d("2026-06-11") in set)
        val map = mapOf(d("2026-06-10") to "a")
        assertEquals("a", map[LogicalDate.parse("2026-06-10")])
        assertEquals(listOf(d("2026-06-09"), d("2026-06-10")), listOf(d("2026-06-10"), d("2026-06-09")).sorted())
    }

    @Test fun `startOf ist 03_00 Wanduhrzeit`() =
        assertEquals(local("2026-06-10T03:00:00"), LogicalDay.startOf(d("2026-06-10"), berlin))

    @Test fun `Tag der Zeitumstellung dauert 23 bzw 25 Stunden`() {
        fun hours(date: String) =
            java.time.Duration.between(LogicalDay.startOf(d(date), berlin), LogicalDay.startOf(d(date).plusDays(1), berlin)).toHours()
        assertEquals(23, hours("2026-03-28"))
        assertEquals(25, hours("2026-10-24"))
        assertEquals(24, hours("2026-06-10"))
    }
}
