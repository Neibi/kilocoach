// Diese Datei beschreibt das Ergebnis eines Produkt-Nachschlagens (ProductLookup) und das Produkt selbst: Name, kcal pro 100 g, Portions- und Packungsgröße.
// OpenFoodFactsLookup (integration-openfoodfacts) erzeugt die Werte, das BarcodeViewModel (feature-intake) macht daraus die Produktkarte oder je Fall eine Fehlermeldung.
// Die Gramm-Angaben sind ganze, positive Gramm oder null, wenn das Produkt sie nicht nennt.
package de.apps.kilocoach.domain.food

/** Produkt mit Brennwert; [servingGrams] = Portion, [packageGrams] = Packungsinhalt (jeweils in g, falls bekannt). */
data class Product(val name: String, val kcalPer100g: Double, val servingGrams: Int?, val packageGrams: Int?)

sealed interface ProductResult {
    data class Found(val product: Product) : ProductResult

    /** Produkt bekannt, aber ohne Energieangabe; [name] kann leer sein. */
    data class NoKcal(val name: String) : ProductResult

    data object NotFound : ProductResult

    /** Keine Verbindung oder Zeitüberschreitung. */
    data object Network : ProductResult

    /** Dienst antwortet mit Fehler oder unbrauchbar. */
    data object Unavailable : ProductResult
}
