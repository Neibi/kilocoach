// Diese Testdatei prüft WeightValidator: Rundung auf 0,1 (HALF_UP), Bereich 30,0–300,0 und Datum Starttag..heute.
// Die Texteingabe wird wie im Feature mit parseDecimalDe-Ergebnissen simuliert (Double). Sie sichert Akzeptanzkriterium 3 der Aufgabe 19.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeightValidatorTest {
    @Test fun `Rundung auf eine Nachkommastelle`() {
        assertEquals(79.6, WeightValidator.round(79.64))
        assertEquals(79.7, WeightValidator.round(79.65))
        assertEquals(80.0, WeightValidator.round(80.0))
    }

    @Test fun `Bereich`() {
        assertNull(WeightValidator.kgError(30.0))
        assertNull(WeightValidator.kgError(300.0))
        assertNull(WeightValidator.kgError(29.96)) // rundet auf 30,0
        assertEquals(WeightError.KG_OUT_OF_RANGE, WeightValidator.kgError(29.9))
        assertEquals(WeightError.KG_OUT_OF_RANGE, WeightValidator.kgError(300.1))
        assertEquals(WeightError.KG_INVALID, WeightValidator.kgError(null))
        assertEquals(WeightError.KG_INVALID, WeightValidator.kgError(Double.NaN))
    }

    @Test fun `Datum zwischen Starttag und heute`() {
        val start = LogicalDate.parse("2026-11-20")
        val today = LogicalDate.parse("2026-12-03")
        assertNull(WeightValidator.dateError(start, start, today))
        assertNull(WeightValidator.dateError(today, start, today))
        assertEquals(WeightError.DATE_BEFORE_START, WeightValidator.dateError(LogicalDate.parse("2026-11-19"), start, today))
        assertEquals(WeightError.DATE_IN_FUTURE, WeightValidator.dateError(LogicalDate.parse("2026-12-04"), start, today))
    }
}
