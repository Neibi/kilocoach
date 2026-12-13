// Diese Testdatei prüft SettingsViewModel mit FakeSettingsRepository und dem echten UpdateSettingsPeriod: Stepper-Grenzen bei 1,00 und 1,60,
// Speichern je Tipp als Periode ab heute (Defizit bleibt) und dreimal „−“ ab 1,20 ergibt exakt das Rasterwert 1,05. Dazu die Portionsgrößen (Raster 0,05, Grenzen aus PortionFactors) und der Health-Connect-Abschnitt (Status, Verweigerung, Gehen-Typ, Sockel 0..10000 in 500er-Schritten).
package de.apps.kilocoach.profile.settings

import de.apps.kilocoach.domain.energy.BaseFactor
import de.apps.kilocoach.domain.activity.StepsAvailability
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeStepsSource
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
import java.time.LocalTime
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val t1 = Instant.parse("2026-06-10T10:00:00Z")
    private val d1 = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun repo(factor: Double) = FakeSettingsRepository(
        AppSettings(t0, d1, null, 1.0, 0.75, 1.25),
        listOf(SettingsPeriod("p1", t0, d1, factor, 300)),
    )

    private fun viewModel(
        repo: FakeSettingsRepository,
        steps: FakeStepsSource = FakeStepsSource(),
        types: FakeActivityTypeRepository = FakeActivityTypeRepository(listOf(ActivityTypeSeeds.WALKING)),
    ) = SettingsViewModel(repo, UpdateSettingsPeriod(repo, FixedClock(t0)), flowOf(today), FixedClock(t1), steps, types.observeAll())

    private fun TestScope.collect(vm: SettingsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
    }

    @Test fun `Stepper ist bei 1,00 unten und bei 1,60 oben gesperrt`() = runTest {
        val low = viewModel(repo(1.0)).also { collect(it) }
        assertEquals(false, low.state.value.canDecrease)
        assertEquals(true, low.state.value.canIncrease)
        val high = viewModel(repo(1.6)).also { collect(it) }
        assertEquals(true, high.state.value.canDecrease)
        assertEquals(false, high.state.value.canIncrease)
    }

    @Test fun `Tipp auf plus speichert Periode ab heute und behaelt das Defizit`() = runTest {
        val repo = repo(1.2)
        val vm = viewModel(repo).also { collect(it) }
        vm.onIncrease()
        assertEquals(1.25, vm.state.value.baseFactor)
        val periods = repo.observePeriods().first().sortedBy { it.validFrom }
        assertEquals(listOf(1.2, 1.25), periods.map { it.baseFactor })
        assertEquals(listOf(300, 300), periods.map { it.targetDeficitKcal })
        assertEquals(today, periods.last().validFrom)
    }

    @Test fun `dreimal minus ab 1,20 ergibt genau 1,05`() = runTest {
        val repo = repo(1.2)
        val vm = viewModel(repo).also { collect(it) }
        repeat(3) { vm.onDecrease() }
        assertEquals(BaseFactor.snap(1.05), vm.state.value.baseFactor)
        assertEquals(1.05, vm.state.value.baseFactor)
        assertEquals(1, repo.observePeriods().first().count { it.validFrom == today })
    }

    @Test fun `Schalter und Uhrzeit der Erinnerung werden gespeichert und die Uhrzeit begrenzt`() = runTest {
        val repo = repo(1.2)
        val vm = viewModel(repo).also { collect(it) }
        assertEquals(true, vm.state.value.reminderEnabled)
        assertEquals(LocalTime.of(22, 0), vm.state.value.reminderTime)
        vm.onReminderEnabledChange(false)
        vm.onReminderTimeChange(LocalTime.of(19, 15))
        val saved = repo.observe().first()
        assertEquals(false, saved.eveningReminderEnabled)
        assertEquals(LocalTime.of(19, 15), saved.eveningReminderTime)
        assertEquals(t1, saved.updatedAt)
        assertEquals(false, vm.state.value.reminderEnabled)
        vm.onReminderTimeChange(LocalTime.of(8, 0))
        assertEquals(LocalTime.of(12, 0), repo.observe().first().eveningReminderTime)
    }

    @Test fun `Portionsgroessen werden in 0,05er-Schritten gespeichert und an den Grenzen gesperrt`() = runTest {
        val repo = repo(1.2)
        val vm = viewModel(repo).also { collect(it) }
        assertEquals(0.75, vm.state.value.portionSmall)
        assertEquals(1.25, vm.state.value.portionLarge)
        vm.onPortionSmallDecrease()
        vm.onPortionLargeIncrease()
        val saved = repo.observe().first()
        assertEquals(0.7, saved.portionFactorSmall)
        assertEquals(1.3, saved.portionFactorLarge)
        assertEquals(t1, saved.updatedAt)
        repeat(20) { vm.onPortionSmallDecrease() }
        assertEquals(0.5, repo.observe().first().portionFactorSmall)
        assertEquals(false, vm.state.value.canDecreaseSmall)
        repeat(20) { vm.onPortionLargeIncrease() }
        assertEquals(2.0, repo.observe().first().portionFactorLarge)
        assertEquals(false, vm.state.value.canIncreaseLarge)
        repeat(20) { vm.onPortionSmallIncrease() }
        assertEquals(0.95, repo.observe().first().portionFactorSmall)
        assertEquals(false, vm.state.value.canIncreaseSmall)
        repeat(20) { vm.onPortionLargeDecrease() }
        assertEquals(1.05, repo.observe().first().portionFactorLarge)
    }

    @Test fun `Sockel steht bei 3000 und wird in 500er-Schritten zwischen 0 und 10000 gespeichert`() = runTest {
        val repo = repo(1.2)
        val vm = viewModel(repo).also { collect(it) }
        assertEquals(3000, vm.state.value.stepBaseline)
        vm.onStepBaselineIncrease()
        assertEquals(3500, repo.observe().first().stepBaseline)
        assertEquals(t1, repo.observe().first().updatedAt)
        repeat(30) { vm.onStepBaselineDecrease() }
        assertEquals(0, repo.observe().first().stepBaseline)
        assertEquals(false, vm.state.value.canDecreaseBaseline)
        repeat(30) { vm.onStepBaselineIncrease() }
        assertEquals(10_000, repo.observe().first().stepBaseline)
        assertEquals(false, vm.state.value.canIncreaseBaseline)
    }

    @Test fun `Health-Connect-Status je Verfuegbarkeit und Berechtigung`() = runTest {
        fun status(a: StepsAvailability, permitted: Boolean) =
            viewModel(repo(1.2), FakeStepsSource(a, permitted)).also { collect(it) }.state.value.healthStatus
        assertEquals(HealthConnectStatus.CONNECTED, status(StepsAvailability.AVAILABLE, true))
        assertEquals(HealthConnectStatus.NOT_CONNECTED, status(StepsAvailability.AVAILABLE, false))
        assertEquals(HealthConnectStatus.NEEDS_INSTALL, status(StepsAvailability.NEEDS_INSTALL, false))
        assertEquals(HealthConnectStatus.UNAVAILABLE, status(StepsAvailability.UNAVAILABLE, false))
    }

    @Test fun `Verweigerung zeigt Hinweis bis zur Verbindung`() = runTest {
        val steps = FakeStepsSource(permitted = false)
        val vm = viewModel(repo(1.2), steps).also { collect(it) }
        assertEquals(false, vm.state.value.permissionDenied)
        vm.refreshHealthConnect(afterRequest = true)
        assertEquals(true, vm.state.value.permissionDenied)
        vm.refreshHealthConnect()
        assertEquals(true, vm.state.value.permissionDenied)
        steps.permitted = true
        vm.refreshHealthConnect(afterRequest = true)
        assertEquals(false, vm.state.value.permissionDenied)
        assertEquals(HealthConnectStatus.CONNECTED, vm.state.value.healthStatus)
    }

    @Test fun `ohne Gehen-Typ erscheint der Hinweis`() = runTest {
        val vm = viewModel(repo(1.2), types = FakeActivityTypeRepository(emptyList())).also { collect(it) }
        assertEquals(false, vm.state.value.hasWalkingType)
    }
}
