// Diese Datei enthält die eine Regel zum Speichern eines Gerichts: Eingabe prüfen (DishValidator inkl. Dublette), neues Gericht erzeugen oder bestehendes ändern und im DishRepository ablegen.
// Eingaben kommen von DishListViewModel (Dialog „Gericht“) und PhotoViewModel („Zur Gerichteliste“, Gericht-Seite, D-104); beide nutzen dieselbe Klasse, damit es keine zweite Kopie der Regeln gibt. Die optionale Komposition wird nur bei editierbarer, nicht leerer Zusammensetzung gespeichert; „replace“ überschreibt das gleichnamige Gericht. Neue Gerichte sind Favoriten und tragen die übergebene Herkunft (D-113), „replace“ übernimmt sie vom neuen Inhalt und behält das Favoriten-Flag.
package de.apps.kilocoach.intake.dishes

import de.apps.kilocoach.domain.intake.DishValidator
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.time.Clock
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Ergebnis von [SaveDish]: gespeichertes [Saved] oder [Invalid] mit Fehlern je Feld (Dublette = [IntakeError.DUPLICATE] am Namen). */
sealed interface SaveDishResult {
    data class Saved(val dish: Dish) : SaveDishResult

    data class Invalid(val errors: Map<IntakeField, IntakeError>) : SaveDishResult
}

/** Herkunft eines Gerichts, das aus einem Eintrag dieser Quelle entsteht (D-113): Foto-KI → PHOTO, Barcode → BARCODE, sonst MANUAL. */
fun IntakeSource.toDishOrigin(): DishOrigin = when (this) {
    IntakeSource.PHOTO_AI -> DishOrigin.PHOTO
    IntakeSource.BARCODE -> DishOrigin.BARCODE
    else -> DishOrigin.MANUAL
}

class SaveDish(
    private val dishRepository: DishRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /**
     * Legt ein neues Gericht an ([existing] = `null`) oder ändert Name/kcal von [existing] (`lastUsedAt` bleibt).
     * [composition] landet in `Dish.composition`, aber nur wenn sie editierbar und nicht leer ist (D-104).
     * Mit [replace] (nur ohne [existing]) überschreibt ein gleichnamiges Gericht statt eines Dublettenfehlers: Id, Name und `lastUsedAt` bleiben, kcal, Komposition und `updatedAt` sind neu.
     */
    suspend operator fun invoke(
        name: String,
        kcalText: String,
        existing: Dish? = null,
        composition: MealComposition? = null,
        replace: Boolean = false,
        origin: DishOrigin = DishOrigin.MANUAL,
    ): SaveDishResult {
        val all = dishRepository.observeAll().first()
        val target = existing ?: if (replace) all.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) } else null
        val validation = DishValidator.validate(name, kcalText, all, target?.id)
        val input = validation.input ?: return SaveDishResult.Invalid(validation.errors)
        val now = clock.now()
        val stored = composition?.takeIf { it.editable && it.components.isNotEmpty() }
        val dish = when {
            existing == null && target != null -> target.copy(kcal = input.kcal, composition = stored, origin = origin, updatedAt = now)
            existing != null -> existing.copy(name = input.name, kcal = input.kcal, composition = stored, updatedAt = now)
            else -> Dish(newId(), now, input.name, input.kcal, null, composition = stored, origin = origin, favorite = true)
        }
        dishRepository.upsert(dish)
        return SaveDishResult.Saved(dish)
    }
}
