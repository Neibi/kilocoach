// Diese Datei enthält die Room-Entities aller gespeicherten Modelle (außer AppSettings), je Tabelle eine Klasse.
// Die Spalten entsprechen den Domain-Modellen aus core-domain (activity_type behält ungelesene Altspalten, D-113); abgeleitete Werte (BMR, TDEE, Status) gibt es nicht.
// Genutzt werden sie von den DAOs in data/db/dao und den Mappern in data/mapper.
package de.apps.kilocoach.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val heightCm: Int,
    val birthYear: Int,
    val sex: Sex,
    val createdDate: LogicalDate,
)

@Entity(tableName = "weight", indices = [Index("logicalDate")])
data class WeightEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val timestamp: Instant,
    val kg: Double,
)

@Entity(tableName = "intake_entry", indices = [Index("logicalDate")])
data class IntakeEntryEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val timestamp: Instant,
    val name: String,
    val kcal: Int,
    val source: IntakeSource,
    val dishId: String?,
    val drinkTypeId: String?,
    val liters: Double?,
    /** Bestandteile eines Foto-Eintrags als JSON (CompositionCodec, D-90), sonst `null`. */
    val composition: String? = null,
    /** Klickzähler je Menge als "ml:Anzahl,..." (DrinkTapsCodec, D-101), `null` = leer. */
    val drinkTaps: String? = null,
)

@Entity(tableName = "dish")
data class DishEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val name: String,
    val kcal: Int,
    val lastUsedAt: Instant?,
    /** D-104: Bestandteile als JSON über CompositionCodec; `null` = einfaches Gericht. */
    val composition: String? = null,
    /** D-113: Herkunft (`DishOrigin`-Name); Zeilen aus Version 8 mit Bestandteilen bekommen PHOTO, die anderen MANUAL. */
    @ColumnInfo(defaultValue = "MANUAL") val origin: DishOrigin = DishOrigin.MANUAL,
    /** Favorit (Aufgabe 44); Zeilen aus Version 8 bekommen 0. */
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
)

@Entity(tableName = "drink_type")
data class DrinkTypeEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val name: String,
    val kcalPerLiter: Int,
    /** Schnellmengen in ml, kommagetrennt (z. B. "330,500"); Standard für Zeilen aus Version 1 (D-78). */
    @ColumnInfo(defaultValue = "200,330,500") val amountsMl: String = "200,330,500",
    /** Favorit im Getränke-Reiter (D-110); Zeilen aus Version 7 bekommen 0. */
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
)

@Entity(tableName = "activity_type")
data class ActivityTypeEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val name: String,
    // Altlast-Spalten kind/defaultKm/avgSpeedKmh/kcalPerHour (D-113): bleiben in der Tabelle (gleiche Reihenfolge wie Schema 9), werden nicht gelesen; `kind` ist NOT NULL und wird immer als 'MET' geschrieben.
    val kind: String = "MET",
    val met: Double?,
    val defaultKm: Double? = null,
    val avgSpeedKmh: Double? = null,
    val kcalPerHour: Int? = null,
    val hcExerciseType: Int?,
)

@Entity(tableName = "activity_entry", indices = [Index("logicalDate")])
data class ActivityEntryEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val typeId: String,
    val durationMin: Int,
    val distanceKm: Double?,
    val source: ActivitySource,
    val sourceApp: String?,
    val externalId: String?,
    val excluded: Boolean,
    val steps: Int? = null,
    val garminActiveKcal: Double? = null,
    val garminSessionSteps: Int? = null,
)

@Entity(tableName = "day_record", indices = [Index("logicalDate", unique = true)])
data class DayRecordEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val closed: Boolean,
    val closedAt: Instant?,
)

@Entity(tableName = "settings_period", indices = [Index("validFrom", unique = true)])
data class SettingsPeriodEntity(
    @PrimaryKey val id: String,
    val updatedAt: Instant,
    val validFrom: LogicalDate,
    val baseFactor: Double,
    val targetDeficitKcal: Int,
)
