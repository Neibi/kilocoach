// Diese Datei definiert das Interface ProductLookup: Nachschlagen eines verpackten Produkts über seine Barcode-Nummer (D-60).
// Implementiert wird es von OpenFoodFactsLookup (integration-openfoodfacts); das BarcodeViewModel (feature-intake) ruft es nach einem erfolgreichen Scan auf, AppContainer verdrahtet es.
// Das Ergebnis ist immer ein ProductResult, die Implementierung wirft nie (außer bei Abbruch der Coroutine).
package de.apps.kilocoach.domain.food

interface ProductLookup {
    /** Sucht das Produkt zu [barcode] (8–14 Ziffern, sonst [ProductResult.NotFound] ohne Netzzugriff). */
    suspend fun lookup(barcode: String): ProductResult
}
