// Diese Datei enthält das Interface IntakeDependencies mit allem, was das Feature intake von außen braucht:
// Repositories für Einträge, Gerichte, Getränketypen, Tage und Einstellungen (startDate), die Uhr, den Nährwertkatalog FoodCatalog (25a), den KI-Schätzer CalorieEstimator samt Anbietername (26), die Produktsuche ProductLookup (26b) und die Use Cases AddManualIntake, UpdatePhotoIntake (26c), AddDishToDay und SaveDrinks.
// AppContainer (:app) implementiert es und übergibt es an intakeGraph in IntakeGraph.kt; IntakeViewModel liest daraus.
package de.apps.kilocoach.intake

import de.apps.kilocoach.aiestimation.CalorieEstimator
import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.ProductLookup
import de.apps.kilocoach.domain.intake.AddDishToDay
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.SaveDrinks
import de.apps.kilocoach.domain.intake.UpdatePhotoIntake
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate

/** Abhängigkeiten des Features intake. */
interface IntakeDependencies {
    val intakeRepository: IntakeRepository
    val dishRepository: DishRepository
    val drinkTypeRepository: DrinkTypeRepository
    val settingsRepository: SettingsRepository
    val clock: Clock
    val foodCatalog: FoodCatalog
    val observeCurrentLogicalDate: ObserveCurrentLogicalDate
    val addManualIntake: AddManualIntake
    val addDishToDay: AddDishToDay
    val saveDrinks: SaveDrinks

    /** Ändert einen vorhandenen Foto-Eintrag (Aufgabe 26c). */
    val updatePhotoIntake: UpdatePhotoIntake

    /** KI-Schätzer des aktiven Modells (Interface aus ai-estimation, Aufgabe 25/25c). */
    val calorieEstimator: CalorieEstimator

    /** Produktsuche über die Barcode-Nummer (Open Food Facts, Aufgabe 26b). */
    val productLookup: ProductLookup

    /** Anzeigename des Anbieters des aktiven Modells für den Hinweis zur Foto-Übertragung. */
    suspend fun activeProviderName(): String

    /** `true`, wenn das aktive Modell auf dem Gerät läuft (Gemini Nano, D-94): dann entfällt der Übertragungshinweis. */
    suspend fun activeModelOnDevice(): Boolean
}
