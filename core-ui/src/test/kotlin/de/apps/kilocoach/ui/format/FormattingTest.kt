// Diese Datei testet formatKcal und parseDecimalDe aus Formatting.kt auf der JVM (Tabelle aus Aufgabe 08
// plus Grenzfälle). Es gibt keine Eingaben von außen; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.ui.format

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FormattingTest {
    private val minus = "−"

    @Test
    fun formatKcalTable() {
        assertEquals("1.530 kcal", formatKcal(1530))
        assertEquals("0 kcal", formatKcal(0))
        assertEquals("${minus}240 kcal", formatKcal(-240, signed = true))
        assertEquals("+30 kcal", formatKcal(30, signed = true))
    }

    @Test
    fun formatKcalEdgeCases() {
        assertEquals("${minus}1.530 kcal", formatKcal(-1530))
        assertEquals("${minus}1.530 kcal", formatKcal(-1530, signed = true))
        assertEquals("1.000.000 kcal", formatKcal(1_000_000))
        assertEquals("0 kcal", formatKcal(0, signed = true))
        assertEquals("30 kcal", formatKcal(30))
        assertEquals("999 kcal", formatKcal(999))
        assertEquals("1.000 kcal", formatKcal(1000))
        assertEquals("${minus}2.147.483.648 kcal", formatKcal(Int.MIN_VALUE))
    }

    @Test
    fun parseDecimalTable() {
        assertEquals(80.5, parseDecimalDe("80,5"))
        assertEquals(80.5, parseDecimalDe("80.5"))
        assertEquals(80.0, parseDecimalDe("80"))
        assertNull(parseDecimalDe(""))
        assertNull(parseDecimalDe("8,0,1"))
        assertNull(parseDecimalDe("abc"))
    }

    @Test
    fun parseDecimalEdgeCases() {
        assertEquals(80.5, parseDecimalDe(" 80,5 "))
        assertEquals(-3.5, parseDecimalDe("-3,5"))
        assertEquals(0.5, parseDecimalDe(",5"))
        assertEquals(5.0, parseDecimalDe("5,"))
        assertNull(parseDecimalDe("1,2.3"))
        assertNull(parseDecimalDe("   "))
        assertNull(parseDecimalDe("-"))
        assertNull(parseDecimalDe(","))
        assertNull(parseDecimalDe("1.234,5"))
        assertNull(parseDecimalDe("+5"))
        assertNull(parseDecimalDe("8e2"))
        assertNull(parseDecimalDe("--5"))
    }

    @Test
    fun formatKcalWithoutUnit() {
        assertEquals("−1.250", formatKcal(-1250, includeUnit = false))
        assertEquals("+320", formatKcal(320, signed = true, includeUnit = false))
        assertEquals("0", formatKcal(0, signed = true, includeUnit = false))
    }
}
