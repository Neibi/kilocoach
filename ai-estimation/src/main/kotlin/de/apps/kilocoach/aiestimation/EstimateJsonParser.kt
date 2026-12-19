// Diese Datei wertet den Antworttext eines KI-Modells aus: sie sucht das erste JSON-Objekt (auch in Markdown-Zäunen oder mit Vor-/Nachtext),
// prüft Name, Bestandteile (Gramm, kcal/100 g) bzw. die einfache {name, kcal}-Form (D-56) und liefert ein MealEstimate oder null.
// OpenRouterEstimator ruft sie auf; die Bestandteil-Grenzen kommen aus MealLimits (core-domain), die übrigen sind hier benannt.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.meal.MealLimits
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

object EstimateJsonParser {
    const val MAX_COMPONENTS = 15
    const val MAX_NAME_LENGTH = 60
    const val MIN_GRAMS = MealLimits.MIN_COMPONENT_GRAMS
    const val MAX_GRAMS = MealLimits.MAX_COMPONENT_GRAMS
    val MAX_KCAL_PER_100G: Double = MealLimits.MAX_KCAL_PER_100G.toDouble()
    const val MAX_TOTAL_GRAMS = 3000
    const val MIN_TOTAL_KCAL = 1
    const val MAX_TOTAL_KCAL = 5000

    private val json = Json

    /** Liefert die Schätzung oder `null`, wenn der Text nichts Brauchbares enthält. */
    fun parse(text: String): MealEstimate? {
        val obj = firstObject(text) ?: return null
        return parseObject(obj)
    }

    /** Lokale Antworten müssen ein vollständiges äußeres JSON-Objekt enthalten.
     * Keine Rettung verschachtelter Objekte aus einer abgebrochenen Antwort. */
    fun parseComplete(text: String): MealEstimate? {
        val start = text.indexOf('{')
        if (start < 0) return null
        val end = matchingBrace(text, start)
        if (end < 0) return null
        val obj = runCatching { json.parseToJsonElement(text.substring(start, end + 1)) }.getOrNull() as? JsonObject ?: return null
        return parseObject(obj)
    }

    private fun parseObject(obj: JsonObject): MealEstimate? {
        val name = (obj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        if (name.isEmpty()) return null

        val components = (obj["components"] as? kotlinx.serialization.json.JsonArray)
            ?.mapNotNull(::component)
            ?.take(MAX_COMPONENTS)
            .orEmpty()
        if (components.isNotEmpty()) {
            val estimate = MealEstimate(name, components)
            val kcal = estimate.totalKcal()
            return estimate.takeIf { components.sumOf { it.grams } <= MAX_TOTAL_GRAMS && kcal in MIN_TOTAL_KCAL..MAX_TOTAL_KCAL }
        }
        val kcal = number(obj["kcal"])?.roundToInt() ?: return null
        return if (kcal in MIN_TOTAL_KCAL..MAX_TOTAL_KCAL) MealEstimate(name, emptyList(), kcal) else null
    }

    private fun component(element: JsonElement): EstimatedComponent? {
        val obj = element as? JsonObject ?: return null
        val name = (obj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        if (name.isEmpty() || name.length > MAX_NAME_LENGTH) return null
        val grams = number(obj["grams"])?.roundToInt() ?: return null
        val kcal = number(obj["kcalPer100g"]) ?: return null
        if (grams !in MIN_GRAMS..MAX_GRAMS || kcal < 0.0 || kcal > MAX_KCAL_PER_100G) return null
        return EstimatedComponent(name, grams, kcal)
    }

    /** Zahl oder Zahl-String mit optionaler Einheit ("250", "250 g", "150 kcal", "1,5"). */
    private fun number(element: JsonElement?): Double? {
        val primitive = element as? JsonPrimitive ?: return null
        val value = if (primitive.isString) {
            NUMBER.find(primitive.content)?.value?.replace(',', '.')?.toDoubleOrNull()
        } else {
            primitive.content.toDoubleOrNull()
        }
        return value?.takeIf { it.isFinite() }
    }

    private val NUMBER = Regex("""-?\d+(?:[.,]\d+)?""")

    /** Erstes parsebares JSON-Objekt im Text; unparsebare `{` werden übersprungen. */
    private fun firstObject(text: String): JsonObject? {
        var start = text.indexOf('{')
        while (start >= 0) {
            val end = matchingBrace(text, start)
            if (end > 0) {
                val parsed = runCatching { json.parseToJsonElement(text.substring(start, end + 1)) }.getOrNull()
                if (parsed is JsonObject) return parsed
            }
            start = text.indexOf('{', start + 1)
        }
        return null
    }

    /** Index der passenden `}` (Strings und Escapes beachtet) oder -1. */
    private fun matchingBrace(text: String, start: Int): Int {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            when {
                escaped -> escaped = false
                inString -> if (c == '\\') escaped = true else if (c == '"') inString = false
                c == '"' -> inString = true
                c == '{' -> depth++
                c == '}' -> if (--depth == 0) return i
            }
        }
        return -1
    }
}
