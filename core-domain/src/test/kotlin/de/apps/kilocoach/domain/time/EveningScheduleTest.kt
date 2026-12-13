// Diese Testdatei prüft EveningSchedule.nextTrigger: Grenzfälle um 22:00, beide Zeitumstellungen 2026, andere Zone, andere Uhrzeit.
// Eingaben sind feste Instants; die Erwartungen stammen aus den Testfällen von Aufgabe 18.
// Sie sichert die Berechnung ab, auf der der EveningAlarmScheduler (notifications) aufbaut.
package de.apps.kilocoach.domain.time

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EveningScheduleTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private fun next(now: String, zone: ZoneId = berlin, time: LocalTime = EveningSchedule.EVENING_TIME) =
        EveningSchedule.nextTrigger(Instant.parse(now), zone, time)

    @Test fun `eine Sekunde vor 22 Uhr plant heute`() =
        assertEquals(Instant.parse("2026-12-03T21:00:00Z"), next("2026-12-03T20:59:59Z"))

    @Test fun `genau 22 Uhr plant morgen`() =
        assertEquals(Instant.parse("2026-12-04T21:00:00Z"), next("2026-12-03T21:00:00Z"))

    @Test fun `Sommerzeit beginnt in der Nacht`() =
        assertEquals(Instant.parse("2026-03-29T20:00:00Z"), next("2026-03-28T21:30:00Z"))

    @Test fun `Rueckstellung in der Nacht`() =
        assertEquals(Instant.parse("2026-10-25T21:00:00Z"), next("2026-10-24T21:00:00Z"))

    @Test fun `andere Zone ergibt andere Zeit`() {
        val ny = ZoneId.of("America/New_York")
        assertEquals(Instant.parse("2026-12-04T03:00:00Z"), next("2026-12-03T12:00:00Z", ny))
        assertEquals(Instant.parse("2026-12-03T21:00:00Z"), next("2026-12-03T12:00:00Z", berlin))
    }

    @Test fun `eingestellte Uhrzeit wird verwendet`() =
        assertEquals(Instant.parse("2026-12-03T17:30:00Z"), next("2026-12-03T12:00:00Z", time = LocalTime.of(18, 30)))

    @Test fun `erlaubter Bereich 12 bis 23_59`() {
        assertTrue(EveningSchedule.isAllowed(LocalTime.of(12, 0)))
        assertTrue(EveningSchedule.isAllowed(LocalTime.of(23, 59)))
        assertFalse(EveningSchedule.isAllowed(LocalTime.of(11, 59)))
        assertFalse(EveningSchedule.isAllowed(LocalTime.MIDNIGHT))
        assertEquals(LocalTime.of(12, 0), EveningSchedule.coerce(LocalTime.of(3, 0)))
        assertEquals(LocalTime.of(23, 59), EveningSchedule.coerce(LocalTime.of(23, 59, 30)))
    }
}
