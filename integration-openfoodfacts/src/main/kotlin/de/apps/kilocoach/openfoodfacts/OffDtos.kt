// Diese Datei enthält die Antwort-DTOs der Open-Food-Facts-API v2 (nur die angefragten Felder) und die tolerante Zahlenauswertung.
// OpenFoodFactsLookup decodiert damit die JSON-Antwort und bildet sie auf ProductResult ab. Zahlen kommen bei Open Food Facts
// mal als Zahl, mal als Text („15 g“, „1,5“); deshalb sind die Felder JsonElement und werden einzeln und nachsichtig gelesen.
package de.apps.kilocoach.openfoodfacts

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
internal data class OffResponse(
    val status: JsonElement? = null,
    val product: OffProduct? = null,
)

@Serializable
internal data class OffProduct(
    @SerialName("product_name") val productName: JsonElement? = null,
    @SerialName("product_name_de") val productNameDe: JsonElement? = null,
    val nutriments: JsonObject? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
    @SerialName("product_quantity") val productQuantity: JsonElement? = null,
)

private val NUMBER = Regex("^\\s*(\\d+(?:[.,]\\d+)?)")

/** Erste Zahl des Werts (Zahl oder Text wie „15“, „1,5 g“), sonst `null`. */
internal fun JsonElement?.lenientNumber(): Double? {
    val primitive = this as? JsonPrimitive ?: return null
    if (primitive.isString.not()) return primitive.content.toDoubleOrNull()?.takeIf { it.isFinite() }
    val match = NUMBER.find(primitive.content) ?: return null
    return match.groupValues[1].replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Nicht-leerer Text oder `null` (Zahlen und andere Typen gelten als nicht vorhanden). */
internal fun JsonElement?.textOrNull(): String? =
    (this as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }
