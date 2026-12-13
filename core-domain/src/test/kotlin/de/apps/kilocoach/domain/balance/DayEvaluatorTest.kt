// Diese Testdatei prüft DayEvaluator.status mit den Zeilen der Testtabelle aus Aufgabe 04a, angepasst an D-81.
// Sie sichert die abgeleitete Statusregel [T2] (offen, abgeschlossen, ungültig) einschließlich der Grenze am Minimum.
// Darauf bauen ObserveDaySummaries und die Wochenauswertung (04b) auf.
package de.apps.kilocoach.domain.balance

import kotlin.test.Test
import kotlin.test.assertEquals

class DayEvaluatorTest {
    @Test fun `heute oder Zukunft ist OPEN unabhaengig von der Zufuhr`() {
        assertEquals(DayStatus.OPEN, DayEvaluator.status(isPast = false, hasIntake = false, intakeKcal = 0, minIntake = 1530))
        assertEquals(DayStatus.OPEN, DayEvaluator.status(isPast = false, hasIntake = true, intakeKcal = 3000, minIntake = 1530))
        assertEquals(DayStatus.OPEN, DayEvaluator.status(isPast = false, hasIntake = true, intakeKcal = 100, minIntake = 1530))
    }

    @Test fun `vergangener Tag ohne Eintraege ist OPEN`() {
        assertEquals(DayStatus.OPEN, DayEvaluator.status(isPast = true, hasIntake = false, intakeKcal = 0, minIntake = 1530))
    }

    @Test fun `vergangen mit Eintraegen genau am Minimum ist CLOSED`() {
        assertEquals(DayStatus.CLOSED, DayEvaluator.status(true, true, 1530, 1530))
        assertEquals(DayStatus.CLOSED, DayEvaluator.status(true, true, 3000, 1530))
    }

    @Test fun `vergangen mit Eintraegen unter dem Minimum ist INVALID`() {
        assertEquals(DayStatus.INVALID, DayEvaluator.status(true, true, 1529, 1530))
    }
}
