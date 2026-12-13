// Diese Testdatei prüft fanFill und fanSegments aus WeekFanSegments.kt: Füllskala, Zieldefizit 0, Umriss für offene/künftige Tage, heute mit Live-Bilanz und Rand.
// Die Eingaben sind handgebaute DayCell-Werte; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.ui.graphics.Color
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.theme.LightStatusColors
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekFanSegmentsTest {
    @Test fun `Fuellung folgt Betrag durch zwei mal Zieldefizit`() {
        assertEquals(0.5f, fanFill(-300, 300), 1e-6f)
        assertEquals(0.5f, fanFill(300, 300), 1e-6f)
        assertEquals(1f, fanFill(-900, 300), 1e-6f)
    }

    @Test fun `Fuellung hat Minimum 0,15`() {
        assertEquals(0.15f, fanFill(0, 300), 1e-6f)
        assertEquals(0.15f, fanFill(-10, 300), 1e-6f)
    }

    @Test fun `Zieldefizit 0 oder negativ ergibt volle Fuellung`() {
        assertEquals(1f, fanFill(-100, 0), 1e-6f)
        assertEquals(1f, fanFill(0, -5), 1e-6f)
    }

    private val monday = LogicalDate.parse("2026-06-08")
    private val labels = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    private fun cell(i: Int, kind: DayCellKind, kcal: Int = 0) = DayCell(monday.plusDays(i.toLong()), i, kind, kcal, tappable = kind != DayCellKind.EMPTY)
    private val cells = listOf(
        cell(0, DayCellKind.DEFICIT, -300),
        cell(1, DayCellKind.OPEN_PAST),
        cell(2, DayCellKind.EMPTY), // heute
        cell(3, DayCellKind.EMPTY),
        cell(4, DayCellKind.EMPTY), cell(5, DayCellKind.EMPTY), cell(6, DayCellKind.EMPTY),
    )

    private fun segments(todayBalance: Int = 150, nothingLogged: Boolean = false) =
        fanSegments(cells, labels, 2, todayBalance, false, nothingLogged, 300, LightStatusColors, Color.Black)

    @Test fun `Tag mit Zahl bekommt Farbe der Tagesleiste und Fuellung`() {
        val s = segments()[0]
        assertEquals(LightStatusColors.deficit, s.color)
        assertEquals(0.5f, s.fill, 1e-6f)
        assertEquals(false, s.outlined)
    }

    @Test fun `offene und kuenftige Tage sind Umriss`() {
        val s = segments()
        assertTrue(s[1].outlined && s[1].color == null)
        assertTrue(s[3].outlined && !s[3].highlighted)
    }

    @Test fun `heute nutzt die Live-Bilanz und hat Rand`() {
        val today = segments(todayBalance = 150)[2]
        assertEquals(LightStatusColors.surplus, today.color)
        assertEquals(0.25f, today.fill, 1e-6f)
        assertTrue(today.highlighted)
    }

    @Test fun `heute ohne Eintraege ist Umriss mit Rand`() {
        val today = segments(todayBalance = -2000, nothingLogged = true)[2]
        assertTrue(today.outlined && today.highlighted)
        assertNull(today.color)
    }
}
