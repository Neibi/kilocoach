// Diese Testdatei prüft rainbowSweeps aus DayRainbow.kt (Bogenanteile des Tagesregenbogens) auf der JVM.
// Es gibt keine Eingaben von außen; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.ui.components

import org.junit.Test
import kotlin.test.assertEquals

class DayRainbowTest {
    private fun check(intake: Int, tdee: Int, activity: Int, base: Float, act: Float, inTake: Float) {
        val s = rainbowSweeps(intake, tdee, activity)
        assertEquals(base, s.base, 1e-6f)
        assertEquals(act, s.activity, 1e-6f)
        assertEquals(inTake, s.intake, 1e-6f)
    }

    @Test fun defizit() = check(1500, 2000, 500, 0.75f, 0.25f, 0.75f)

    @Test fun ueberschussIntakeLaeuftWeiter() = check(2500, 2000, 500, 0.6f, 0.2f, 1f)

    @Test fun nullKcalZufuhr() = check(0, 2000, 0, 1f, 0f, 0f)

    @Test fun nichtsErfasstKeinVerbrauch() = check(0, 0, 0, 0f, 0f, 0f)

    @Test fun aktivitaetUeberVerbrauchWirdBegrenzt() = check(1000, 2000, 3000, 0f, 1f, 0.5f)

    @Test fun negativeAktivitaetWirdNull() = check(1000, 2000, -50, 1f, 0f, 0.5f)

    @Test fun nurZufuhrOhneVerbrauch() = check(800, 0, 0, 0f, 0f, 1f)
}
