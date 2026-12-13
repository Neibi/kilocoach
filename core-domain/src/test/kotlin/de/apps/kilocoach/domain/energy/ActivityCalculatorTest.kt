// Diese Testdatei prüft ActivityCalculator: MET-Netto-kcal inklusive Vorbedingungen.
// Eingaben und Erwartungen stammen aus der Testtabelle in Aufgabe 02; erwartet werden ungerundete Doubles mit Delta 1e-9.
// Sie sichert [E4]/D-54 und D-113, die Aktivitäten (14) und die Tageszusammenfassung (04a/04b) nutzen.
package de.apps.kilocoach.domain.energy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ActivityCalculatorTest {
    private val delta = 1e-9

    @Test fun `netKcal MET 8 30 min`() =
        assertEquals(7.0 * 1730.0 / 24.0 * 0.5, ActivityCalculator.netKcal(8.0, 1730.0, 30.0), delta) // 252,2917

    @Test fun `netKcal MET 3,5 60 min`() =
        assertEquals(2.5 * 1730.0 / 24.0, ActivityCalculator.netKcal(3.5, 1730.0, 60.0), delta) // 180,2083

    @Test fun `netKcal schwerer Nutzer mit bmr 2030`() =
        assertEquals(7.0 * 2030.0 / 24.0, ActivityCalculator.netKcal(8.0, 2030.0, 60.0), delta) // 592,08

    @Test fun `netKcal MET 1 ergibt 0`() = assertEquals(0.0, ActivityCalculator.netKcal(1.0, 1730.0, 60.0), delta)

    @Test fun `netKcal Dauer 0 ergibt 0`() = assertEquals(0.0, ActivityCalculator.netKcal(8.0, 1730.0, 0.0), delta)

    @Test fun `netKcal lehnt MET unter 1 und negative Dauer ab`() {
        assertFailsWith<IllegalArgumentException> { ActivityCalculator.netKcal(0.9, 1730.0, 30.0) }
        assertFailsWith<IllegalArgumentException> { ActivityCalculator.netKcal(8.0, 1730.0, -1.0) }
    }

    @Test fun `netKcal fuer Radfahren 40 min`() =
        assertEquals(7.0 * 1730.0 / 24.0 * 40.0 / 60.0, ActivityCalculator.netKcal(8.0, 1730.0, 40.0), delta) // 336,3889
}
