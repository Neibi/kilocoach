// Diese Testdatei prüft die Katalogsuche im Getränke-Dialog (D-106): Filter auf Getränkegruppen, Entprellung, Übernahme von Name und kcal/l, Kürzung auf 60 Zeichen.
// Sie nutzt FakeDrinkTypeRepository und FakeFoodCatalog aus core-domain (testFixtures) und folgt dem Aufbau von DrinksViewModelTest.
package de.apps.kilocoach.intake.drinks

import de.apps.kilocoach.domain.fake.FakeDrinkTypeRepository
import de.apps.kilocoach.domain.food.FakeFoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.domain.intake.DrinkTypeValidator
import de.apps.kilocoach.domain.time.FixedClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DrinkTypeListViewModelTest {
    private val clock = FixedClock(Instant.parse("2026-06-08T10:00:00Z"))
    private val liqueur = FoodItem("P546000", "Eierlikör", 294.0)
    private val catalog = FakeFoodCatalog(
        listOf(liqueur, FoodItem("N100000", "Eistee", 20.4), FoodItem("C100000", "Eierkuchen", 200.0), FoodItem("H100000", "Käse, Gouda", 350.0)),
    )

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.vm(items: FakeFoodCatalog = catalog) = DrinkTypeListViewModel(FakeDrinkTypeRepository(), clock, items).also {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { it.state.collect {} }
    }

    @Test fun searchIsDebouncedAndOnlyFindsDrinks() = runTest {
        val vm = vm()
        vm.onNew()
        vm.onOpenCatalog()
        vm.onCatalogQuery("eier")
        advanceTimeBy(200)
        runCurrent()
        assertTrue(vm.state.value.edit!!.catalog!!.results.isEmpty())
        advanceTimeBy(150)
        runCurrent()
        assertEquals(listOf("Eierlikör"), vm.state.value.edit!!.catalog!!.results.map { it.name })

        vm.onCatalogQuery("Käse")
        advanceTimeBy(400)
        runCurrent()
        assertTrue(vm.state.value.edit!!.catalog!!.results.isEmpty())
    }

    @Test fun pickFillsNameAndKcalAndClosesSheet() = runTest {
        val vm = vm()
        vm.onNew()
        vm.onOpenCatalog()
        vm.onCatalogPick(liqueur)
        val edit = vm.state.value.edit!!
        assertEquals("Eierlikör", edit.name)
        assertEquals("2940", edit.kcalText)
        assertNull(edit.catalog)
        assertEquals(setOf(200, 330, 500), edit.amountsMl) // Mengen bleiben unverändert
        assertNotNull(DrinkTypeValidator.validate(edit.name, edit.kcalText, edit.amountsMl, emptyList()).input)
    }

    @Test fun pickRoundsKcalAndTruncatesName() = runTest {
        val vm = vm()
        vm.onNew()
        vm.onOpenCatalog()
        vm.onCatalogPick(FoodItem("N1", "x".repeat(80), 20.46))
        val edit = vm.state.value.edit!!
        assertEquals(60, edit.name.length)
        assertEquals("205", edit.kcalText)
    }

    @Test fun dismissClosesSheetOnly() = runTest {
        val vm = vm()
        vm.onNew()
        vm.onNameChange("Test")
        vm.onOpenCatalog()
        vm.onCatalogDismiss()
        assertNull(vm.state.value.edit!!.catalog)
        assertEquals("Test", vm.state.value.edit!!.name)
    }
}
