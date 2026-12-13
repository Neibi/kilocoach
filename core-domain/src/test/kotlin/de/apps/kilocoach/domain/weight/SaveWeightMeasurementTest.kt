// Diese Testdatei prüft SaveWeightMeasurement und DeleteWeightMeasurement mit Fake-Repositories (Zone Europe/Berlin, Starttag 2026-11-20):
// Zeitstempel heute/Vortag (12:00), Ersetzen am Starttag, Bearbeiten, Datumsgrenzen, 01:30-Wechsel und die Sperre der Startmessung.
// Sie sichert die Akzeptanzkriterien 1 bis 3 der Aufgabe 19 und D-72.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SaveWeightMeasurementTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val start = LogicalDate.parse("2026-11-20")
    private val startInstant = Instant.parse("2026-11-20T08:00:00Z")
    private val startMeasurement = WeightMeasurement("m0", startInstant, start, startInstant, 80.0)
    private val weights = FakeWeightRepository(listOf(startMeasurement))
    private val settings = FakeSettingsRepository(AppSettings(startInstant, start, null, 1.0, 0.75, 1.25))
    private var ids = 0

    private fun save(at: String) =
        SaveWeightMeasurement(weights, settings, FixedClock(Instant.parse(at)), FixedZoneProvider(zone), newId = { "new${ids++}" })

    private val now = "2026-12-03T10:00:00Z" // 11:00 Berlin
    private val today = LogicalDate.parse("2026-12-03")

    @Test fun `heute nutzt die aktuelle Zeit und rundet`() = runTest {
        save(now)(today, 79.64)
        val m = weights.observeAll().first().first { it.id == "new0" }
        assertEquals(79.6, m.kg)
        assertEquals(Instant.parse(now), m.timestamp)
        assertEquals(today, m.logicalDate)
    }

    @Test fun `vergangener Tag bekommt 12 Uhr Ortszeit`() = runTest {
        save(now)(LogicalDate.parse("2026-12-01"), 79.0)
        val m = weights.observeAll().first().first { it.id == "new0" }
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), m.timestamp)
        assertEquals(LogicalDate.parse("2026-12-01"), m.logicalDate)
    }

    @Test fun `01 30 Berlin gehoert noch zum Vortag`() = runTest {
        val at = Instant.parse("2026-12-04T00:30:00Z") // 01:30 Berlin
        assertEquals(today, LogicalDay.of(at, zone))
        save("2026-12-04T00:30:00Z")(today, 79.0)
        assertEquals(at, weights.observeAll().first().first { it.id == "new0" }.timestamp)
        assertFailsWith<IllegalArgumentException> { save("2026-12-04T00:30:00Z")(LogicalDate.parse("2026-12-04"), 79.0) }
    }

    @Test fun `Starttag ersetzt die Startmessung`() = runTest {
        save("2026-11-20T10:00:00Z")(start, 79.0)
        val ms = weights.observeAll().first()
        assertEquals(1, ms.size)
        assertEquals("m0", ms[0].id)
        assertEquals(79.0, ms[0].kg)
        assertEquals(Instant.parse("2026-11-20T10:00:00Z"), ms[0].timestamp)
    }

    @Test fun `Starttag nachtraeglich ersetzt ebenfalls und bleibt eine Messung`() = runTest {
        save(now)(start, 78.0)
        val ms = weights.observeAll().first()
        assertEquals(listOf("m0"), ms.map { it.id })
        assertEquals(Instant.parse("2026-11-20T11:00:00Z"), ms[0].timestamp)
    }

    @Test fun `Bearbeiten aendert nur kg`() = runTest {
        save(now)(today, 79.0)
        save("2026-12-03T12:00:00Z")(LogicalDate.parse("2026-01-01"), 78.44, editId = "new0")
        val m = weights.observeAll().first().first { it.id == "new0" }
        assertEquals(78.4, m.kg)
        assertEquals(today, m.logicalDate)
        assertEquals(Instant.parse(now), m.timestamp)
        assertEquals(Instant.parse("2026-12-03T12:00:00Z"), m.updatedAt)
    }

    @Test fun `ungueltige Eingaben werfen`() = runTest {
        assertFailsWith<IllegalArgumentException> { save(now)(LogicalDate.parse("2026-11-19"), 79.0) }
        assertFailsWith<IllegalArgumentException> { save(now)(LogicalDate.parse("2026-12-04"), 79.0) }
        assertFailsWith<IllegalArgumentException> { save(now)(today, 29.9) }
        assertFailsWith<IllegalArgumentException> { save(now)(today, 79.0, editId = "unbekannt") }
        assertEquals(1, weights.observeAll().first().size)
    }

    @Test fun `Startmessung ist nicht loeschbar andere schon`() = runTest {
        save(now)(today, 79.0)
        val delete = DeleteWeightMeasurement(weights, settings)
        assertFailsWith<IllegalArgumentException> { delete("m0") }
        assertFalse(DeleteWeightMeasurement.canDelete(startMeasurement, start))
        val deleted = delete("new0")
        assertEquals(79.0, deleted.kg)
        assertEquals(listOf("m0"), weights.observeAll().first().map { it.id })
        assertTrue(DeleteWeightMeasurement.canDelete(deleted, start))
    }
}
