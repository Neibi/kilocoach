// Diese Testdatei prüft fanWedges aus WeekFan.kt (Winkelaufteilung des Wochenfächers) auf der JVM.
// Es gibt keine Eingaben von außen; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.ui.components

import org.junit.Test
import kotlin.test.assertEquals

class WeekFanTest {
    @Test fun siebenSegmenteAufHalbkreis() {
        val w = fanWedges(7)
        assertEquals(7, w.size)
        assertEquals(180f, w.first().startAngle - 1f, 1e-4f) // halbe Lücke vorn
        val last = w.last()
        assertEquals(360f, last.startAngle + last.sweepAngle + 1f, 1e-4f)
        assertEquals(w[0].sweepAngle, w[6].sweepAngle, 1e-6f)
    }

    @Test fun leereListe() = assertEquals(emptyList(), fanWedges(0))
}
