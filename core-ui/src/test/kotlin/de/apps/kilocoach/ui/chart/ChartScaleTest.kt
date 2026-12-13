// Diese Datei testet ChartScale auf der JVM: niceTicks (Tabelle aus Aufgabe 20, Entartung, Ticks-Obergrenze, Daten immer umfasst), safeRange und map.
// Gleitkommawerte werden mit Toleranz verglichen. Ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.ui.chart

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChartScaleTest {
    private fun assertTicks(expected: List<Double>, actual: List<Double>) {
        assertEquals(expected.size, actual.size, "Anzahl: $actual")
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 1e-9) }
    }

    @Test fun `78,2 bis 81,7 ergibt 78 bis 82`() {
        val axis = ChartScale.niceTicks(78.2, 81.7, 5)
        assertTicks(listOf(78.0, 79.0, 80.0, 81.0, 82.0), axis.ticks)
        assertEquals(78.0, axis.min, 1e-9)
        assertEquals(82.0, axis.max, 1e-9)
    }

    @Test fun `70 bis 90 ergibt Fuenferschritte`() {
        assertTicks(listOf(70.0, 75.0, 80.0, 85.0, 90.0), ChartScale.niceTicks(70.0, 90.0, 5).ticks)
    }

    @Test fun `gleiche Grenzen ergeben plus minus 1`() {
        val axis = ChartScale.niceTicks(80.0, 80.0, 5)
        assertTicks(listOf(79.0, 80.0, 81.0), axis.ticks)
        assertEquals(79.0, axis.min, 1e-9)
        assertEquals(81.0, axis.max, 1e-9)
    }

    @Test fun `Nachkommaschritte ohne Gleitkommarauschen`() {
        assertTicks(listOf(79.0, 79.5, 80.0, 80.5, 81.0), ChartScale.niceTicks(79.1, 80.9, 5).ticks)
        assertTicks(listOf(0.0, 0.1, 0.2, 0.3), ChartScale.niceTicks(0.0, 0.3, 5).ticks)
    }

    @Test fun `Achse umfasst die Daten und hat hoechstens maxTicks`() {
        var v = 0.3
        repeat(200) {
            val lo = 50 + (v * 7919) % 40
            val hi = lo + 0.1 + (v * 104729) % 25
            val axis = ChartScale.niceTicks(lo, hi, 5)
            assertTrue(axis.min <= lo + 1e-9 && axis.max >= hi - 1e-9, "$lo..$hi -> $axis")
            assertTrue(axis.ticks.size in 2..5, "$lo..$hi -> ${axis.ticks}")
            v += 0.37
        }
    }

    @Test fun `map und safeRange`() {
        assertEquals(200f, ChartScale.map(80.0, 78.0, 82.0, 400f))
        assertEquals(0f, ChartScale.map(78.0, 78.0, 82.0, 400f))
        assertEquals(200f, ChartScale.map(5.0, 5.0, 5.0, 400f)) // keine Division durch 0
        val r = ChartScale.safeRange(10.0, 10.0)
        assertEquals(9.0, r.start)
        assertEquals(11.0, r.endInclusive)
        assertEquals(1.0..2.0, ChartScale.safeRange(1.0, 2.0))
    }
}
