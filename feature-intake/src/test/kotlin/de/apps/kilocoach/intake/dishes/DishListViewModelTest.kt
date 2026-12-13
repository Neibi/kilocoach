// Diese Testdatei prüft DishListViewModel mit Fakes aus core-domain (testFixtures): Favoriten alphabetisch, Stern, Sheet-Liste mit Suche, Hinzufügen für den gewählten Tag mit Rückgängig
// (Eintrag weg, lastUsedAt bleibt); neue Gerichte sind Favoriten (D-113), Ersetzen behält das Flag, Anlegen, Dublette, Bearbeiten (alter Eintrag bleibt), Löschen mit Bestätigung. Jetzt ist 2026-06-10 17:00 UTC. Dazu 43: neue Gerichte tragen die Herkunft MANUAL (D-113).
package de.apps.kilocoach.intake.dishes

import de.apps.kilocoach.domain.fake.FakeDishRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.intake.AddDishToDay
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class DishListViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val now = Instant.parse("2026-06-10T17:00:00Z")
    private val day = LogicalDate.parse("2026-06-08")
    private val clock = FixedClock(now)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun dish(id: String, name: String, kcal: Int = 100, used: String? = null, fav: Boolean = true) =
        Dish(id, t0, name, kcal, used?.let { Instant.parse(it) }, favorite = fav)

    private inner class Env(dishes: List<Dish> = emptyList()) {
        val dishes = FakeDishRepository(dishes)
        val intake = FakeIntakeRepository()
        private var ids = 0
        val vm = DishListViewModel(
            this.dishes, intake, AddDishToDay(this.dishes, intake, clock, newId = { "e${ids++}" }), clock, newId = { "d${ids++}" },
        )
        suspend fun entries() = intake.observeDay(day).first()
        suspend fun stored() = dishes.observeAll().first()
    }

    private fun kotlinx.coroutines.test.TestScope.collect(env: Env) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.state.collect {} }
    }

    @Test fun listShowsOnlyFavoritesAlphabetically() = runTest {
        val env = Env(listOf(dish("A", "birne"), dish("B", "Zimt", fav = false), dish("C", "Apfel"), dish("D", "ananas", fav = false)))
        collect(env)
        assertEquals(listOf("C", "A"), env.vm.state.value.favorites.map { it.id })
        assertEquals(listOf("D", "B"), env.vm.state.value.others.map { it.id })
    }

    @Test fun toggleFavoriteSwitchesBothWaysAndUpdatesTimestamp() = runTest {
        val env = Env(listOf(dish("A", "Apfel", fav = false)))
        collect(env)
        env.vm.onToggleFavorite(env.stored().single())
        assertEquals(true, env.stored().single().favorite)
        assertEquals(now, env.stored().single().updatedAt)
        assertEquals(emptyList(), env.vm.state.value.others)
        env.vm.onToggleFavorite(env.stored().single())
        assertEquals(false, env.stored().single().favorite)
        assertEquals(listOf("A"), env.vm.state.value.others.map { it.id })
        assertEquals(emptyList(), env.vm.state.value.favorites)
    }

    @Test fun searchFiltersOthersOnly() = runTest {
        val env = Env(listOf(dish("A", "Apfelkuchen", fav = false), dish("B", "Birne", fav = false), dish("C", "Apfelmus")))
        collect(env)
        env.vm.onSearchChange("APFEL")
        assertEquals(listOf("A"), env.vm.state.value.others.map { it.id })
        assertEquals(listOf("C"), env.vm.state.value.favorites.map { it.id })
        env.vm.onSearchChange("")
        assertEquals(listOf("A", "B"), env.vm.state.value.others.map { it.id })
    }

    @Test fun pickingFromOthersAddsEntryWithoutChangingFlag() = runTest {
        val env = Env(listOf(dish("A", "Apfel", fav = false)))
        collect(env)
        env.vm.onDishClick(env.stored().single(), day)
        assertEquals("A", env.entries().single().dishId)
        assertEquals(false, env.stored().single().favorite)
    }

    @Test fun newDishIsFavoriteAndReplaceKeepsFlag() = runTest {
        val env = Env(listOf(dish("P", "Pizza", fav = false)))
        collect(env)
        env.vm.onNewDish()
        env.vm.onNameChange("Suppe")
        env.vm.onKcalChange("200")
        env.vm.onSave()
        assertEquals(true, env.stored().first { it.name == "Suppe" }.favorite)
        SaveDish(env.dishes, clock)("pizza", "650", replace = true)
        val pizza = env.stored().first { it.id == "P" }
        assertEquals(650, pizza.kcal)
        assertEquals(false, pizza.favorite)
    }

    @Test fun clickAddsEntryForChosenDayAndMovesToTop() = runTest {
        val env = Env(listOf(dish("A", "A", used = "2026-06-10T10:00:00Z"), dish("B", "Birne", 90)))
        collect(env)
        env.vm.onDishClick(env.stored().first { it.id == "B" }, day)
        val entry = env.entries().single()
        assertEquals(IntakeSource.DISH, entry.source)
        assertEquals("B", entry.dishId)
        assertEquals(90, entry.kcal)
        assertEquals(entry, env.vm.state.value.added)
        assertEquals(now, env.stored().first { it.id == "B" }.lastUsedAt)
    }

    @Test fun undoRemovesEntryButKeepsLastUsed() = runTest {
        val env = Env(listOf(dish("B", "Birne")))
        collect(env)
        env.vm.onDishClick(env.stored().single(), day)
        env.vm.onUndoAdd()
        assertEquals(emptyList(), env.entries())
        assertNull(env.vm.state.value.added)
        assertEquals(now, env.stored().single().lastUsedAt)
    }

    @Test fun createDish() = runTest {
        val env = Env()
        collect(env)
        env.vm.onNewDish()
        env.vm.onNameChange(" Quesadilla ")
        env.vm.onKcalChange("700")
        env.vm.onSave()
        val saved = env.stored().single()
        assertEquals("Quesadilla", saved.name)
        assertEquals(700, saved.kcal)
        assertNull(saved.lastUsedAt)
        assertEquals(DishOrigin.MANUAL, saved.origin)
        assertNull(env.vm.state.value.edit)
    }

    @Test fun duplicateNameIsRejectedOnCreateAndEdit() = runTest {
        val env = Env(listOf(dish("1", "Pizza"), dish("2", "Salat")))
        collect(env)
        env.vm.onNewDish()
        env.vm.onNameChange("PIZZA")
        env.vm.onKcalChange("500")
        env.vm.onSave()
        assertEquals(IntakeError.DUPLICATE, env.vm.state.value.edit?.errors?.get(IntakeField.NAME))
        assertEquals(2, env.stored().size)
        env.vm.onDismiss()
        env.vm.onEditDish(env.stored().first { it.id == "2" })
        env.vm.onNameChange("pizza")
        env.vm.onSave()
        assertEquals(IntakeError.DUPLICATE, env.vm.state.value.edit?.errors?.get(IntakeField.NAME))
    }

    private val withComposition = MealComposition.fromEstimate(MealEstimate("Brot", listOf(EstimatedComponent("Brot", 100, 250.0))), null)

    @Test fun editOfDishWithCompositionOpensDishPageInsteadOfDialog() = runTest {
        val env = Env(listOf(dish("P", "Pizza", 700).copy(composition = withComposition)))
        collect(env)
        env.vm.onEditDish(env.stored().single())
        assertNull(env.vm.state.value.edit)
        assertEquals(DishPageTarget("P", "Pizza"), env.vm.openDish.first())
    }

    @Test fun editWithComponentsClosesDialogAndOpensPageWithName() = runTest {
        val env = Env(listOf(dish("P", "Pizza", 700)))
        collect(env)
        env.vm.onNewDish()
        env.vm.onNameChange(" Suppe ")
        env.vm.onEditWithComponents()
        assertNull(env.vm.state.value.edit)
        assertEquals(DishPageTarget(null, "Suppe"), env.vm.openDish.first())
        env.vm.onEditDish(env.stored().single())
        env.vm.onEditWithComponents()
        assertEquals(DishPageTarget("P", "Pizza"), env.vm.openDish.first())
    }

    @Test fun clickOnDishWithCompositionCopiesIt() = runTest {
        val env = Env(listOf(dish("P", "Pizza", 700).copy(composition = withComposition)))
        collect(env)
        env.vm.onDishClick(env.stored().single(), day)
        assertEquals(withComposition, env.entries().single().composition)
    }

    @Test fun invalidKcalShowsError() = runTest {
        val env = Env()
        collect(env)
        env.vm.onNewDish()
        env.vm.onNameChange("X")
        env.vm.onKcalChange("5001")
        env.vm.onSave()
        assertEquals(IntakeError.OUT_OF_RANGE, env.vm.state.value.edit?.errors?.get(IntakeField.KCAL))
        assertEquals(emptyList(), env.stored())
    }

    @Test fun editChangesOnlyFutureEntries() = runTest {
        val env = Env(listOf(dish("P", "Pizza", 700)))
        collect(env)
        env.vm.onDishClick(env.stored().single(), day)
        env.vm.onEditDish(env.stored().single())
        env.vm.onKcalChange("800")
        env.vm.onSave()
        env.vm.onDishClick(env.stored().single(), day)
        assertEquals(listOf(700, 800), env.entries().sortedBy { it.timestamp.toString() + it.id }.map { it.kcal })
        assertEquals(800, env.stored().single().kcal)
    }

    @Test fun deleteNeedsConfirmationAndKeepsEntries() = runTest {
        val env = Env(listOf(dish("P", "Pizza", 700)))
        collect(env)
        env.vm.onDishClick(env.stored().single(), day)
        env.vm.onEditDish(env.stored().single())
        env.vm.onDeleteRequest()
        assertEquals(true, env.vm.state.value.edit?.confirmDelete)
        env.vm.onDeleteCancel()
        assertEquals(1, env.stored().size)
        env.vm.onDeleteRequest()
        env.vm.onDeleteConfirm()
        assertEquals(emptyList(), env.stored())
        assertNotNull(env.entries().singleOrNull())
        assertNull(env.vm.state.value.edit)
    }
}
