// Diese Testdatei prüft DrinksViewModel und DrinkTypeListViewModel mit Fakes aus core-domain (testFixtures): Mengen addieren und sofort speichern (ein Eintrag je Typ),
// Tageszähler je Menge (D-101: nur bei echter Literänderung, Deckel 10 l, Altbestand, Rückgängig mit Zähler, Zurücksetzen, Tageswechsel), Reiter mit Favoriten, Tageseinträgen und per onAddType hinzugefügten Typen (D-110), Rückgängig je Getränk über mehrere Schritte, gelöschter Typ, sowie Anlegen, Dublette, Mengenauswahl, Bearbeiten und Löschen der Getränketypen (D-78) sowie Favorit per Stern und im Dialog (D-110).
package de.apps.kilocoach.intake.drinks

import de.apps.kilocoach.domain.fake.FakeDrinkTypeRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.food.FakeFoodCatalog
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.SaveDrinks
import de.apps.kilocoach.domain.seed.DrinkTypeSeeds
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DrinksViewModelTest {
    private val day = LogicalDate.parse("2026-06-08")
    private val clock = FixedClock(Instant.parse("2026-06-08T10:00:00Z"))
    private val cola = DrinkTypeSeeds.COLA.id
    private val beer = DrinkTypeSeeds.BEER.id

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private class Env(clock: FixedClock) {
        val intake = FakeIntakeRepository()
        val types = FakeDrinkTypeRepository(DrinkTypeSeeds.ALL)
        val save = SaveDrinks(intake, types, clock)
    }

    private fun TestScope.vm(env: Env, date: LogicalDate = day, favorites: Boolean = false) = DrinksViewModel(date, env.types, env.intake, env.save, favorites).also {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { it.state.collect {} }
    }

    @Test fun tapAndResetSaveImmediately() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        assertTrue(vm.state.value.rows.isEmpty())

        vm.onAmount(cola, 500)
        vm.onAmount(cola, 330)
        val row = vm.state.value.rows.single()
        assertEquals(0.83, row.liters)
        assertEquals(349, row.kcal) // 0,83 * 420 = 348,6
        assertEquals(349, vm.state.value.sumKcal)
        assertEquals(1, env.intake.observeDay(day).first().size)

        vm.onAmount(beer, 500)
        assertEquals(349 + 215, vm.state.value.sumKcal)
        vm.onReset(cola)
        assertEquals(0.0, vm.state.value.rows.single { it.typeId == cola }.liters)
        assertEquals(215, vm.state.value.sumKcal)
    }

    @Test fun undoIsPerDrinkAndKeepsResetRowVisible() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        fun row(id: String) = vm.state.value.rows.single { it.typeId == id }
        vm.onAmount(cola, 500)
        assertTrue(row(cola).canUndo)
        vm.onAmount(cola, 500)
        vm.onAmount(beer, 330)
        vm.onReset(cola)
        assertEquals(0.0, row(cola).liters) // Zeile bleibt sichtbar
        assertTrue(row(cola).canUndo)
        vm.onUndo(cola) // Reset zurück; Bier unberührt
        assertEquals(1.0, row(cola).liters)
        assertEquals(0.33, row(beer).liters)
        vm.onUndo(cola) // zweiter Tipp zurück
        assertEquals(0.5, row(cola).liters)
        vm.onUndo(cola) // erster Tipp zurück: Eintrag weg, Zeile bleibt
        assertEquals(0.0, row(cola).liters)
        assertFalse(row(cola).canUndo)
        assertTrue(row(beer).canUndo)
        assertEquals(1, env.intake.observeDay(day).first().size)
        vm.onUndo(cola) // leer: kein Absturz
        assertEquals(1, env.intake.observeDay(day).first().size)
    }

    @Test fun deleteRemovesEntryRowAndHistory() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        vm.onAmount(cola, 500)
        vm.onAmount(beer, 330)
        vm.onDelete(cola)
        assertEquals(listOf(beer), vm.state.value.rows.map { it.typeId })
        assertEquals(1, env.intake.observeDay(day).first().size)
        vm.onUndo(cola) // Verlauf gelöscht: nichts passiert
        assertEquals(listOf(beer), vm.state.value.rows.map { it.typeId })
        assertEquals(1, env.intake.observeDay(day).first().size)
    }

    @Test fun capsAtTenLiters() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        repeat(11) { vm.onAmount(cola, 1000) }
        assertEquals(10.0, vm.state.value.rows.single().liters)
        assertEquals(4200, vm.state.value.sumKcal)
    }

    private suspend fun Env.entry(date: LogicalDate = day, type: String = cola) =
        intake.observeDay(date).first().single { it.drinkTypeId == type }

    @Test fun tapsAreCountedPerAmountAndShown() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        vm.onAmount(cola, 500); vm.onAmount(cola, 500); vm.onAmount(cola, 330)
        val row = vm.state.value.rows.single()
        assertEquals(1.33, row.liters)
        assertEquals(559, row.kcal) // D-15: round(1,33 * 420)
        assertEquals(mapOf(500 to 2, 330 to 1), row.taps)
        assertEquals(mapOf(500 to 2, 330 to 1), env.entry().drinkTaps)
        assertEquals(2, row.tapCount(500))
        assertEquals(1, row.tapCount(330))
        assertEquals(0, row.tapCount(200)) // kein Zähler
    }

    @Test fun undoRestoresLitersAndTapsResetClearsThem() = runTest {
        val env = Env(clock)
        val vm = vm(env)
        vm.onAmount(cola, 500); vm.onAmount(cola, 500); vm.onAmount(cola, 330)
        vm.onUndo(cola)
        assertEquals(1.0, vm.state.value.rows.single().liters)
        assertEquals(mapOf(500 to 2), vm.state.value.rows.single().taps)
        vm.onReset(cola)
        assertTrue(env.intake.observeDay(day).first().isEmpty())
        assertTrue(vm.state.value.rows.single().taps.isEmpty())
        vm.onUndo(cola)
        assertEquals(1.0, vm.state.value.rows.single().liters)
        assertEquals(mapOf(500 to 2), env.entry().drinkTaps)
        // Löschen leert ebenfalls: neuer Tipp beginnt wieder bei 1.
        vm.onDelete(cola)
        vm.onAmount(cola, 500)
        assertEquals(mapOf(500 to 1), env.entry().drinkTaps)
    }

    @Test fun capDoesNotCountTapAndKeepsUndo() = runTest {
        val env = Env(clock)
        env.save(day, mapOf(cola to 9.9), mapOf(cola to mapOf(1000 to 3)))
        val vm = vm(env)
        vm.onAmount(cola, 500)
        assertEquals(10.0, env.entry().liters)
        assertEquals(mapOf(1000 to 3, 500 to 1), env.entry().drinkTaps)
        vm.onAmount(cola, 500) // am Deckel
        assertEquals(10.0, env.entry().liters)
        assertEquals(mapOf(1000 to 3, 500 to 1), env.entry().drinkTaps)
        vm.onUndo(cola) // nimmt den letzten echten Schritt zurück
        assertEquals(9.9, env.entry().liters)
        assertEquals(mapOf(1000 to 3), env.entry().drinkTaps)
    }

    @Test fun legacyEntryWithoutTapsStartsCountingWithFirstTap() = runTest {
        val env = Env(clock)
        env.save(day, mapOf(cola to 0.5))
        val vm = vm(env)
        assertTrue(vm.state.value.rows.single().taps.isEmpty())
        vm.onAmount(cola, 500)
        assertEquals(1.0, env.entry().liters)
        assertEquals(mapOf(500 to 1), env.entry().drinkTaps)
    }

    private suspend fun Env.favorite(id: String) = types.upsert(types.observeAll().first().single { it.id == id }.copy(favorite = true))

    @Test fun tabShowsFavoritesAndDayEntriesAndDaysDoNotMix() = runTest {
        val env = Env(clock)
        env.favorite(cola)
        val other = LogicalDate.parse("2026-06-07")
        val today = vm(env, favorites = true)
        val yesterday = vm(env, other, favorites = true)
        assertEquals(listOf("Cola"), today.state.value.rows.map { it.name })
        assertEquals(listOf("Bier", "Saft"), today.state.value.addable.map { it.name })
        assertTrue(today.state.value.rows.all { it.liters == 0.0 })
        today.onAmount(cola, 500); today.onAmount(cola, 500)
        yesterday.onAmount(cola, 330)
        assertEquals(mapOf(500 to 2), today.state.value.rows.single { it.typeId == cola }.taps)
        assertEquals(mapOf(330 to 1), yesterday.state.value.rows.single { it.typeId == cola }.taps)
        assertEquals(mapOf(500 to 2), env.entry(day).drinkTaps)
        assertEquals(mapOf(330 to 1), env.entry(other).drinkTaps)
        assertEquals(420, today.state.value.sumKcal)

        // Nicht-Favorit mit Eintrag steht im Reiter, ohne Eintrag nicht.
        env.save(day, mapOf(beer to 0.5))
        assertEquals(listOf("Bier", "Cola"), today.state.value.rows.map { it.name })
        assertEquals(listOf("Saft"), today.state.value.addable.map { it.name })
        assertEquals(listOf("Bier", "Cola"), vm(env, favorites = true).state.value.rows.map { it.name })
        assertEquals(listOf("Cola"), yesterday.state.value.rows.map { it.name })
    }

    @Test fun tabWithoutFavoritesOrEntriesIsEmptyAndAddTypeShowsCardWithZeroLiters() = runTest {
        val env = Env(clock)
        val vm = vm(env, favorites = true)
        assertTrue(vm.state.value.rows.isEmpty())
        assertEquals(listOf("Bier", "Cola", "Saft"), vm.state.value.addable.map { it.name })

        vm.onAddType(beer)
        val row = vm.state.value.rows.single()
        assertEquals(beer, row.typeId)
        assertEquals(0.0, row.liters)
        assertEquals(listOf("Cola", "Saft"), vm.state.value.addable.map { it.name })
        assertTrue(env.intake.observeDay(day).first().isEmpty())

        vm.onAmount(beer, 500)
        assertEquals(0.5, vm.state.value.rows.single().liters)
        // Anderer Tag (eigenes ViewModel): Karte ohne Menge ist weg, mit Menge bleibt sie.
        val next = vm(env, LogicalDate.parse("2026-06-09"), favorites = true)
        assertTrue(next.state.value.rows.isEmpty())
        assertEquals(beer, vm(env, favorites = true).state.value.rows.single().typeId)
    }

    @Test fun sectionWithoutFavoritesIgnoresFavoriteFlag() = runTest {
        val env = Env(clock)
        env.favorite(cola)
        assertTrue(vm(env).state.value.rows.isEmpty())
    }

    @Test fun existingEntriesAreShownAndDeletedTypeCanBeReset() = runTest {
        val env = Env(clock)
        env.save(day, mapOf(cola to 0.5))
        env.types.delete(cola)
        val vm = vm(env)
        val row = vm.state.value.rows.single()
        assertEquals("Cola", row.name)
        assertEquals(210, row.kcal)
        assertTrue(row.amountsMl.isEmpty())
        vm.onReset(cola)
        assertTrue(env.intake.observeDay(day).first().isEmpty())
    }

    @Test fun starTogglesFavoriteImmediatelyWithNewUpdatedAt() = runTest {
        val env = Env(clock)
        val later = FixedClock(Instant.parse("2026-06-09T10:00:00Z"))
        val list = DrinkTypeListViewModel(env.types, later, FakeFoodCatalog())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { list.state.collect {} }
        assertTrue(list.state.value.types.none { it.favorite })
        list.onToggleFavorite(list.state.value.types.single { it.id == cola })
        val on = env.types.observeAll().first().single { it.id == cola }
        assertTrue(on.favorite)
        assertEquals(later.now(), on.updatedAt)
        list.onToggleFavorite(on)
        assertFalse(env.types.observeAll().first().single { it.id == cola }.favorite)
    }

    @Test fun dialogSwitchSetsFavoriteOnEdit() = runTest {
        val env = Env(clock)
        val list = DrinkTypeListViewModel(env.types, clock, FakeFoodCatalog())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { list.state.collect {} }
        list.onEdit(list.state.value.types.single { it.id == cola })
        assertFalse(list.state.value.edit!!.favorite)
        list.onFavoriteChange(true)
        list.onSave()
        assertTrue(env.types.observeAll().first().single { it.id == cola }.favorite)
    }

    @Test fun typeListCreateEditDelete() = runTest {
        val env = Env(clock)
        var n = 0
        val list = DrinkTypeListViewModel(env.types, clock, FakeFoodCatalog(), newId = { "n${n++}" })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { list.state.collect {} }
        assertEquals(listOf("Bier", "Cola", "Saft"), list.state.value.types.map { it.name })

        list.onNew()
        assertEquals(setOf(200, 330, 500), list.state.value.edit?.amountsMl)
        assertTrue(list.state.value.edit!!.favorite)
        list.onNameChange("bier")
        list.onKcalChange("0")
        list.onToggleAmount(200); list.onToggleAmount(330); list.onToggleAmount(500)
        list.onSave()
        val v = list.state.value.edit?.validation
        assertEquals(IntakeError.DUPLICATE, v?.nameError)
        assertEquals(IntakeError.OUT_OF_RANGE, v?.kcalError)
        assertTrue(v?.amountsInvalid == true)

        list.onNameChange("Spezi"); list.onKcalChange("400"); list.onToggleAmount(750)
        list.onSave()
        assertNull(list.state.value.edit)
        val spezi = env.types.observeAll().first().single { it.name == "Spezi" }
        assertEquals(listOf(750), spezi.amountsMl)
        assertEquals(400, spezi.kcalPerLiter)
        assertTrue(spezi.favorite)

        // Bearbeiten: kcal/l ändern lässt bestehende Einträge unberührt.
        env.save(day, mapOf(cola to 0.5))
        list.onEdit(env.types.observeAll().first().single { it.id == cola })
        list.onKcalChange("400")
        list.onSave()
        assertEquals(400, env.types.observeAll().first().single { it.id == cola }.kcalPerLiter)
        assertEquals(210, env.intake.observeDay(day).first().single().kcal)

        // Löschen mit Bestätigung; der Eintrag bleibt.
        list.onEdit(env.types.observeAll().first().single { it.id == cola })
        list.onDeleteRequest()
        assertTrue(list.state.value.edit!!.confirmDelete)
        list.onDeleteConfirm()
        assertNull(env.types.observeAll().first().singleOrNull { it.id == cola })
        assertNotNull(env.intake.observeDay(day).first().singleOrNull())
    }
}
