// Diese Testdatei prüft WeightViewModel mit Fakes aus core-domain (testFixtures) und den echten Use Cases: Ablehnen eines Datums vor dem Starttag
// (Start 2026-11-20), Standarddatum 01:30 Berlin, Löschen mit Trend-Neuberechnung (80,0 und 79,0 am selben Tag ergeben 79,5), Sperre der Startmessung,
// „Rückgängig“ und „–“ ohne Historie für kg/Woche. Sie sichert die Akzeptanzkriterien 1 bis 5 der Aufgabe 19.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.forecast.ObserveForecast
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import de.apps.kilocoach.domain.weight.DeleteWeightMeasurement
import de.apps.kilocoach.domain.weight.SaveWeightMeasurement
import de.apps.kilocoach.domain.weight.WeightError
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WeightViewModelTest {
    private val zone = FixedZoneProvider(ZoneId.of("Europe/Berlin"))
    private val start = LogicalDate.parse("2026-11-20")
    private val day = LogicalDate.parse("2026-12-01")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun m(id: String, date: LogicalDate, kg: Double, time: String = "12:00:00") =
        WeightMeasurement(id, Instant.EPOCH, date, Instant.parse("${date}T$time" + "Z"), kg)

    private inner class Env(at: String = "2026-12-01T10:00:00Z", initial: List<WeightMeasurement> = emptyList()) {
        val clock = FixedClock(Instant.parse(at))
        val weights = FakeWeightRepository(initial)
        val settings = FakeSettingsRepository(AppSettings(Instant.EPOCH, start, null, 1.0, 0.75, 1.25))
        var ids = 0
        val vm = WeightViewModel(
            weights,
            settings,
            SaveWeightMeasurement(weights, settings, clock, zone, newId = { "n${ids++}" }),
            DeleteWeightMeasurement(weights, settings),
            ObserveCurrentLogicalDate(clock, zone)(),
            ObserveForecast(
                settings,
                weights,
                ObserveDaySummaries(
                    FakeProfileRepository(null), weights, FakeIntakeRepository(), FakeActivityRepository(),
                    FakeActivityTypeRepository(emptyList()), FakeDayRepository(clock), settings, clock, zone,
                ),
            ),
        )
        suspend fun stored() = weights.observeAll().first()
    }

    private fun TestScope.collect(env: Env) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.state.collect {} }
    }

    @Test fun `Liste neueste zuerst und Startmessung ohne Papierkorb`() = runTest {
        val env = Env(initial = listOf(m("m0", start, 80.0), m("a", day, 79.0, "08:00:00"), m("b", day, 78.0, "09:00:00")))
        collect(env)
        val rows = env.vm.state.value.rows
        assertEquals(listOf("b", "a", "m0"), rows.map { it.id })
        assertEquals(listOf(true, true, false), rows.map { it.canDelete })
    }

    @Test fun `Trend und Wochenaenderung kommen aus WeightTrend und ohne Historie ist die Woche leer`() = runTest {
        val env = Env(initial = listOf(m("m0", start, 80.0)))
        collect(env)
        val s = env.vm.state.value
        assertEquals(80.0, s.trendKg)
        assertNull(s.weeklyChangeKg) // erster Tag liegt weniger als 14 Tage zurück
    }

    @Test fun `Datum vor dem Starttag wird abgelehnt`() = runTest {
        val env = Env()
        collect(env)
        env.vm.onNewClick()
        env.vm.onDateChange(LogicalDate.parse("2026-11-19"))
        env.vm.onKgChange("79,6")
        env.vm.onSave()
        assertEquals(WeightError.DATE_BEFORE_START, env.vm.state.value.edit!!.error)
        assertTrue(env.stored().isEmpty())
    }

    @Test fun `Gewicht ausserhalb des Bereichs wird abgelehnt`() = runTest {
        val env = Env()
        collect(env)
        env.vm.onNewClick()
        env.vm.onKgChange("29,9")
        env.vm.onSave()
        assertEquals(WeightError.KG_OUT_OF_RANGE, env.vm.state.value.edit!!.error)
        env.vm.onKgChange("abc")
        env.vm.onSave()
        assertEquals(WeightError.KG_INVALID, env.vm.state.value.edit!!.error)
        assertTrue(env.stored().isEmpty())
    }

    @Test fun `Standarddatum um 01 30 Berlin ist der Vortag`() = runTest {
        val env = Env(at = "2026-12-04T00:30:00Z")
        collect(env)
        env.vm.onNewClick()
        assertEquals(LogicalDate.parse("2026-12-03"), env.vm.state.value.edit!!.date)
    }

    @Test fun `Speichern rundet legt die Messung an und schliesst den Dialog`() = runTest {
        val env = Env()
        collect(env)
        env.vm.onNewClick()
        env.vm.onKgChange("79,64")
        env.vm.onSave()
        assertNull(env.vm.state.value.edit)
        assertEquals(79.6, env.stored().single().kg)
        assertEquals(79.6, env.vm.state.value.trendKg)
    }

    @Test fun `Bearbeiten aendert nur das Gewicht`() = runTest {
        val env = Env(initial = listOf(m("a", day, 79.0)))
        collect(env)
        env.vm.onEditClick(env.vm.state.value.rows.single())
        assertEquals("79,0", env.vm.state.value.edit!!.kgText)
        env.vm.onKgChange("78,2")
        env.vm.onSave()
        val saved = env.stored().single()
        assertEquals(78.2, saved.kg)
        assertEquals(day, saved.logicalDate)
        assertEquals(Instant.parse("${day}T12:00:00Z"), saved.timestamp)
    }

    @Test fun `Loeschen entfernt den Eintrag und der Trend wird neu berechnet`() = runTest {
        val env = Env(initial = listOf(m("a", day, 80.0, "08:00:00"), m("b", day, 79.0, "09:00:00")))
        collect(env)
        assertEquals(79.5, env.vm.state.value.trendKg)
        env.vm.onDeleteRequest(env.vm.state.value.rows.first { it.id == "a" })
        assertNotNull(env.vm.state.value.confirmDelete)
        env.vm.onDeleteConfirm()
        assertEquals(listOf("b"), env.stored().map { it.id })
        assertEquals(79.0, env.vm.state.value.trendKg)
        assertEquals("a", env.vm.state.value.deleted!!.id)
    }

    @Test fun `Rueckgaengig stellt dieselbe Messung wieder her`() = runTest {
        val original = m("a", day, 80.0, "08:00:00")
        val env = Env(initial = listOf(original, m("b", day, 79.0, "09:00:00")))
        collect(env)
        env.vm.onDeleteRequest(env.vm.state.value.rows.first { it.id == "a" })
        env.vm.onDeleteConfirm()
        env.vm.onUndoDelete()
        assertTrue(original in env.stored())
        assertNull(env.vm.state.value.deleted)
        assertEquals(79.5, env.vm.state.value.trendKg)
    }

    @Test fun `Abbrechen der Loeschbestaetigung loescht nichts`() = runTest {
        val env = Env(initial = listOf(m("a", day, 80.0)))
        collect(env)
        env.vm.onDeleteRequest(env.vm.state.value.rows.single())
        env.vm.onDeleteCancel()
        assertNull(env.vm.state.value.confirmDelete)
        assertEquals(1, env.stored().size)
    }

    @Test fun `Startmessung kann nicht geloescht werden`() = runTest {
        val env = Env(initial = listOf(m("m0", start, 80.0)))
        collect(env)
        assertFalse(env.vm.state.value.rows.single().canDelete)
    }

    @Test fun `Diagramm Standard eine Woche und Umschalten aendert den Zustand`() = runTest {
        val env = Env(initial = listOf(m("m0", start, 80.0), m("a", day, 79.0)))
        collect(env)
        assertEquals(ChartRange.WEEKS_1, env.vm.state.value.chart.range)
        assertEquals(1, env.vm.state.value.chart.measurements) // nur 2026-12-01 liegt in der letzten Woche
        env.vm.onRangeSelected(ChartRange.ALL)
        assertEquals(ChartRange.ALL, env.vm.state.value.chart.range)
        assertEquals(2, env.vm.state.value.chart.measurements)
    }
}
