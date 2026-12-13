// Diese Testdatei prüft BarcodeViewModel mit Fake-Scanner, Fake-ProductLookup und den Fakes aus core-domain: Vorbelegung der Gramm (Portion, Packung, 100), kcal über Nutrition.kcalFor gerundet,
// Speichern als IntakeEntry mit Quelle BARCODE, Pflicht-kcal bei NoKcal, alle Fehler- und Abbruchzustände und „Zur Gerichteliste“ (ADDED/DUPLICATE, Herkunft BARCODE, D-113).
package de.apps.kilocoach.intake.barcode

import de.apps.kilocoach.domain.fake.FakeDishRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.food.Product
import de.apps.kilocoach.domain.food.ProductLookup
import de.apps.kilocoach.domain.food.ProductResult
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.intake.photo.DishAddResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BarcodeViewModelTest {
    private val day = LogicalDate.parse("2026-06-08")
    private val clock = FixedClock(Instant.parse("2026-06-10T17:00:00Z"))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeScanner(var result: ScanResult = ScanResult.Code("4001234567890")) : BarcodeScanner {
        var calls = 0
        override suspend fun scan(): ScanResult { calls++; return result }
    }

    private class FakeLookup(var result: ProductResult) : ProductLookup {
        val codes = mutableListOf<String>()
        override suspend fun lookup(barcode: String): ProductResult { codes += barcode; return result }
    }

    private inner class Env(result: ProductResult, scan: ScanResult = ScanResult.Code("4001234567890")) {
        val scanner = FakeScanner(scan)
        val lookup = FakeLookup(result)
        val intake = FakeIntakeRepository()
        val dishes = FakeDishRepository()
        val vm = BarcodeViewModel(
            lookup,
            AddManualIntake(intake, clock, newId = { "e1" }),
            SaveDish(dishes, clock, newId = { "d1" }),
        )

        fun card(): ProductCard = assertIs<BarcodeState.Card>(vm.state.value).card
    }

    private fun nutella(serving: Int? = 15, pack: Int? = null) = ProductResult.Found(Product("Haselnusscreme", 539.0, serving, pack))

    @Test fun servingPrefillGivesRoundedKcal() {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        assertEquals(listOf("4001234567890"), env.lookup.codes)
        assertEquals("15", env.card().gramsText)
        assertEquals("539", env.card().kcalPer100gText)
        assertEquals(81, env.card().kcal) // 80,85
    }

    @Test fun gramsChangeRecomputes() {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        env.vm.onGramsChange("30")
        assertEquals(162, env.card().kcal) // 161,7
    }

    @Test fun packagePrefillThenHundred() {
        val pack = Env(nutella(serving = null, pack = 400))
        pack.vm.onScan(pack.scanner)
        assertEquals("400", pack.card().gramsText)
        val none = Env(nutella(serving = null, pack = null))
        none.vm.onScan(none.scanner)
        assertEquals("100", none.card().gramsText)
    }

    @Test fun decimalCommaAndPointAndLimits() {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        env.vm.onKcalPer100gChange("61,5")
        env.vm.onGramsChange("200")
        assertEquals(123, env.card().kcal)
        env.vm.onKcalPer100gChange("61.5")
        assertEquals(123, env.card().kcal)
        env.vm.onKcalPer100gChange("901")
        assertEquals(null, env.card().kcal)
        env.vm.onKcalPer100gChange("539")
        env.vm.onGramsChange("2001")
        assertEquals(null, env.card().kcal)
        env.vm.onGramsChange("0")
        assertFalse(env.card().canSave)
    }

    @Test fun saveCreatesBarcodeEntryAndResets() = runTest {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        env.vm.onGramsChange("30")
        env.vm.onSave(day)
        val entry = env.intake.observeDay(day).first().single()
        assertEquals(IntakeSource.BARCODE, entry.source)
        assertEquals("Haselnusscreme", entry.name)
        assertEquals(162, entry.kcal)
        assertEquals(BarcodeState.Idle, env.vm.state.value)
        assertEquals(Unit, env.vm.saved.first())
    }

    @Test fun saveRejectedWithoutNameOrTooManyKcal() = runTest {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        env.vm.onNameChange("  ")
        env.vm.onSave(day)
        assertTrue(env.intake.observeDay(day).first().isEmpty())
        env.vm.onNameChange("Creme")
        env.vm.onKcalPer100gChange("900")
        env.vm.onGramsChange("1000") // 9000 kcal
        assertFalse(env.card().canSave)
        env.vm.onSave(day)
        assertTrue(env.intake.observeDay(day).first().isEmpty())
    }

    @Test fun noKcalRequiresInput() = runTest {
        val env = Env(ProductResult.NoKcal("Mysteriös"))
        env.vm.onScan(env.scanner)
        assertEquals("Mysteriös", env.card().name)
        assertEquals("", env.card().kcalPer100gText)
        assertFalse(env.card().canSave)
        env.vm.onSave(day)
        assertTrue(env.intake.observeDay(day).first().isEmpty())
        env.vm.onKcalPer100gChange("200")
        assertEquals(200, env.card().kcal)
        assertTrue(env.card().canSave)
    }

    @Test fun errorStates() {
        fun kind(result: ProductResult) = Env(result).run {
            vm.onScan(scanner)
            assertIs<BarcodeState.Error>(vm.state.value).kind
        }
        assertEquals(BarcodeError.NOT_FOUND, kind(ProductResult.NotFound))
        assertEquals(BarcodeError.NETWORK, kind(ProductResult.Network))
        assertEquals(BarcodeError.UNAVAILABLE, kind(ProductResult.Unavailable))
    }

    @Test fun scannerUnavailableAndCancelledMakeNoLookup() {
        val unavailable = Env(nutella(), ScanResult.Unavailable)
        unavailable.vm.onScan(unavailable.scanner)
        assertEquals(BarcodeState.Error(BarcodeError.SCANNER_UNAVAILABLE), unavailable.vm.state.value)
        val cancelled = Env(nutella(), ScanResult.Cancelled)
        cancelled.vm.onScan(cancelled.scanner)
        assertEquals(BarcodeState.Idle, cancelled.vm.state.value)
        assertTrue(unavailable.lookup.codes.isEmpty() && cancelled.lookup.codes.isEmpty())
    }

    @Test fun rescanAfterErrorAndReset() {
        val env = Env(ProductResult.NotFound)
        env.vm.onScan(env.scanner)
        env.lookup.result = nutella()
        env.vm.onScan(env.scanner)
        assertEquals(2, env.scanner.calls)
        assertIs<BarcodeState.Card>(env.vm.state.value)
        env.vm.onReset()
        assertEquals(BarcodeState.Idle, env.vm.state.value)
    }

    @Test fun addToDishesAddedThenDuplicate() = runTest {
        val env = Env(nutella())
        env.vm.onScan(env.scanner)
        env.vm.onGramsChange("30")
        env.vm.onAddToDishes()
        assertEquals(DishAddResult.ADDED, env.vm.dishEvents.first())
        val dish = env.dishes.observeAll().first().single()
        assertEquals("Haselnusscreme", dish.name)
        assertEquals(162, dish.kcal)
        assertEquals(DishOrigin.BARCODE, dish.origin)
        env.vm.onAddToDishes()
        assertEquals(DishAddResult.DUPLICATE, env.vm.dishEvents.first())
        assertEquals(1, env.dishes.observeAll().first().size)
        assertIs<BarcodeState.Card>(env.vm.state.value)
    }
}
