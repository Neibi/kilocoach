// Diese Testdatei prüft ringSweeps aus BalanceRing.kt (Bogenanteile des Bilanzrings) auf der JVM.
// Es gibt keine Eingaben von außen; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.ui.components

import org.junit.Test
import kotlin.test.assertEquals

class BalanceRingTest {
    private fun check(intake: Int, tdee: Int, first: Float, second: Float) {
        val s = ringSweeps(intake, tdee)
        assertEquals(first, s.first, 1e-6f)
        assertEquals(second, s.second, 1e-6f)
    }

    @Test fun halbvoll() = check(1150, 2300, 0.5f, 0f)

    @Test fun genauVoll() = check(2300, 2300, 1f, 0f)

    @Test fun ueberschussZwanzigProzent() = check(2760, 2300, 1f, 0.2f)

    @Test fun zweiterBogenBegrenzt() = check(5000, 2300, 1f, 1f)

    @Test fun verbrauchNullKeinAbsturz() = check(500, 0, 0f, 0f)

    @Test fun zufuhrNull() = check(0, 2300, 0f, 0f)
}
