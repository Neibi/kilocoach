// Diese Testdatei prüft PhotoViewModel mit Fake-Estimator, FakeFoodCatalog und FakeIntakeRepository: Vorschlag 667 kcal, Regler 495/315/525, kcal-Überschreiben und Speichern (PHOTO_AI),
// Fallback Pizza (638/1063), Portionsfaktor 0,60 aus den Einstellungen, Fehlerarten, Abbrechen (Job beendet, Temp-Datei gelöscht) und Löschen nach Speichern.
// Dazu 27: bei einem Gerätemodell (Nano) bleibt der Anbietername leer, die Übertragungszeile entfällt.
// Dazu 43 (D-113): Herkunft der Gerichte aus „Zur Gerichteliste“ (Foto PHOTO, manueller Modus MANUAL, Eintrag nach Quelle, Ersetzen übernimmt die neue Herkunft und behält den Favoriten) und der Kopier-Modus copyOf (neuer Eintrag, Original unverändert).
// Dazu 26d: „Zur Gerichteliste“ legt Name und kcal (auch mit Override) im FakeDishRepository an, eine Dublette wird gemeldet und nicht doppelt angelegt.
// Dazu 26c: neuer Eintrag speichert die Komposition; Bearbeiten-Modus mit entryId (Laden samt kcal-Override, Speichern = Update mit gleicher id, Löschen, fehlender oder kompositionsloser Eintrag = CLOSE).
// Dazu 36b: Gericht-Modus (Laden mit/ohne Komposition und leer, Speichern mit rebased, Dublette, Löschen, fehlendes Gericht) und „Zur Gerichteliste“ mit Komposition und Ersetzen-Dialog.
// Dazu die Bearbeiten-Seite (26a): Gramm/Gesamtgewicht/Sperre/Löschen über MealComposition, Kappungshinweis, Suche mit Entprellung, BLS-Wahl, eigener Wert, Hinzufügen, Zurücksetzen und Rückgängig.
package de.apps.kilocoach.intake.photo

import de.apps.kilocoach.aiestimation.CalorieEstimator
import de.apps.kilocoach.aiestimation.EstimateError
import de.apps.kilocoach.aiestimation.EstimateResult
import de.apps.kilocoach.aiestimation.EstimatorCapability
import de.apps.kilocoach.domain.fake.FakeDishRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.food.FakeFoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.RepeatIntake
import de.apps.kilocoach.domain.intake.UpdatePhotoIntake
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.meal.PortionChoice
import de.apps.kilocoach.domain.meal.PortionFactors
import de.apps.kilocoach.domain.meal.ResolveComponents
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoViewModelTest {
    @get:Rule val tmp = TemporaryFolder()

    private val day = LogicalDate.parse("2026-06-08")
    private val clock = FixedClock(Instant.parse("2026-06-10T17:00:00Z"))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    /** Σ 420 g, 667 kcal ohne BLS-Treffer (Beispiel aus Aufgabe 25b). */
    private val fourComponents = MealEstimate(
        "Spaghetti Bolognese",
        listOf(
            EstimatedComponent("Spaghetti, gekocht", 250, 150.0),
            EstimatedComponent("Bolognese-Soße", 150, 110.0),
            EstimatedComponent("Parmesan", 10, 390.0),
            EstimatedComponent("Olivenöl", 10, 880.0),
        ),
    )

    private class FakeEstimator(var result: EstimateResult) : CalorieEstimator {
        var gate: CompletableDeferred<Unit>? = null
        var cancelled = false
        var calls = 0
        override suspend fun capability() = EstimatorCapability.AVAILABLE
        override suspend fun estimate(image: ByteArray): EstimateResult {
            calls++
            try {
                gate?.await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                cancelled = true
                throw e
            }
            return result
        }
    }

    private inner class Env(
        result: EstimateResult = EstimateResult.Success(fourComponents),
        val factors: PortionFactors = PortionFactors(),
        var readFails: Boolean = false,
        /** Katalog nur für die Suche im Sheet; der BLS-Abgleich beim Schätzen bleibt leer (Ausgangslage A mit KI-Werten). */
        val catalog: List<FoodItem> = emptyList(),
        seed: List<IntakeEntry> = emptyList(),
        entryId: String? = null,
        dishMode: Boolean = false,
        dishId: String? = null,
        dishName: String = "",
        manualMode: Boolean = false,
        copyOf: String? = null,
        dishSeed: List<Dish> = emptyList(),
        onDevice: Boolean = false,
    ) {
        val estimator = FakeEstimator(result)
        val intake = FakeIntakeRepository(seed)
        val dishes = FakeDishRepository(dishSeed)
        val store = TempPhotoStore(File(tmp.root, "capture"))
        val vm = PhotoViewModel(
            date = { day },
            estimator = estimator,
            resolveComponents = { ResolveComponents(FakeFoodCatalog())(it) },
            addManualIntake = AddManualIntake(intake, clock, newId = { "p1" }),
            updatePhotoIntake = UpdatePhotoIntake(intake, clock),
            intakeRepository = intake,
            readFactors = { factors },
            providerName = { "OpenRouter" },
            onDevice = { onDevice },
            readImage = { if (readFails) error("kaputt") else byteArrayOf(1, 2, 3) },
            tempStore = store,
            foodCatalog = FakeFoodCatalog(catalog),
            saveDish = SaveDish(dishes, clock, newId = { "d1" }),
            entryId = entryId,
            dishRepository = dishes,
            dishMode = dishMode,
            dishId = dishId,
            dishName = dishName,
            manualMode = manualMode,
            repeatIntake = RepeatIntake(intake, clock, newId = { "copy1" }),
            copyOf = copyOf,
        )

        /** Kamera-Weg: Temp-Datei anlegen, Aufnahme melden. */
        fun capture(): File {
            val file = vm.newCaptureFile()
            file.writeText("jpeg")
            vm.onCaptured("content://capture/${file.name}")
            return file
        }

        fun suggestion() = assertIs<PhotoState.Suggestion>(vm.state.value)
    }

    @Test fun `Anbietername ist bei Gerätemodell leer`() = runTest {
        assertEquals("OpenRouter", Env().vm.provider.value)
        assertEquals("", Env(onDevice = true).vm.provider.value)
    }

    @Test fun `Vorschlag mit vier Bestandteilen ergibt 667 kcal und Regler 495 315 525`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        val s = env.suggestion()
        assertEquals(667, s.kcal)
        assertEquals(420, s.totalGrams)
        assertEquals(listOf(315, 420, 525), s.rows.map { it.grams })
        assertEquals(495, s.rows.first().kcal)
        env.vm.onPortion(PortionChoice.SMALL)
        assertEquals(315, env.suggestion().totalGrams)
        assertEquals(495, env.suggestion().kcal)
        assertEquals(PortionChoice.SMALL, env.suggestion().composition.portion)
    }

    @Test fun `kcal von Hand gilt bis der Regler wieder rechnet und Speichern erzeugt PHOTO_AI`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onKcalChange("600")
        env.vm.onNameChange("Pasta")
        assertEquals(600, env.suggestion().kcal)
        env.vm.onSave()
        val entry = env.intake.observeDay(day).first().single()
        assertEquals(600, entry.kcal)
        assertEquals("Pasta", entry.name)
        assertEquals(IntakeSource.PHOTO_AI, entry.source)
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
        env.vm.onPortion(PortionChoice.LARGE)
        assertEquals(525, env.suggestion().totalGrams)
        assertEquals(null, env.suggestion().kcalOverride)
        assertEquals(env.suggestion().composition.kcal(), env.suggestion().kcal)
    }

    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val composition = MealComposition.fromEstimate(fourComponents, null)

    private fun photoEntry(kcal: Int, comp: MealComposition? = composition, source: IntakeSource = IntakeSource.PHOTO_AI) =
        IntakeEntry("e1", t0, day, t0, "Mein Gericht", kcal, source, null, null, null, comp)

    @Test fun `neuer Foto-Eintrag speichert die Komposition`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onSave()
        assertEquals(env.suggestion().composition, env.intake.observeDay(day).first().single().composition)
    }

    @Test fun `Laden mit entryId ergibt Vorschlag ohne Kamera und mit gespeichertem kcal-Wert`() = runTest {
        val env = Env(seed = listOf(photoEntry(500)), entryId = "e1")
        val s = env.suggestion()
        assertEquals(composition, s.composition)
        assertEquals("Mein Gericht", s.name)
        assertEquals(500, s.kcalOverride)
        assertEquals(500, s.kcal)
        assertFalse(env.vm.consumeAutoLaunch())
    }

    @Test fun `Laden ohne Abweichung setzt keinen kcal-Override`() = runTest {
        val env = Env(seed = listOf(photoEntry(composition.kcal())), entryId = "e1")
        assertEquals(null, env.suggestion().kcalOverride)
    }

    @Test fun `Speichern im Bearbeiten-Modus aktualisiert den Eintrag ohne zweiten`() = runTest {
        val env = Env(seed = listOf(photoEntry(composition.kcal())), entryId = "e1")
        env.vm.onNameChange("Neu")
        env.vm.onPortion(PortionChoice.SMALL)
        env.vm.onSave()
        val all = env.intake.observeDay(day).first()
        val e = all.single()
        assertEquals("e1", e.id)
        assertEquals("Neu", e.name)
        assertEquals(495, e.kcal)
        assertEquals(PortionChoice.SMALL, e.composition?.portion)
        assertEquals(t0, e.timestamp)
        assertEquals(clock.now(), e.updatedAt)
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
    }

    @Test fun `Kopier-Modus laedt wie Bearbeiten und Speichern legt neuen Eintrag an, Original bleibt`() = runTest {
        val original = photoEntry(composition.kcal())
        val env = Env(seed = listOf(original), copyOf = "e1")
        val s = env.suggestion()
        assertEquals(composition, s.composition)
        assertFalse(env.vm.consumeAutoLaunch())
        assertTrue(env.vm.copyMode)
        assertFalse(env.vm.editingEntry)
        env.vm.onPortion(PortionChoice.SMALL)
        env.vm.onSave()
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
        val all = env.intake.observeDay(day).first().associateBy { it.id }
        assertEquals(setOf("e1", "copy1"), all.keys)
        assertEquals(original, all.getValue("e1"))
        val copy = all.getValue("copy1")
        assertEquals(495, copy.kcal)
        assertEquals(PortionChoice.SMALL, copy.composition?.portion)
        assertEquals(IntakeSource.PHOTO_AI, copy.source)
        assertEquals(clock.now(), copy.timestamp)
    }

    @Test fun `Herkunft des Gerichts aus Foto ist PHOTO`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onAddToDishes()
        assertEquals(DishOrigin.PHOTO, env.dishes.observeAll().first().single().origin)
    }

    @Test fun `Herkunft des Gerichts im manuellen Modus ist MANUAL`() = runTest {
        val env = Env(manualMode = true, dishName = "Eigenes")
        env.vm.onOpenFoodSheet(null)
        env.vm.onSheetQuery("Brot")
        env.vm.onSheetKcal("250")
        env.vm.onApplyOwnValue()
        env.vm.onSheetGrams("100")
        env.vm.onSheetAdd()
        env.vm.onAddToDishes()
        assertEquals(DishOrigin.MANUAL, env.dishes.observeAll().first().single().origin)
    }

    @Test fun `Herkunft des Gerichts aus gespeichertem Eintrag folgt seiner Quelle`() = runTest {
        val manual = Env(seed = listOf(photoEntry(composition.kcal(), source = IntakeSource.MANUAL)), entryId = "e1")
        manual.vm.onAddToDishes()
        assertEquals(DishOrigin.MANUAL, manual.dishes.observeAll().first().single().origin)
        val photo = Env(seed = listOf(photoEntry(composition.kcal())), entryId = "e1")
        photo.vm.onAddToDishes()
        assertEquals(DishOrigin.PHOTO, photo.dishes.observeAll().first().single().origin)
    }

    @Test fun `Ersetzen uebernimmt die neue Herkunft und behaelt den Favoriten`() = runTest {
        val old = Dish("x", t0, "spaghetti bolognese", 500, null, origin = DishOrigin.MANUAL, favorite = true)
        val env = Env(dishSeed = listOf(old))
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onAddToDishes()
        env.vm.onReplaceConfirm()
        val dish = env.dishes.observeAll().first().single()
        assertEquals(DishOrigin.PHOTO, dish.origin)
        assertTrue(dish.favorite)
    }

    @Test fun `Loeschen fragt nach und entfernt den Eintrag`() = runTest {
        val env = Env(seed = listOf(photoEntry(500)), entryId = "e1")
        env.vm.onDeleteRequest()
        assertTrue(env.vm.edit.value.confirmDelete)
        env.vm.onDeleteCancel()
        assertEquals(1, env.intake.observeDay(day).first().size)
        env.vm.onDeleteRequest()
        env.vm.onDeleteConfirm()
        assertEquals(0, env.intake.observeDay(day).first().size)
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
    }

    @Test fun `fehlender Eintrag oder ohne Komposition schliesst`() = runTest {
        assertEquals(PhotoEvent.CLOSE, Env(entryId = "gibtsnicht").vm.events.first())
        assertEquals(PhotoEvent.CLOSE, Env(seed = listOf(photoEntry(500, comp = null)), entryId = "e1").vm.events.first())
    }

    @Test fun `geleertes oder ungueltiges kcal-Feld sperrt Speichern`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onKcalChange("")
        assertFalse(env.suggestion().canSave)
        env.vm.onSave()
        assertEquals(0, env.intake.observeDay(day).first().size)
        env.vm.onKcalChange("5001")
        assertFalse(env.suggestion().canSave)
        env.vm.onKcalChange("5000")
        assertTrue(env.suggestion().canSave)
    }

    @Test fun `Fallback Pizza hat keine Bestandteile und Regler 638 und 1063`() = runTest {
        val env = Env(EstimateResult.Success(MealEstimate("Pizza", emptyList(), 850)))
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        val s = env.suggestion()
        assertFalse(s.composition.editable)
        assertEquals(850, s.kcal)
        assertEquals(listOf(638, 850, 1063), s.rows.map { it.kcal })
        env.vm.onPortion(PortionChoice.SMALL)
        assertEquals(638, env.suggestion().kcal)
        env.vm.onPortion(PortionChoice.LARGE)
        assertEquals(1063, env.suggestion().kcal)
    }

    @Test fun `Portionsfaktor klein 0,60 aus den Einstellungen ergibt 252 g`() = runTest {
        val env = Env(factors = PortionFactors.snapped(0.6, 1.25))
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        assertEquals(252, env.suggestion().rows.first { it.choice == PortionChoice.SMALL }.grams)
        env.vm.onPortion(PortionChoice.SMALL)
        assertEquals(252, env.suggestion().totalGrams)
    }

    @Test fun `RateLimited und NoKey werden Fehlerarten`() = runTest {
        val env = Env(EstimateResult.Failure(EstimateError.RateLimited))
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        assertEquals(PhotoState.Error(PhotoErrorKind.RATE_LIMITED), env.vm.state.value)
        env.estimator.result = EstimateResult.Failure(EstimateError.NoKey)
        env.vm.onEstimate()
        assertEquals(PhotoState.Error(PhotoErrorKind.NO_KEY), env.vm.state.value)
        env.estimator.result = EstimateResult.Success(fourComponents)
        env.vm.onEstimate()
        assertIs<PhotoState.Suggestion>(env.vm.state.value)
    }

    @Test fun `unlesbares Foto ergibt Fehler Foto nicht lesbar`() = runTest {
        val env = Env(readFails = true)
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        assertEquals(PhotoState.Error(PhotoErrorKind.UNREADABLE), env.vm.state.value)
        assertEquals(0, env.estimator.calls)
    }

    @Test fun `Abbrechen waehrend Loading beendet den Job und loescht die Temp-Datei`() = runTest {
        val env = Env()
        env.estimator.gate = CompletableDeferred()
        val file = env.capture()
        assertTrue(file.exists())
        env.vm.onEstimate()
        assertEquals(PhotoState.Loading, env.vm.state.value)
        env.vm.onCancel()
        assertTrue(env.estimator.cancelled)
        assertFalse(file.exists())
        assertEquals(PhotoState.Idle, env.vm.state.value)
    }

    @Test fun `Abbrechen bei Galerie-Foto geht zurueck zur Vorschau`() = runTest {
        val env = Env()
        env.estimator.gate = CompletableDeferred()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onCancel()
        assertTrue(env.estimator.cancelled)
        assertEquals(PhotoState.Preview("content://media/1"), env.vm.state.value)
    }

    @Test fun `Temp-Datei ist nach Fehler und nach Speichern geloescht`() = runTest {
        val failing = Env(EstimateResult.Failure(EstimateError.Network))
        val f1 = failing.capture()
        failing.vm.onEstimate()
        assertFalse(f1.exists())
        val ok = Env()
        val f2 = ok.capture()
        ok.vm.onEstimate()
        assertFalse(f2.exists())
        ok.vm.onSave()
        assertEquals(PhotoEvent.SAVED, ok.vm.events.first())
    }

    @Test fun `abgebrochene Kamera ohne Foto schliesst und loescht die Datei`() = runTest {
        val env = Env()
        val file = env.vm.newCaptureFile()
        env.vm.onCaptureCancelled()
        assertFalse(file.exists())
        assertEquals(PhotoEvent.CLOSE, env.vm.events.first())
    }

    @Test fun `Auto-Start nur einmal`() = runTest {
        val env = Env()
        assertTrue(env.vm.consumeAutoLaunch())
        assertFalse(env.vm.consumeAutoLaunch())
    }

    // --- Bearbeiten-Seite (26a), Ausgangslage A: 250/150/10/10 g, G 420, Ids c0..c3 ---

    private fun TestScope.estimated(catalog: List<FoodItem> = emptyList()): Env {
        val env = Env(catalog = catalog)
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        return env
    }

    private fun Env.grams() = suggestion().composition.components.map { it.grams }

    @Test fun `Spaghetti 200 ergibt T1 und sperrt`() = runTest {
        val env = estimated()
        env.vm.onComponentGrams("c0", 200)
        assertEquals(listOf(200, 194, 13, 13), env.grams())
        assertTrue(env.suggestion().composition.components[0].locked)
        assertTrue(env.vm.edit.value.clamped.isEmpty())
    }

    @Test fun `Sosse 250 wird auf 220 gekappt mit Hinweis der beim naechsten Aendern verschwindet`() = runTest {
        val env = estimated()
        env.vm.onComponentGrams("c0", 200)
        env.vm.onComponentGrams("c1", 250)
        assertEquals(220, env.suggestion().composition.components[1].grams)
        assertEquals(ClampHint(220, 420), env.vm.edit.value.clamped["c1"])
        env.vm.onComponentGrams("c1", 100)
        assertTrue(env.vm.edit.value.clamped.isEmpty())
    }

    @Test fun `Gesamtgewicht 520 ergibt T3 und ADJUSTED, Kcal-Eingabe entfaellt`() = runTest {
        val env = estimated()
        env.vm.onKcalChange("700")
        env.vm.onComponentGrams("c0", 200)
        env.vm.onTotalGrams(520)
        assertEquals(listOf(200, 282, 19, 19), env.grams())
        assertEquals(PortionChoice.ADJUSTED, env.suggestion().composition.portion)
        assertEquals(null, env.suggestion().kcalOverride)
    }

    @Test fun `Gesamtgewicht-Schloss umschalten, Zutat aendern, Reset schliesst`() = runTest {
        val env = estimated()
        assertFalse(env.suggestion().composition.totalOpen)
        env.vm.onToggleTotalLock()
        assertTrue(env.suggestion().composition.totalOpen)
        env.vm.onComponentGrams("c0", 300)
        assertEquals(listOf(300, 150, 10, 10), env.grams())
        assertEquals(470, env.suggestion().totalGrams)
        assertTrue(env.vm.edit.value.clamped.isEmpty())
        env.vm.onReset()
        assertFalse(env.suggestion().composition.totalOpen)
        assertEquals(listOf(250, 150, 10, 10), env.grams())
    }

    @Test fun `Schloss Loeschen und letzter Bestandteil`() = runTest {
        val env = estimated()
        env.vm.onComponentGrams("c0", 200)
        env.vm.onToggleLock("c0")
        assertFalse(env.suggestion().composition.components[0].locked)
        assertEquals(listOf(200, 194, 13, 13), env.grams())
        env.vm.onRemoveComponent("c3")
        assertEquals(407, env.suggestion().totalGrams)
    }

    @Test fun `Suche spag mit Entpruellung liefert Ergebnisse und Auswahl 158 setzt BLS`() = runTest {
        val spag = FoodItem("B158", "Spaghetti, gekocht", 158.0)
        val env = estimated(listOf(spag, FoodItem("B2", "Butter", 741.0)))
        env.vm.onOpenFoodSheet("c0")
        assertEquals("Spaghetti, gekocht", env.vm.edit.value.sheet?.query)
        env.vm.onSheetQuery("spag")
        advanceTimeBy(299)
        assertTrue(env.vm.edit.value.sheet!!.results.isEmpty())
        advanceTimeBy(2)
        assertEquals(listOf(spag), env.vm.edit.value.sheet!!.results)
        env.vm.onPickFood(spag)
        val c = env.suggestion().composition.components[0]
        assertEquals(listOf("Spaghetti, gekocht", 158.0, KcalSource.BLS, "B158"), listOf(c.name, c.kcalPer100g, c.source, c.blsCode))
        assertEquals(listOf(250, 150, 10, 10), env.grams())
        assertEquals(null, env.vm.edit.value.sheet)
    }

    @Test fun `Eigener Wert setzt USER und behaelt den Namen, Grenzen 0 bis 900`() = runTest {
        val env = estimated()
        env.vm.onOpenFoodSheet("c1")
        env.vm.onSheetKcal("901")
        assertFalse(env.vm.edit.value.sheet!!.canApplyOwn)
        env.vm.onApplyOwnValue()
        assertEquals(KcalSource.AI, env.suggestion().composition.components[1].source)
        env.vm.onSheetKcal("120")
        env.vm.onApplyOwnValue()
        val c = env.suggestion().composition.components[1]
        assertEquals(listOf("Bolognese-Soße", 120.0, KcalSource.USER), listOf(c.name, c.kcalPer100g, c.source))
    }

    @Test fun `Hinzufuegen Butter 10 g ergibt G 430, Reset ergibt A, Rueckgaengig stellt G 430 wieder her`() = runTest {
        val env = estimated()
        env.vm.onOpenFoodSheet(null)
        env.vm.onSheetQuery("Butter")
        env.vm.onSheetKcal("741")
        assertTrue(env.vm.edit.value.sheet!!.canApplyOwn)
        env.vm.onApplyOwnValue()
        assertEquals(420, env.suggestion().totalGrams)
        assertEquals(ChosenFood("Butter", 741.0, KcalSource.USER), env.vm.edit.value.sheet?.chosen)
        env.vm.onSheetGrams("10")
        assertEquals(74, env.vm.edit.value.sheet?.kcalHint)
        env.vm.onSheetAdd()
        assertEquals(null, env.vm.edit.value.sheet)
        val s = env.suggestion()
        assertEquals(430, s.totalGrams)
        assertEquals(5, s.composition.components.size)
        assertTrue(s.composition.components.last().locked)
        env.vm.onReset()
        assertEquals(420, env.suggestion().totalGrams)
        assertEquals(listOf(250, 150, 10, 10), env.grams())
        assertEquals(667, env.suggestion().kcal)
        assertEquals(430, env.vm.edit.value.undo?.totalGrams)
        env.vm.onUndoReset()
        assertEquals(430, env.suggestion().totalGrams)
        assertEquals("Butter", env.suggestion().composition.components.last().name)
        assertEquals(null, env.vm.edit.value.undo)
    }

    @Test fun `Hinzufuegen ueber BLS-Treffer erst Wahl, dann Gramm`() = runTest {
        val butter = FoodItem("B2", "Butter", 741.0)
        val env = estimated(listOf(butter))
        env.vm.onOpenFoodSheet(null)
        env.vm.onPickFood(butter)
        assertEquals(420, env.suggestion().totalGrams)
        assertEquals(ChosenFood("Butter", 741.0, KcalSource.BLS, "B2"), env.vm.edit.value.sheet?.chosen)
        env.vm.onSheetAdd()
        assertEquals(420, env.suggestion().totalGrams)
        env.vm.onSheetGrams("2001")
        assertFalse(env.vm.edit.value.sheet!!.canAdd)
        env.vm.onSheetGrams("10")
        env.vm.onSheetAdd()
        assertEquals(430, env.suggestion().totalGrams)
        val c = env.suggestion().composition.components.last()
        assertEquals(listOf("Butter", 741.0, KcalSource.BLS, "B2"), listOf(c.name, c.kcalPer100g, c.source, c.blsCode))
        assertEquals(null, env.vm.edit.value.sheet)
    }

    @Test fun `Hinzufuegen mit schon eingegebenen Gramm fuegt beim Antippen sofort hinzu`() = runTest {
        val butter = FoodItem("B2", "Butter", 741.0)
        val env = estimated(listOf(butter))
        env.vm.onOpenFoodSheet(null)
        env.vm.onSheetGrams("10")
        env.vm.onPickFood(butter)
        assertEquals(430, env.suggestion().totalGrams)
        assertEquals(null, env.vm.edit.value.sheet)
    }

    @Test fun `Zur Gerichteliste legt Gericht mit Name und kcal an`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        val events = mutableListOf<DishAddResult>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.dishEvents.collect { events += it } }
        env.vm.onAddToDishes()
        val dish = env.dishes.observeAll().first().single()
        assertEquals("Spaghetti Bolognese", dish.name)
        assertEquals(667, dish.kcal)
        assertEquals(listOf(DishAddResult.ADDED), events)
    }

    @Test fun `Zur Gerichteliste nutzt kcal-Override`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onKcalChange("600")
        env.vm.onNameChange("Pasta")
        env.vm.onAddToDishes()
        val dish = env.dishes.observeAll().first().single()
        assertEquals("Pasta", dish.name)
        assertEquals(600, dish.kcal)
    }

    @Test fun `Zur Gerichteliste speichert die Komposition rebased`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onToggleLock(env.suggestion().composition.components.first().id)
        env.vm.onAddToDishes()
        val dish = env.dishes.observeAll().first().single()
        assertEquals(env.suggestion().composition.rebased(), dish.composition)
        assertTrue(dish.composition!!.components.none { it.locked })
    }

    @Test fun `Zur Gerichteliste fragt bei Dublette und Ersetzen uebernimmt kcal und Komposition`() = runTest {
        val old = Dish("x", t0, "spaghetti bolognese", 500, Instant.parse("2026-06-02T10:00:00Z"))
        val env = Env(dishSeed = listOf(old))
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        val events = mutableListOf<DishAddResult>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.dishEvents.collect { events += it } }
        env.vm.onAddToDishes()
        assertEquals("x", env.vm.edit.value.confirmReplaceDish?.id)
        assertEquals(old, env.dishes.observeAll().first().single())
        env.vm.onReplaceCancel()
        assertEquals(null, env.vm.edit.value.confirmReplaceDish)
        assertEquals(old, env.dishes.observeAll().first().single())
        env.vm.onAddToDishes()
        env.vm.onReplaceConfirm()
        val dish = env.dishes.observeAll().first().single()
        assertEquals("x", dish.id)
        assertEquals("spaghetti bolognese", dish.name)
        assertEquals(667, dish.kcal)
        assertEquals(old.lastUsedAt, dish.lastUsedAt)
        assertEquals(env.suggestion().composition.rebased(), dish.composition)
        assertEquals(clock.now(), dish.updatedAt)
        assertEquals(listOf(DishAddResult.REPLACED), events)
    }

    private fun dishWith(kcal: Int = composition.kcal()) = Dish("d", t0, "Mein Gericht", kcal, null, composition = composition)

    @Test fun `Gericht-Modus laedt Gericht mit Komposition ohne Kamera`() = runTest {
        val env = Env(dishMode = true, dishId = "d", dishSeed = listOf(dishWith()))
        val s = env.suggestion()
        assertEquals(composition, s.composition)
        assertEquals("Mein Gericht", s.name)
        assertEquals(null, s.kcalOverride)
        assertFalse(env.vm.consumeAutoLaunch())
        env.vm.onAddToDishes()
        assertEquals(null, env.vm.edit.value.confirmReplaceDish)
    }

    @Test fun `Gericht-Modus mit abweichendem kcal-Wert setzt Override`() = runTest {
        val env = Env(dishMode = true, dishId = "d", dishSeed = listOf(dishWith(kcal = 500)))
        assertEquals(500, env.suggestion().kcalOverride)
    }

    @Test fun `Gericht-Modus ohne Komposition behaelt kcal bis zur ersten Zutat (D-112)`() = runTest {
        val simple = Dish("d", t0, "Suppe", 200, null)
        val a = Env(dishMode = true, dishId = "d", dishSeed = listOf(simple))
        assertTrue(a.suggestion().composition.components.isEmpty())
        assertEquals("Suppe", a.suggestion().name)
        assertEquals(200, a.suggestion().kcal)
        assertTrue(a.suggestion().canSave)
        a.vm.onSave()
        val saved = a.dishes.observeAll().first().single()
        assertEquals(200, saved.kcal)
        assertEquals(null, saved.composition)
    }

    @Test fun `Neues Gericht startet leer und nicht speicherbar`() = runTest {
        val b = Env(dishMode = true, dishName = "Neu")
        assertEquals("Neu", b.suggestion().name)
        assertEquals(0, b.suggestion().kcal)
        assertFalse(b.suggestion().canSave)
        b.vm.onSave()
        assertTrue(b.dishes.observeAll().first().isEmpty())
    }

    @Test fun `Manueller Modus startet leer, Speichern legt MANUAL-Eintrag mit Komposition an`() = runTest {
        val env = Env(manualMode = true, dishName = "Eigenes")
        assertEquals("Eigenes", env.suggestion().name)
        assertFalse(env.suggestion().canSave)
        assertFalse(env.vm.canDelete)
        env.vm.onSave()
        assertTrue(env.intake.observeDay(day).first().isEmpty())
        env.vm.onOpenFoodSheet(null)
        env.vm.onSheetQuery("Brot")
        env.vm.onSheetKcal("250")
        env.vm.onApplyOwnValue()
        env.vm.onSheetGrams("100")
        env.vm.onSheetAdd()
        assertTrue(env.suggestion().canSave)
        env.vm.onSave()
        val entry = env.intake.observeDay(day).first().single()
        assertEquals(IntakeSource.MANUAL, entry.source)
        assertEquals("Eigenes", entry.name)
        assertEquals(env.suggestion().composition, entry.composition)
        assertTrue(env.dishes.observeAll().first().isEmpty())
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
    }

    @Test fun `Gericht-Modus fehlendes Gericht schliesst`() = runTest {
        assertEquals(PhotoEvent.CLOSE, Env(dishMode = true, dishId = "gibtsnicht").vm.events.first())
    }

    @Test fun `Gericht-Modus Speichern aendert das Gericht mit rebased und laesst Eintraege unberuehrt`() = runTest {
        val entry = photoEntry(composition.kcal(), source = IntakeSource.DISH)
        val env = Env(dishMode = true, dishId = "d", dishSeed = listOf(dishWith()), seed = listOf(entry))
        env.vm.onPortion(PortionChoice.SMALL)
        env.vm.onNameChange("Neuer Name")
        env.vm.onSave()
        val dish = env.dishes.observeAll().first().single()
        assertEquals("d", dish.id)
        assertEquals("Neuer Name", dish.name)
        assertEquals(495, dish.kcal)
        assertEquals(env.suggestion().composition.rebased(), dish.composition)
        assertEquals(PortionChoice.MEDIUM, dish.composition?.portion)
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
        assertEquals(entry, env.intake.observeDay(day).first().single())
    }

    @Test fun `Gericht-Modus neues Gericht mit Bestandteilen wird angelegt, Dublette bleibt auf der Seite`() = runTest {
        val env = Env(dishMode = true, dishName = "Brot", dishSeed = listOf(Dish("x", t0, "brot", 100, null)))
        env.vm.onOpenFoodSheet(null)
        env.vm.onSheetQuery("Brot")
        env.vm.onSheetKcal("250")
        env.vm.onApplyOwnValue()
        env.vm.onSheetGrams("100")
        env.vm.onSheetAdd()
        assertEquals(250, env.suggestion().kcal)
        val events = mutableListOf<DishAddResult>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.dishEvents.collect { events += it } }
        env.vm.onSave()
        assertEquals(listOf(DishAddResult.DUPLICATE), events)
        assertEquals(1, env.dishes.observeAll().first().size)
        env.vm.onNameChange("Brot pur")
        env.vm.onSave()
        val saved = env.dishes.observeAll().first().single { it.name == "Brot pur" }
        assertEquals(250, saved.kcal)
        assertEquals(1, saved.composition?.components?.size)
    }

    @Test fun `Gericht-Modus Loeschen fragt nach und behaelt Eintraege`() = runTest {
        val entry = photoEntry(composition.kcal(), source = IntakeSource.DISH)
        val env = Env(dishMode = true, dishId = "d", dishSeed = listOf(dishWith()), seed = listOf(entry))
        env.vm.onDeleteRequest()
        assertTrue(env.vm.edit.value.confirmDelete)
        env.vm.onDeleteCancel()
        assertEquals(1, env.dishes.observeAll().first().size)
        env.vm.onDeleteRequest()
        env.vm.onDeleteConfirm()
        assertTrue(env.dishes.observeAll().first().isEmpty())
        assertEquals(1, env.intake.observeDay(day).first().size)
        assertEquals(PhotoEvent.SAVED, env.vm.events.first())
    }

    @Test fun `Zur Gerichteliste ist bei ungueltigem Vorschlag wirkungslos`() = runTest {
        val env = Env()
        env.vm.onPicked("content://media/1")
        env.vm.onEstimate()
        env.vm.onKcalChange("")
        env.vm.onAddToDishes()
        assertTrue(env.dishes.observeAll().first().isEmpty())
    }
}
