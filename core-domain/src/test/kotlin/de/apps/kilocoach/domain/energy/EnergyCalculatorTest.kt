// Diese Testdatei prüft EnergyCalculator und BaseFactor: BMR, Alter, BMI, TDEE-Rundung, Mindestzufuhr, 6-Monats-Schätzung, Zielgewicht-Spanne.
// Eingaben und Erwartungen stammen aus der Testtabelle in Aufgabe 02; Doubles werden mit Delta 1e-9 verglichen.
// Sie sichert die Formeln [E1]–[E3], [E5], [E7], [E8] und D-15/D-35/D-55, auf die spätere Aufgaben aufbauen.
package de.apps.kilocoach.domain.energy

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EnergyCalculatorTest {
    private val delta = 1e-9
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test fun `bmr Mann 80 kg 180 cm 40 Jahre`() =
        assertEquals(800.0 + 1125.0 - 200.0 + 5.0, EnergyCalculator.bmr(Sex.MALE, 80.0, 180.0, 40), delta)

    @Test fun `bmr Mann Ergebnis ist 1730`() = assertEquals(1730.0, EnergyCalculator.bmr(Sex.MALE, 80.0, 180.0, 40), delta)

    @Test fun `bmr Frau 65 kg 165 cm 30 Jahre`() =
        assertEquals(650.0 + 1031.25 - 150.0 - 161.0, EnergyCalculator.bmr(Sex.FEMALE, 65.0, 165.0, 30), delta)

    @Test fun `bmr Frau Ergebnis ist 1370,25`() = assertEquals(1370.25, EnergyCalculator.bmr(Sex.FEMALE, 65.0, 165.0, 30), delta)

    @Test fun `bmr mit 41 Jahren ist 5 kcal niedriger`() =
        assertEquals(1725.0, EnergyCalculator.bmr(Sex.MALE, 80.0, 180.0, 41), delta)

    @Test fun `bmr lehnt ungueltige Eingaben ab`() {
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.bmr(Sex.MALE, 0.0, 180.0, 40) }
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.bmr(Sex.MALE, 80.0, 0.0, 40) }
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.bmr(Sex.MALE, 80.0, 180.0, -1) }
    }

    @Test fun `age Jahreswechsel mit LogicalDate`() {
        assertEquals(40, EnergyCalculator.age(1986, LogicalDate.parse("2026-12-31")))
        assertEquals(41, EnergyCalculator.age(1986, LogicalDate.parse("2027-01-01")))
    }

    @Test fun `age mit LogicalDay vor und nach 03 00`() {
        fun ageAt(text: String): Int {
            val instant = LocalDateTime.parse(text).atZone(berlin).toInstant()
            return EnergyCalculator.age(1986, LogicalDay.of(instant, berlin))
        }
        assertEquals(40, ageAt("2027-01-01T02:00:00"))
        assertEquals(41, ageAt("2027-01-01T03:00:00"))
    }

    @Test fun `bmi 80 kg 180 cm`() = assertEquals(80.0 / (1.8 * 1.8), EnergyCalculator.bmi(80.0, 180.0), delta) // 24,691

    @Test fun `bmi 65 kg 165 cm`() = assertEquals(65.0 / (1.65 * 1.65), EnergyCalculator.bmi(65.0, 165.0), delta) // 23,875

    @Test fun `bmi lehnt ungueltige Eingaben ab`() {
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.bmi(0.0, 180.0) }
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.bmi(80.0, 0.0) }
    }

    @Test fun `tdee Mann ohne Aktivitaet`() {
        assertEquals(2076, EnergyCalculator.tdee(1730.0, 1.2, 0.0)) // 2076,0
        assertEquals(2249, EnergyCalculator.tdee(1730.0, 1.3, 0.0)) // 2249,0
        assertEquals(2422, EnergyCalculator.tdee(1730.0, 1.4, 0.0)) // 2422,0
    }

    @Test fun `tdee mit Aktivitaet`() = assertEquals(2356, EnergyCalculator.tdee(1730.0, 1.2, 280.0))

    @Test fun `tdee Frau ohne Aktivitaet`() {
        assertEquals(1644, EnergyCalculator.tdee(1370.25, 1.2, 0.0)) // 1644,3
        assertEquals(1781, EnergyCalculator.tdee(1370.25, 1.3, 0.0)) // 1781,325
        assertEquals(1918, EnergyCalculator.tdee(1370.25, 1.4, 0.0)) // 1918,35
    }

    @Test fun `tdee Randwerte der Basisfaktoren`() {
        assertEquals(1817, EnergyCalculator.tdee(1730.0, 1.05, 0.0)) // 1816,5 wird aufgerundet
        assertEquals(2768, EnergyCalculator.tdee(1730.0, 1.6, 0.0))
    }

    @Test fun `tdee rundet x,5 bei positiven Werten auf`() {
        assertEquals(1001, EnergyCalculator.tdee(1000.0, 1.0, 0.5))
        assertEquals(1000, EnergyCalculator.tdee(1000.0, 1.0, 0.4))
    }

    @Test fun `minIntake`() {
        assertEquals(1530, EnergyCalculator.minIntake(1730.0))
        assertEquals(1170, EnergyCalculator.minIntake(1370.25)) // 1170,25 gerundet
    }

    @Test fun `minIntake rundet x,5 auf`() = assertEquals(771, EnergyCalculator.minIntake(970.5)) // 770,5

    @Test fun `sixMonthLossKg`() {
        assertEquals(54600.0 / 7700.0, EnergyCalculator.sixMonthLossKg(300), delta) // 7,0909
        assertEquals(500.0 * 182.0 / 7700.0, EnergyCalculator.sixMonthLossKg(500), delta) // 11,8182
        assertEquals(100.0 * 182.0 / 7700.0, EnergyCalculator.sixMonthLossKg(100), delta) // 2,3636
        assertEquals(0.0, EnergyCalculator.sixMonthLossKg(0), delta)
    }

    @Test fun `sixMonthLossKg lehnt negatives Defizit ab`() {
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.sixMonthLossKg(-1) }
    }

    @Test fun `targetWeightRange 180 cm nach innen gerundet`() {
        val range = EnergyCalculator.targetWeightRange(180.0) // 59,94 bis 80,676
        assertEquals(60.0, range.start, delta)
        assertEquals(80.6, range.endInclusive, delta)
    }

    @Test fun `targetWeightRange 165 cm nach innen gerundet`() {
        val range = EnergyCalculator.targetWeightRange(165.0) // 50,366 bis 67,790
        assertEquals(50.4, range.start, delta)
        assertEquals(67.7, range.endInclusive, delta)
    }

    @Test fun `targetWeightRange Grenzen liegen im BMI-Bereich`() {
        listOf(150.0, 170.0, 175.5, 190.0, 200.0).forEach { h ->
            val range = EnergyCalculator.targetWeightRange(h)
            assertTrue(EnergyCalculator.bmi(range.start, h) >= EnergyConstants.BMI_TARGET_MIN - delta, "h=$h")
            assertTrue(EnergyCalculator.bmi(range.endInclusive, h) <= EnergyConstants.BMI_TARGET_MAX + delta, "h=$h")
        }
    }

    @Test fun `targetWeightRange lehnt Groesse 0 ab`() {
        assertFailsWith<IllegalArgumentException> { EnergyCalculator.targetWeightRange(0.0) }
    }

    // --- BaseFactor ---

    @Test fun `snap rastet auf 0,05 ein und begrenzt`() {
        assertEquals(1.35, BaseFactor.snap(1.362), 0.0)
        assertEquals(1.20, BaseFactor.snap(1.216), 0.0)
        assertEquals(1.15, BaseFactor.snap(1.171), 0.0)
        assertEquals(1.00, BaseFactor.snap(0.715), 0.0)
        assertEquals(1.60, BaseFactor.snap(1.847), 0.0)
    }

    @Test fun `values liefert 13 exakte Rasterwerte`() {
        val expected = listOf(1.00, 1.05, 1.10, 1.15, 1.20, 1.25, 1.30, 1.35, 1.40, 1.45, 1.50, 1.55, 1.60)
        assertEquals(13, BaseFactor.values().size)
        assertEquals(expected, BaseFactor.values())
    }

    @Test fun `isValid prueft Raster und Bereich`() {
        assertTrue(BaseFactor.isValid(1.25))
        assertFalse(BaseFactor.isValid(1.23))
        assertTrue(BaseFactor.isValid(EnergyConstants.DEFAULT_BASE_FACTOR))
        assertTrue(BaseFactor.isValid(1.0))
        assertTrue(BaseFactor.isValid(1.6))
        assertFalse(BaseFactor.isValid(0.95))
        assertFalse(BaseFactor.isValid(1.65))
        BaseFactor.values().forEach { assertTrue(BaseFactor.isValid(it), "$it") }
    }
}
