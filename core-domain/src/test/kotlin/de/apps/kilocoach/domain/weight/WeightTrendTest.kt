// Diese Testdatei prüft WeightTrend: EWMA-Reihe, Trendgewicht am Tag und Wochenveränderung.
// Eingaben und Erwartungen stammen aus der Testtabelle in Aufgabe 03; die Erwartungswerte stehen als Literale mit Toleranz 1e-6.
// Sie sichert [G2], [G3] und [P2], auf die Tageszusammenfassung (04a/04b) und die Gewichtsansicht (19) aufbauen.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WeightTrendTest {
    private val delta = 1e-6
    private val base = LogicalDate.parse("2026-01-01")

    private fun day(n: Long) = base.plusDays(n)

    private fun m(dayNr: Long, kg: Double, minute: Long = 0) = WeightMeasurement(
        id = "m-$dayNr-$kg-$minute",
        updatedAt = Instant.EPOCH,
        logicalDate = day(dayNr),
        timestamp = Instant.parse("2026-01-01T08:00:00Z").plusSeconds((dayNr * 24 * 60 + minute) * 60),
        kg = kg,
    )

    @Test fun `keine Messungen ergeben null und leere Reihe`() {
        assertNull(WeightTrend.trendAt(day(0), emptyList<WeightMeasurement>()))
        assertEquals(emptyList(), WeightTrend.series(emptyList()))
    }

    @Test fun `Einzelmessung gilt bis zum letzten Wert`() {
        val list = listOf(m(0, 80.0))
        assertEquals(80.0, WeightTrend.trendAt(day(0), list)!!, delta)
        assertEquals(80.0, WeightTrend.trendAt(day(5), list)!!, delta)
    }

    @Test fun `konstantes Gewicht bleibt konstant`() {
        val list = listOf(m(0, 80.0), m(1, 80.0), m(2, 80.0))
        assertEquals(80.0, WeightTrend.trendAt(day(2), list)!!, delta)
    }

    @Test fun `Luecke von 2 Tagen`() {
        // α = 1 − 0,9² = 0,19; T = 80 + 0,19·(79 − 80)
        assertEquals(79.81, WeightTrend.trendAt(day(2), listOf(m(0, 80.0), m(2, 79.0)))!!, delta)
    }

    @Test fun `dritte Messung am Folgetag`() {
        // α = 0,1; T = 79,81 + 0,1·(79,5 − 79,81)
        assertEquals(79.779, WeightTrend.trendAt(day(3), listOf(m(0, 80.0), m(2, 79.0), m(3, 79.5)))!!, delta)
    }

    @Test fun `Sprung wird gedaempft`() {
        // α = 0,1; T = 80 + 0,1·(90 − 80)
        assertEquals(81.0, WeightTrend.trendAt(day(1), listOf(m(0, 80.0), m(1, 90.0)))!!, delta)
    }

    @Test fun `unregelmaessige Abstaende`() {
        // 0,9⁷ = 0,4782969; α = 0,5217031; T = 80 + 0,5217031·(78 − 80)
        assertEquals(78.956594, WeightTrend.trendAt(day(7), listOf(m(0, 80.0), m(7, 78.0)))!!, delta)
    }

    @Test fun `zwei Messungen am selben Tag werden gemittelt`() {
        // Tagesmittel (79,0 + 79,4)/2 = 79,2; α = 0,19; T = 80 + 0,19·(79,2 − 80)
        val list = listOf(m(0, 80.0), m(2, 79.0, 0), m(2, 79.4, 10))
        assertEquals(79.848, WeightTrend.trendAt(day(2), list)!!, delta)
        assertEquals(2, WeightTrend.series(list).size)
    }

    @Test fun `zwei Messungen am ersten Tag ergeben T0 als Mittel`() {
        // T₀ = (80,0 + 81,0)/2
        assertEquals(80.5, WeightTrend.trendAt(day(0), listOf(m(0, 80.0, 0), m(0, 81.0, 5)))!!, delta)
    }

    @Test fun `vor der ersten Messung gilt der Wert der ersten Messung`() {
        assertEquals(80.0, WeightTrend.trendAt(day(2), listOf(m(5, 80.0), m(6, 79.0)))!!, delta)
    }

    @Test fun `Gruppierung nach logicalDate statt Zeitstempel`() {
        // Zeitstempel um 01:00 des Folgetags gehört logisch noch zum Tag 0 (Mittel 80,5)
        val late = WeightMeasurement("x", Instant.EPOCH, day(0), Instant.parse("2026-01-02T00:00:00Z"), 81.0)
        val list = listOf(m(0, 80.0), late)
        assertEquals(1, WeightTrend.series(list).size)
        assertEquals(80.5, WeightTrend.trendAt(day(0), list)!!, delta)
    }

    @Test fun `Wochenveraenderung ueber 14 Tage`() {
        // 0,9¹⁴ = 0,228768; Trend(14) = 80 − (1 − 0,228768) = 79,228768; Trend(0) = 80; (79,228768 − 80)/2
        assertEquals(-0.385616, WeightTrend.weeklyChangeKg(day(14), listOf(m(0, 80.0), m(14, 79.0)))!!, delta)
    }

    @Test fun `Wochenveraenderung null bei weniger als 14 Tagen Historie`() {
        assertNull(WeightTrend.weeklyChangeKg(day(10), listOf(m(5, 80.0))))
    }

    @Test fun `Wochenveraenderung Grenze 13 und 14 Tage`() {
        val list = listOf(m(0, 80.0))
        assertNull(WeightTrend.weeklyChangeKg(day(13), list))
        // konstantes Gewicht: (80 − 80)/2
        assertEquals(0.0, WeightTrend.weeklyChangeKg(day(14), list)!!, delta)
    }

    @Test fun `Wochenveraenderung null ohne Messungen und vor der ersten Messung`() {
        assertNull(WeightTrend.weeklyChangeKg(day(14), emptyList()))
        assertNull(WeightTrend.weeklyChangeKg(day(0), listOf(m(5, 80.0))))
    }

    @Test fun `unsortierte Eingabe ergibt dasselbe wie sortierte`() {
        val sorted = listOf(m(0, 80.0), m(2, 79.0), m(3, 79.5))
        val shuffled = listOf(m(3, 79.5), m(0, 80.0), m(2, 79.0))
        assertEquals(WeightTrend.series(sorted), WeightTrend.series(shuffled))
        // α = 0,1; T = 79,81 + 0,1·(79,5 − 79,81)
        assertEquals(79.779, WeightTrend.series(shuffled).last().trendKg, delta)
    }

    @Test fun `spaetere Messungen werden ignoriert`() {
        val list = listOf(m(0, 80.0), m(14, 79.0), m(20, 100.0))
        // wie ohne Tag 20: Trend(14) = 79,228768
        assertEquals(79.228768, WeightTrend.trendAt(day(14), list)!!, delta)
        // (79,228768 − 80)/2
        assertEquals(-0.385616, WeightTrend.weeklyChangeKg(day(14), list)!!, delta)
    }

    @Test fun `kg kleiner gleich 0 oder NaN wird abgelehnt`() {
        assertFailsWith<IllegalArgumentException> { WeightTrend.series(listOf(m(0, 0.0))) }
        assertFailsWith<IllegalArgumentException> { WeightTrend.series(listOf(m(0, -1.0))) }
        assertFailsWith<IllegalArgumentException> { WeightTrend.series(listOf(m(0, Double.NaN))) }
        assertFailsWith<IllegalArgumentException> { WeightTrend.series(listOf(m(0, Double.POSITIVE_INFINITY))) }
    }

    @Test fun `trendAt auf vorberechneter Reihe gleicht trendAt auf Messungen`() {
        val list = listOf(m(2, 79.0), m(5, 78.0), m(9, 81.0))
        val series = WeightTrend.series(list)
        for (n in -3L..12L) {
            assertEquals(WeightTrend.trendAt(day(n), list), WeightTrend.trendAt(day(n), series), "Tag $n")
        }
        assertNull(WeightTrend.trendAt(day(0), emptyList<TrendPoint>()))
    }
}
