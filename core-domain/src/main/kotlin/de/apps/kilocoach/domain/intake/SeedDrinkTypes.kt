// Diese Datei legt die drei Start-Getränketypen aus DrinkTypeSeeds an, aber nur wenn das DrinkTypeRepository leer ist.
// Aufgerufen wird sie beim App-Start aus :app (KilocoachApp); ein zweiter Aufruf oder ein Import mit Getränken ändert nichts.
// Löscht der Nutzer alle Typen, kommen die Seeds beim nächsten Start zurück (D-78).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.seed.DrinkTypeSeeds
import kotlinx.coroutines.flow.first

/** Seeds nach D-78, nur bei leerer Tabelle. */
class SeedDrinkTypes(private val drinkTypeRepo: DrinkTypeRepository) {
    suspend operator fun invoke() {
        if (drinkTypeRepo.observeAll().first().isEmpty()) DrinkTypeSeeds.ALL.forEach { drinkTypeRepo.upsert(it) }
    }
}
