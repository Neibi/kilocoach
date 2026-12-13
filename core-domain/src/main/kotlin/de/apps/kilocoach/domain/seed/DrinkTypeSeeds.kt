// Diese Datei definiert die drei Start-Getränketypen mit kcal/l und Schnellmengen (D-78, ersetzt die festen vier aus D-18) als Konstanten mit festen UUIDs: Cola, Saft, Bier.
// Sie werden einmalig von SeedDrinkTypes (core-domain) in ein leeres DrinkTypeRepository geschrieben (App-Start in :app).
// Feste ids sorgen dafür, dass Import und Zusammenführung (D-11) keine Dubletten erzeugen; der Nutzer kann alle Typen ändern und löschen.
package de.apps.kilocoach.domain.seed

import de.apps.kilocoach.domain.model.DrinkType
import java.time.Instant

object DrinkTypeSeeds {
    val COLA = DrinkType("6f1a0c1e-0101-4a14-9b00-000000000101", Instant.EPOCH, "Cola", 420, listOf(330, 500, 1000))
    val JUICE = DrinkType("6f1a0c1e-0102-4a14-9b00-000000000102", Instant.EPOCH, "Saft", 450, listOf(200, 330))
    val BEER = DrinkType("6f1a0c1e-0103-4a14-9b00-000000000103", Instant.EPOCH, "Bier", 430, listOf(330, 500))

    val ALL: List<DrinkType> = listOf(COLA, JUICE, BEER)
}
