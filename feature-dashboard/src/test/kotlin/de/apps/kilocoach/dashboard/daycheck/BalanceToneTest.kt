// Diese Testdatei prüft balanceTone (Farbton der Tagesbilanz) an den Grenzen −500/−501, −1, 0, +1 sowie bei ungültigem Tag.
// Es gibt keine Eingaben von außen; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.dashboard.daycheck

import org.junit.Test
import kotlin.test.assertEquals

class BalanceToneTest {
    @Test fun grenzen() {
        assertEquals(BalanceTone.DEFICIT, balanceTone(-500, false))
        assertEquals(BalanceTone.MUTED, balanceTone(-501, false))
        assertEquals(BalanceTone.DEFICIT, balanceTone(-1, false))
        assertEquals(BalanceTone.NEUTRAL, balanceTone(0, false))
        assertEquals(BalanceTone.SURPLUS, balanceTone(1, false))
    }

    @Test fun ungueltigIstGrau() {
        assertEquals(BalanceTone.MUTED, balanceTone(-900, true))
        assertEquals(BalanceTone.MUTED, balanceTone(-300, true))
    }

    @Test fun heuteMitLiveBilanzNachBilanz() {
        assertEquals(BalanceTone.DEFICIT, balanceTone(-300, false))
    }
}
