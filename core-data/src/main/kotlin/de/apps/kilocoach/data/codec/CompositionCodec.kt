// Diese Datei wandelt eine MealComposition (D-90) über eigene @Serializable-DTOs in JSON und zurück; core-domain bleibt ohne Annotationen.
// Eingaben sind die Domain-Komposition bzw. ein JSON-Text oder -Element aus der Room-Spalte `composition` oder dem Backup-Feld `composition`.
// Genutzt wird sie von mapper/Mappers.kt (Room) und backup/DtoMapper.kt (JSON-Backup); unlesbares JSON ergibt `null`, nie eine Exception.
package de.apps.kilocoach.data.codec

import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealBaseline
import de.apps.kilocoach.domain.meal.MealComponent
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.PortionChoice
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
data class MealComponentDto(
    val id: String,
    val name: String,
    val grams: Int,
    val kcalPer100g: Double,
    val locked: Boolean = false,
    val source: String = KcalSource.AI.name,
    val blsCode: String? = null,
)

@Serializable
data class MealBaselineDto(val components: List<MealComponentDto>, val totalGrams: Int)

@Serializable
data class MealCompositionDto(
    val name: String,
    val components: List<MealComponentDto>,
    val totalGrams: Int,
    val portion: String = PortionChoice.MEDIUM.name,
    val baseline: MealBaselineDto,
    val editable: Boolean = true,
    val fallbackKcal: Int? = null,
    val portionFactor: Double = 1.0,
)

object CompositionCodec {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun encode(composition: MealComposition): String =
        json.encodeToString(MealCompositionDto.serializer(), composition.toDto())

    /** `null` bei `null`, leerem oder unlesbarem Text (auch unbekannte Enum-Werte). */
    fun decode(text: String?): MealComposition? =
        if (text.isNullOrBlank()) null else runCatching { json.decodeFromString(MealCompositionDto.serializer(), text).toDomain() }.getOrNull()

    fun toJson(composition: MealComposition): JsonElement =
        json.encodeToJsonElement(MealCompositionDto.serializer(), composition.toDto())

    /** Wie [decode] für ein JSON-Element des Backups. */
    fun fromJson(element: JsonElement?): MealComposition? =
        if (element == null) null else runCatching { json.decodeFromJsonElement(MealCompositionDto.serializer(), element).toDomain() }.getOrNull()

    private fun MealComponent.toDto() = MealComponentDto(id, name, grams, kcalPer100g, locked, source.name, blsCode)
    private fun MealComponentDto.toDomain() = MealComponent(id, name, grams, kcalPer100g, locked, KcalSource.valueOf(source), blsCode)

    private fun MealComposition.toDto() = MealCompositionDto(
        name, components.map { it.toDto() }, totalGrams, portion.name,
        MealBaselineDto(baseline.components.map { it.toDto() }, baseline.totalGrams), editable, fallbackKcal, portionFactor,
    )

    private fun MealCompositionDto.toDomain(): MealComposition {
        val parts = components.map { it.toDomain() }
        // Der Zähler für neue Ids ist nicht lesbar: größte Id "cN" + 1, mindestens die Anzahl (wie im Konstruktor-Standard).
        val next = maxOf(parts.size, parts.maxOfOrNull { it.id.removePrefix("c").toIntOrNull()?.plus(1) ?: 0 } ?: 0)
        return MealComposition(
            name, parts, totalGrams, PortionChoice.valueOf(portion),
            MealBaseline(baseline.components.map { it.toDomain() }, baseline.totalGrams), editable, fallbackKcal, portionFactor, nextId = next,
        )
    }
}
