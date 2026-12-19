// Diese Datei definiert die DTOs des JSON-Schemas v1 (kotlinx.serialization), getrennt von Room-Entities und Domain-Modellen.
// Datum, Zeitstempel und Enums sind bewusst Strings, damit DtoMapper.kt sie prüfen und mit Fehlercodes melden kann.
// Genutzt werden sie von DtoMapper (Domain <-> DTO) und JsonBackupService (Lesen/Schreiben); Feldliste siehe core-data/README.md.
package de.apps.kilocoach.data.backup.dto

import de.apps.kilocoach.domain.intake.DrinkAmounts
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Wurzel der Sicherungsdatei: `schemaVersion`, `exportedAt` (ISO-8601, UTC) und `data`. */
@Serializable
data class BackupFileDto(
    val schemaVersion: Int,
    val exportedAt: String,
    val data: BackupDataDto,
)

/** Alle Datenarten. Listen und `settings` sind Pflicht, `profile` ist `null`, solange es kein Profil gibt. */
@Serializable
data class BackupDataDto(
    val profile: ProfileDto? = null,
    val weights: List<WeightDto>,
    val intake: List<IntakeDto>,
    val dishes: List<DishDto>,
    val drinkTypes: List<DrinkTypeDto>,
    val activityTypes: List<ActivityTypeDto>,
    val activities: List<ActivityDto>,
    val dayRecords: List<DayRecordDto>,
    val settings: SettingsDto,
    val settingsPeriods: List<SettingsPeriodDto>,
)

@Serializable
data class ProfileDto(
    val id: String,
    val updatedAt: String,
    val heightCm: Int,
    val birthYear: Int,
    val sex: String,
    val createdDate: String,
)

@Serializable
data class WeightDto(
    val id: String,
    val updatedAt: String,
    val logicalDate: String,
    val timestamp: String,
    val kg: Double,
)

@Serializable
data class IntakeDto(
    val id: String,
    val updatedAt: String,
    val logicalDate: String,
    val timestamp: String,
    val name: String,
    val kcal: Int,
    val source: String,
    val dishId: String? = null,
    val drinkTypeId: String? = null,
    val liters: Double? = null,
    /** Optional (D-90): `MealCompositionDto` als JSON-Objekt; als Element gelesen, damit ein kaputtes Objekt die Datei nicht kippt. */
    val composition: JsonElement? = null,
    /** Optional (D-101): Klickzähler, Schlüssel = ml als Text, Wert = Anzahl; ungültige Einträge werden beim Import bereinigt. */
    val drinkTaps: Map<String, Int>? = null,
)

@Serializable
data class DishDto(
    val id: String,
    val updatedAt: String,
    val name: String,
    val kcal: Int,
    val lastUsedAt: String? = null,
    /** Optional (D-104): `MealCompositionDto` als JSON-Objekt, wie bei [IntakeDto.composition]; fehlt in älteren Dateien. */
    val composition: JsonElement? = null,
    /** Optional (D-113): `DishOrigin`-Name; fehlt in älteren Dateien (dann MANUAL). */
    val origin: String = "MANUAL",
    /** Optional (Aufgabe 44): fehlt in älteren Dateien (dann false). */
    val favorite: Boolean = false,
)

@Serializable
data class DrinkTypeDto(
    val id: String,
    val updatedAt: String,
    val name: String,
    val kcalPerLiter: Int,
    /** Schnellmengen in ml; fehlt das Feld (Dateien vor D-78), gilt der Standard. */
    val amountsMl: List<Int> = DrinkAmounts.DEFAULT_ML,
    /** Favorit im Getränke-Reiter (D-110); fehlt das Feld, gilt false. */
    val favorite: Boolean = false,
)

@Serializable
data class ActivityTypeDto(
    val id: String,
    val updatedAt: String,
    val name: String,
    val met: Double? = null,
    val hcExerciseType: Int? = null,
)

@Serializable
data class ActivityDto(
    val id: String,
    val updatedAt: String,
    val logicalDate: String,
    val typeId: String,
    val durationMin: Int,
    val distanceKm: Double? = null,
    val source: String,
    val sourceApp: String? = null,
    val externalId: String? = null,
    val excluded: Boolean,
    /** Rohe Tagesschritte eines Schritte-Eintrags (Aufgabe 29, D-96); fehlt in älteren Dateien: `null`. */
    val steps: Int? = null,
    val garminActiveKcal: Double? = null,
    val garminSessionSteps: Int? = null,
)

@Serializable
data class DayRecordDto(
    val id: String,
    val updatedAt: String,
    val logicalDate: String,
    val closed: Boolean,
    val closedAt: String? = null,
)

/** AppSettings ohne `id` (Singleton). Den API-Key gibt es hier nicht (D-14). */
@Serializable
data class SettingsDto(
    val updatedAt: String,
    val startDate: String? = null,
    val targetWeightKg: Double? = null,
    val divergenceThresholdKg: Double,
    val portionFactorSmall: Double,
    val portionFactorLarge: Double,
    /** Fehlt in Dateien vor Aufgabe 18: Standard an und 22:00 (D-79, Schema-Version bleibt 1). */
    val eveningReminderEnabled: Boolean = true,
    /** `HH:mm`; fehlend oder unlesbar ergibt 22:00, außerhalb 12:00..23:59 wird begrenzt. */
    val eveningReminderTime: String = "22:00",
    /** Fehlt in Dateien vor Aufgabe 29: 3000 Schritte (D-96, Schema-Version bleibt 1). */
    val stepBaseline: Int = 3000,
)

@Serializable
data class SettingsPeriodDto(
    val id: String,
    val updatedAt: String,
    val validFrom: String,
    val baseFactor: Double,
    val targetDeficitKcal: Int,
)
