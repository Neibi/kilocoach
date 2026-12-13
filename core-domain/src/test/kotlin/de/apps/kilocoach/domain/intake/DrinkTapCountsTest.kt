// Diese Testdatei prüft DrinkTapCounts (D-101): Erhöhen, Normalisieren (Anzahl 1..999, ml > 0) und Abfragen der Klickzähler.
// Getestet wird domain/intake/DrinkTapCounts.kt; es sind keine Fakes nötig.
package de.apps.kilocoach.domain.intake

import kotlin.test.Test
import kotlin.test.assertEquals

class DrinkTapCountsTest {
    @Test fun addIncrements() {
        val one = DrinkTapCounts.add(emptyMap(), 500)
        assertEquals(mapOf(500 to 1), one)
        val two = DrinkTapCounts.add(one, 500)
        assertEquals(mapOf(500 to 2), two)
        assertEquals(mapOf(330 to 1, 500 to 2), DrinkTapCounts.add(two, 330))
    }

    @Test fun addCapsAtMaxAndIgnoresInvalidMl() {
        assertEquals(mapOf(500 to 999), DrinkTapCounts.add(mapOf(500 to 999), 500))
        assertEquals(mapOf(500 to 1), DrinkTapCounts.add(mapOf(500 to 1), 0))
    }

    @Test fun normalizeDropsInvalidAndCaps() {
        assertEquals(mapOf(200 to 999), DrinkTapCounts.normalize(mapOf(500 to 0, 330 to -1, 0 to 3, 200 to 1000)))
        assertEquals(emptyMap(), DrinkTapCounts.normalize(emptyMap()))
    }

    @Test fun countReturnsZeroWhenMissing() {
        assertEquals(2, DrinkTapCounts.count(mapOf(500 to 2), 500))
        assertEquals(0, DrinkTapCounts.count(mapOf(500 to 2), 330))
    }
}
