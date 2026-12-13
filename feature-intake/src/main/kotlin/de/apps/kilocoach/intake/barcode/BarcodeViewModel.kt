// Diese Datei enthält das BarcodeViewModel der Barcode-Erfassung (Aufgabe 26b): Scannen über BarcodeScanner, Nachschlagen über ProductLookup (in viewModelScope, übersteht Rotation),
// Produktkarte mit editierbarem Namen, kcal/100 g und Gramm, kcal über Nutrition.kcalFor (gerundet), Speichern über AddManualIntake (BARCODE) und „Zur Gerichteliste“ über SaveDish.
// BarcodeEntryScreen zeigt den Zustand und liefert Tag und Scanner; IntakeGraph erzeugt es mit den Abhängigkeiten aus IntakeDependencies.
package de.apps.kilocoach.intake.barcode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.food.Product
import de.apps.kilocoach.domain.food.ProductLookup
import de.apps.kilocoach.domain.food.ProductResult
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.IntakeValidator
import de.apps.kilocoach.domain.meal.MealLimits
import de.apps.kilocoach.domain.meal.Nutrition
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.intake.dishes.SaveDishResult
import de.apps.kilocoach.intake.photo.DishAddResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Gramm, wenn das Produkt weder Portion noch Packung nennt. */
const val DEFAULT_GRAMS = 100

enum class BarcodeError { SCANNER_UNAVAILABLE, NOT_FOUND, NETWORK, UNAVAILABLE }

/** Produktkarte: Eingaben als Text; die abgeleiteten Werte sind `null`, wenn die Eingabe ungültig ist. */
data class ProductCard(val name: String, val kcalPer100gText: String, val gramsText: String) {
    /** kcal/100 g (0..[MealLimits.MAX_KCAL_PER_100G], Komma oder Punkt) oder `null`. */
    val kcalPer100g: Double? = kcalPer100gText.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it.isFinite() && it >= 0 && it <= MealLimits.MAX_KCAL_PER_100G }

    /** Gramm (ganzzahlig, 1..[MealLimits.MAX_COMPONENT_GRAMS]) oder `null`. */
    val grams: Int? = gramsText.trim().toIntOrNull()
        ?.takeIf { it in MealLimits.MIN_COMPONENT_GRAMS..MealLimits.MAX_COMPONENT_GRAMS }

    /** Berechnete kcal (Nutrition.kcalFor, gerundet) oder `null`. */
    val kcal: Int? = if (grams != null && kcalPer100g != null) Nutrition.kcalFor(grams, kcalPer100g).roundToInt() else null

    /** Name nicht leer und kcal im erlaubten Bereich (dieselbe Regel wie beim manuellen Eintrag). */
    val canSave: Boolean = kcal != null && IntakeValidator.validate(name, kcal.toString()).input != null
}

sealed interface BarcodeState {
    data object Idle : BarcodeState

    /** Scanner offen. */
    data object Scanning : BarcodeState

    /** Nachschlagen läuft. */
    data object Loading : BarcodeState

    data class Card(val card: ProductCard) : BarcodeState

    data class Error(val kind: BarcodeError) : BarcodeState
}

class BarcodeViewModel(
    private val lookup: ProductLookup,
    private val addManualIntake: AddManualIntake,
    private val saveDish: SaveDish,
) : ViewModel() {
    private val _state = MutableStateFlow<BarcodeState>(BarcodeState.Idle)
    val state: StateFlow<BarcodeState> = _state.asStateFlow()

    private val dishChannel = Channel<DishAddResult>(Channel.BUFFERED)
    val dishEvents: Flow<DishAddResult> = dishChannel.receiveAsFlow()

    private val savedChannel = Channel<Unit>(Channel.BUFFERED)

    /** Einmaliges Ereignis nach dem Speichern (der Screen wechselt zurück zu „Manuell“). */
    val saved: Flow<Unit> = savedChannel.receiveAsFlow()

    private var busy = false
    private var addingDish = false
    private var saving = false

    /** „Scannen“ / „Erneut scannen“ / „Neu scannen“: Scanner öffnen, bei einem Code das Produkt nachschlagen. */
    fun onScan(scanner: BarcodeScanner) {
        if (busy) return
        busy = true
        _state.value = BarcodeState.Scanning
        viewModelScope.launch {
            try {
                when (val scan = scanner.scan()) {
                    is ScanResult.Cancelled -> _state.value = BarcodeState.Idle
                    is ScanResult.Unavailable -> _state.value = BarcodeState.Error(BarcodeError.SCANNER_UNAVAILABLE)
                    is ScanResult.Code -> {
                        _state.value = BarcodeState.Loading
                        _state.value = when (val result = lookup.lookup(scan.value)) {
                            is ProductResult.Found -> BarcodeState.Card(cardFor(result.product))
                            is ProductResult.NoKcal -> BarcodeState.Card(ProductCard(result.name, "", DEFAULT_GRAMS.toString()))
                            ProductResult.NotFound -> BarcodeState.Error(BarcodeError.NOT_FOUND)
                            ProductResult.Network -> BarcodeState.Error(BarcodeError.NETWORK)
                            ProductResult.Unavailable -> BarcodeState.Error(BarcodeError.UNAVAILABLE)
                        }
                    }
                }
            } catch (e: CancellationException) {
                _state.value = BarcodeState.Idle
                throw e
            } finally {
                busy = false
            }
        }
    }

    private fun cardFor(product: Product): ProductCard {
        val grams = product.servingGrams ?: product.packageGrams ?: DEFAULT_GRAMS
        return ProductCard(product.name, formatKcalPer100g(product.kcalPer100g), grams.toString())
    }

    /** Zurück zum Anfangszustand (Abbrechen, Wechsel zu „Manuell“); ein laufender Scan bleibt unberührt. */
    fun onReset() {
        if (!busy) _state.value = BarcodeState.Idle
    }

    fun onNameChange(value: String) = updateCard { it.copy(name = value) }

    fun onKcalPer100gChange(value: String) = updateCard { it.copy(kcalPer100gText = value.filter { c -> c.isDigit() || c == ',' || c == '.' }) }

    fun onGramsChange(value: String) = updateCard { it.copy(gramsText = value.filter(Char::isDigit)) }

    private fun updateCard(transform: (ProductCard) -> ProductCard) {
        _state.update { if (it is BarcodeState.Card) BarcodeState.Card(transform(it.card)) else it }
    }

    /** „Speichern“: nur bei gültiger Karte; legt den Eintrag für [date] mit Quelle BARCODE an und setzt den Zustand zurück. */
    fun onSave(date: LogicalDate) {
        val card = (_state.value as? BarcodeState.Card)?.card ?: return
        val kcal = card.kcal
        if (!card.canSave || kcal == null || saving) return
        saving = true
        viewModelScope.launch {
            try {
                addManualIntake(date, card.name, kcal, IntakeSource.BARCODE)
                _state.value = BarcodeState.Idle
                savedChannel.send(Unit)
            } finally {
                saving = false
            }
        }
    }

    /** „Zur Gerichteliste“: Name und kcal der eingegebenen Gramm als Gericht anlegen; Dublette wird nur gemeldet. */
    fun onAddToDishes() {
        val card = (_state.value as? BarcodeState.Card)?.card ?: return
        val kcal = card.kcal
        if (!card.canSave || kcal == null || addingDish) return
        addingDish = true
        viewModelScope.launch {
            try {
                val result = when (saveDish(card.name, kcal.toString(), origin = DishOrigin.BARCODE)) {
                    is SaveDishResult.Saved -> DishAddResult.ADDED
                    is SaveDishResult.Invalid -> DishAddResult.DUPLICATE
                }
                dishChannel.send(result)
            } finally {
                addingDish = false
            }
        }
    }

    companion object {
        fun factory(deps: IntakeDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { BarcodeViewModel(deps.productLookup, deps.addManualIntake, SaveDish(deps.dishRepository, deps.clock)) }
        }
    }
}

/** kcal/100 g als Text ohne unnötige Nachkommastellen (höchstens eine, Komma). */
internal fun formatKcalPer100g(value: Double): String {
    val rounded = (value * 10).roundToInt() / 10.0
    val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
    return text.replace('.', ',')
}
