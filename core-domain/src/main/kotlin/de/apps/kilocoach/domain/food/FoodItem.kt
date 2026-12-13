// Diese Datei definiert FoodItem, einen Eintrag des Nährwertkatalogs (BLS-Code, deutsche Bezeichnung, kcal je 100 g, D-59).
// Die Werte stammen aus der Katalogdatenbank in core-data (RoomFoodCatalog) bzw. aus FakeFoodCatalog in Tests.
// FoodCatalog und FoodMatchRanker liefern und ordnen FoodItems; die Features 26 und 26a zeigen sie an.
package de.apps.kilocoach.domain.food

/** Ein Lebensmittel aus dem Bundeslebensmittelschlüssel; [kcalPer100g] ist die Energie je 100 g. */
data class FoodItem(val blsCode: String, val name: String, val kcalPer100g: Double)
