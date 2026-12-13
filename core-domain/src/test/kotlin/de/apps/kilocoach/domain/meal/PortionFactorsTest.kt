// Diese Testdatei prüft PortionFactors (D-57): Standardwerte, snap auf 0,05, Bereichsprüfung klein 0,50–0,95 und groß 1,05–2,00.
package de.apps.kilocoach.domain.meal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PortionFactorsTest {
    @Test fun defaults() {
        val f = PortionFactors()
        assertEquals(0.75, f.small)
        assertEquals(1.25, f.large)
        assertEquals(1.0, f.factorFor(PortionChoice.MEDIUM))
        assertNull(f.factorFor(PortionChoice.ADJUSTED))
    }

    @Test fun snapRoundsToFiveHundredths() {
        assertEquals(0.75, PortionFactors.snap(0.73))
        assertEquals(1.25, PortionFactors.snap(1.26))
        assertEquals(PortionFactors(0.75, 1.25), PortionFactors.snapped(0.73, 1.26))
    }

    @Test fun rangeBoundsAccepted() {
        PortionFactors(0.5, 1.05)
        PortionFactors(0.95, 2.0)
    }

    @Test fun invalidRejected() {
        assertFailsWith<IllegalArgumentException> { PortionFactors(small = 1.0) }
        assertFailsWith<IllegalArgumentException> { PortionFactors(small = 0.45) }
        assertFailsWith<IllegalArgumentException> { PortionFactors(large = 2.05) }
        assertFailsWith<IllegalArgumentException> { PortionFactors(large = 1.0) }
    }
}
