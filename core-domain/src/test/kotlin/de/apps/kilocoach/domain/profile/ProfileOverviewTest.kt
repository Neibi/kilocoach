// Diese Testdatei prüft ProfileOverviewCalculator mit den Werten der Testtabelle von Aufgabe 09 (Mann, Frau, Trend-Fall).
// Eingaben sind Profil, Messungen, Starttag und „heute“; erwartet werden BMR (ganzzahlig, aus Trend), Ist mit BMI,
// Trend ohne BMI und Startgewicht. Sie sichert Akzeptanzkriterium 4 und D-72.
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileOverviewTest {
    private val d1 = LogicalDate.parse("2026-06-01")
    private val d3 = LogicalDate.parse("2026-06-03")
    private fun m(date: LogicalDate, kg: Double) =
        WeightMeasurement(date.toString(), Instant.EPOCH, date, Instant.parse("${date}T08:00:00Z"), kg)

    private val man = Profile("p", Instant.EPOCH, 180, 1986, Sex.MALE, d1)

    @Test fun `Mann 80 kg Alter 40`() {
        val o = ProfileOverviewCalculator.compute(man, listOf(m(d1, 80.0)), d1, d1)!!
        assertEquals(40, o.age)
        assertEquals(1730, o.bmrKcal)
        assertEquals(24.7, o.istBmi, 0.05)
        assertEquals(80.0, o.istKg)
        assertEquals(80.0, o.trendKg)
        assertEquals(80.0, o.startWeightKg)
        assertEquals(d1, o.startDate)
    }

    @Test fun `Frau 165 cm 65 kg Alter 30`() {
        val woman = Profile("p", Instant.EPOCH, 165, 1996, Sex.FEMALE, d1)
        val o = ProfileOverviewCalculator.compute(woman, listOf(m(d1, 65.0)), d1, d1)!!
        assertEquals(30, o.age)
        assertEquals(1370, o.bmrKcal)
        assertEquals(23.9, o.istBmi, 0.05)
    }

    @Test fun `Trend-Fall 80 am 06-01 und 79 am 06-03`() {
        val o = ProfileOverviewCalculator.compute(man, listOf(m(d1, 80.0), m(d3, 79.0)), d1, d3)!!
        assertEquals(79.81, o.trendKg, 0.005)
        assertEquals(1728, o.bmrKcal)
        assertEquals(79.0, o.istKg)
        assertEquals(24.383, o.istBmi, 0.001)
        assertEquals(80.0, o.startWeightKg)
        assertEquals(d1, o.startDate)
    }

    @Test fun `Ist ist die Messung mit dem groessten Zeitstempel unabhaengig von der Reihenfolge`() {
        val o = ProfileOverviewCalculator.compute(man, listOf(m(d3, 79.0), m(d1, 80.0)), d1, d3)!!
        assertEquals(79.0, o.istKg)
    }

    @Test fun `ohne Messungen null`() = assertNull(ProfileOverviewCalculator.compute(man, emptyList(), d1, d1))

    @Test fun `ohne Messung am Starttag kein Startgewicht`() {
        val o = ProfileOverviewCalculator.compute(man, listOf(m(d3, 79.0)), d1, d3)!!
        assertNull(o.startWeightKg)
        assertNull(o.startDate)
    }
}
