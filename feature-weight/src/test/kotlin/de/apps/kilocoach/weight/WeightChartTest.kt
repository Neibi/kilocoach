// Diese Testdatei prüft die reine Diagrammlogik des Gewicht-Tabs: Starttage der Zeiträume (heute = 2026-12-03), Filtern der Messungen,
// Platzhalter bei leerem Zeitraum, Trendlinie ab dem linken Rand, gültige Bereiche bei einem einzelnen Punkt und die X-Ticks (höchstens fünf).
// Sie sichert Akzeptanzkriterien 3 bis 5 der Aufgabe 20; das ViewModel-Verhalten (Standard, Umschalten) steht in WeightViewModelTest.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WeightChartTest {
    private val today = LogicalDate.parse("2026-12-03")
    private fun d(s: String) = LogicalDate.parse(s)
    private fun m(date: String, kg: Double) = WeightMeasurement(date, Instant.EPOCH, d(date), Instant.parse("${date}T12:00:00Z"), kg)

    @Test fun `Starttage der Zeitraeume`() {
        val first = d("2026-08-01")
        assertEquals(d("2026-11-26"), startDate(ChartRange.WEEKS_1, today, first))
        assertEquals(d("2026-11-19"), startDate(ChartRange.WEEKS_2, today, first))
        assertEquals(d("2026-11-05"), startDate(ChartRange.WEEKS_4, today, first))
        assertEquals(d("2026-09-03"), startDate(ChartRange.MONTHS_3, today, first))
        assertEquals(first, startDate(ChartRange.ALL, today, first))
        assertEquals(today, startDate(ChartRange.ALL, today, null))
    }

    @Test fun `vier Wochen zeigen nur die zweite Messung`() {
        val chart = buildWeightChart(ChartRange.WEEKS_4, today, listOf(m("2026-10-01", 82.0), m("2026-11-20", 80.0)))
        assertEquals(1, chart.measurements)
        assertEquals(listOf(80.0), chart.raw.map { it.y })
        assertEquals(d("2026-11-20").value.toEpochDay().toDouble(), chart.raw.single().x)
    }

    @Test fun `Alles zeigt beide Messungen`() {
        assertEquals(2, buildWeightChart(ChartRange.ALL, today, listOf(m("2026-10-01", 82.0), m("2026-11-20", 80.0))).measurements)
    }

    @Test fun `leerer Zeitraum ist Platzhalter`() {
        assertTrue(buildWeightChart(ChartRange.WEEKS_1, today, listOf(m("2026-10-01", 82.0))).isEmpty)
        assertTrue(buildWeightChart(ChartRange.ALL, today, emptyList()).isEmpty)
    }

    @Test fun `einzelner Punkt hat gueltige Bereiche`() {
        val chart = buildWeightChart(ChartRange.ALL, today, listOf(m("2026-12-03", 80.0)))
        assertEquals(1, chart.measurements)
        assertTrue(chart.xMax > chart.xMin)
        assertTrue(chart.yAxis.max > chart.yAxis.min)
        assertTrue(chart.yAxis.min <= 80.0 && chart.yAxis.max >= 80.0)
        assertEquals(1, chart.xTicks.size)
    }

    @Test fun `Trendlinie beginnt am linken Rand`() {
        val chart = buildWeightChart(ChartRange.WEEKS_1, today, listOf(m("2026-11-01", 82.0), m("2026-12-01", 80.0)))
        assertEquals(1, chart.measurements)
        assertEquals(d("2026-11-26").value.toEpochDay().toDouble(), chart.trend.first().x)
        assertNotNull(chart.lastTrendKg)
        assertTrue(chart.yAxis.min <= chart.trend.minOf { it.y } && chart.yAxis.max >= chart.trend.maxOf { it.y })
    }

    @Test fun `X-Ticks hoechstens fuenf und im Bereich`() {
        listOf(7L, 14L, 28L, 91L, 400L, 2L, 1L).forEach { span ->
            val from = LogicalDate(today.value.minusDays(span))
            val ticks = chartXTicks(from, today)
            assertTrue(ticks.size in 1..5, "span $span: $ticks")
            assertEquals(today.value.toEpochDay().toDouble(), ticks.last())
            assertTrue(ticks.first() >= from.value.toEpochDay())
        }
    }

    @Test fun `Y-Beschriftung`() {
        assertEquals("79,5", formatChartKg(79.5, 0.5))
        assertEquals("80", formatChartKg(80.0, 1.0))
        assertEquals("03.12.", formatChartDay(today.value.toEpochDay().toDouble()))
    }
}
