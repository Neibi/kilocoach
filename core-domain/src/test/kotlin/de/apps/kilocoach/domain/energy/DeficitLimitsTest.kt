// Diese Testdatei prüft DeficitLimits: Obergrenze des Defizit-Sliders, Sperre unter 100 kcal und die wählbaren Stufen.
// Eingaben sind ⌀-TDEE, Grundumsatz und Basisfaktor wie in der Testtabelle von Aufgabe 02 (Mindestzufuhr aus EnergyCalculator.minIntake).
// Sie sichert [E6]/D-26, auf die Zielmarke (10) und Onboarding (09) aufbauen.
package de.apps.kilocoach.domain.energy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeficitLimitsTest {
    @Test fun `Differenz 546 wird auf 500 begrenzt`() =
        assertEquals(DeficitMax(500, false), DeficitLimits.maxDeficit(2076.0, 1730.0, 1.2))

    @Test fun `Differenz 474 wird auf 450 abgerundet`() =
        assertEquals(DeficitMax(450, false), DeficitLimits.maxDeficit(1644.0, 1370.25, 1.2))

    @Test fun `ohne Historie zaehlt bmr mal Basisfaktor`() =
        assertEquals(DeficitMax(500, false), DeficitLimits.maxDeficit(null, 1730.0, 1.2))

    @Test fun `Differenz 124 ergibt 100 nicht gesperrt`() =
        assertEquals(DeficitMax(100, false), DeficitLimits.maxDeficit(1530.0 + 124.0, 1730.0, 1.2))

    @Test fun `Differenz 100 ergibt 100 nicht gesperrt`() =
        assertEquals(DeficitMax(100, false), DeficitLimits.maxDeficit(1530.0 + 100.0, 1730.0, 1.2))

    @Test fun `Differenz 99 ergibt 75 gesperrt`() =
        assertEquals(DeficitMax(75, true), DeficitLimits.maxDeficit(1530.0 + 99.0, 1730.0, 1.2))

    @Test fun `negative Differenz ergibt 0 gesperrt und keine Stufen`() {
        val max = DeficitLimits.maxDeficit(1400.0, 1730.0, 1.2)
        assertEquals(DeficitMax(0, true), max)
        assertTrue(DeficitLimits.steps(max.valueKcal).isEmpty())
    }

    @Test fun `steps 450 liefert 15 Werte von 100 bis 450`() {
        val steps = DeficitLimits.steps(450)
        assertEquals(15, steps.size)
        assertEquals(100, steps.first())
        assertEquals(125, steps[1])
        assertEquals(450, steps.last())
    }

    @Test fun `steps Grenzen`() {
        assertEquals(listOf(100), DeficitLimits.steps(100))
        assertTrue(DeficitLimits.steps(75).isEmpty())
        assertEquals(17, DeficitLimits.steps(500).size)
        assertFalse(DeficitLimits.maxDeficit(null, 1730.0, 1.2).locked)
    }
}
