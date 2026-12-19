// Diese Datei enthält die Mapper zwischen Room-Entities und Domain-Modellen (toDomain/toEntity).
// Sie kopieren Feld für Feld, ohne Logik und ohne abgeleitete Werte.
// Genutzt werden sie von den Room*Repository-Klassen in data/repository und vom MapperTest.
package de.apps.kilocoach.data.mapper

import de.apps.kilocoach.data.codec.CompositionCodec
import de.apps.kilocoach.data.codec.DrinkTapsCodec
import de.apps.kilocoach.data.db.entity.ActivityEntryEntity
import de.apps.kilocoach.data.db.entity.ActivityTypeEntity
import de.apps.kilocoach.data.db.entity.DayRecordEntity
import de.apps.kilocoach.data.db.entity.DishEntity
import de.apps.kilocoach.data.db.entity.DrinkTypeEntity
import de.apps.kilocoach.data.db.entity.IntakeEntryEntity
import de.apps.kilocoach.data.db.entity.ProfileEntity
import de.apps.kilocoach.data.db.entity.SettingsPeriodEntity
import de.apps.kilocoach.data.db.entity.WeightEntity
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.weight.WeightMeasurement

fun ProfileEntity.toDomain() = Profile(id, updatedAt, heightCm, birthYear, sex, createdDate)
fun Profile.toEntity() = ProfileEntity(id, updatedAt, heightCm, birthYear, sex, createdDate)

fun WeightEntity.toDomain() = WeightMeasurement(id, updatedAt, logicalDate, timestamp, kg)
fun WeightMeasurement.toEntity() = WeightEntity(id, updatedAt, logicalDate, timestamp, kg)

fun IntakeEntryEntity.toDomain() =
    IntakeEntry(id, updatedAt, logicalDate, timestamp, name, kcal, source, dishId, drinkTypeId, liters, CompositionCodec.decode(composition), DrinkTapsCodec.decode(drinkTaps))

fun IntakeEntry.toEntity() =
    IntakeEntryEntity(
        id, updatedAt, logicalDate, timestamp, name, kcal, source, dishId, drinkTypeId, liters, composition?.let(CompositionCodec::encode), DrinkTapsCodec.encode(drinkTaps),
    )

fun DishEntity.toDomain() = Dish(id, updatedAt, name, kcal, lastUsedAt, CompositionCodec.decode(composition), origin, favorite)
fun Dish.toEntity() = DishEntity(id, updatedAt, name, kcal, lastUsedAt, composition?.let(CompositionCodec::encode), origin, favorite)

fun DrinkTypeEntity.toDomain() =
    DrinkType(id, updatedAt, name, kcalPerLiter, DrinkAmounts.sanitize(amountsMl.split(',').mapNotNull { it.trim().toIntOrNull() }), favorite)
fun DrinkType.toEntity() = DrinkTypeEntity(id, updatedAt, name, kcalPerLiter, amountsMl.joinToString(","), favorite)

fun ActivityTypeEntity.toDomain() =
    ActivityType(id, updatedAt, name, met, hcExerciseType)

fun ActivityType.toEntity() =
    ActivityTypeEntity(id = id, updatedAt = updatedAt, name = name, met = met, hcExerciseType = hcExerciseType)

fun ActivityEntryEntity.toDomain() =
    ActivityEntry(id, updatedAt, logicalDate, typeId, durationMin, distanceKm, source, sourceApp, externalId, excluded, steps, garminActiveKcal, garminSessionSteps)

fun ActivityEntry.toEntity() =
    ActivityEntryEntity(id, updatedAt, logicalDate, typeId, durationMin, distanceKm, source, sourceApp, externalId, excluded, steps, garminActiveKcal, garminSessionSteps)

fun DayRecordEntity.toDomain() = DayRecord(id, updatedAt, logicalDate, closed, closedAt)
fun DayRecord.toEntity() = DayRecordEntity(id, updatedAt, logicalDate, closed, closedAt)

fun SettingsPeriodEntity.toDomain() = SettingsPeriod(id, updatedAt, validFrom, baseFactor, targetDeficitKcal)
fun SettingsPeriod.toEntity() = SettingsPeriodEntity(id, updatedAt, validFrom, baseFactor, targetDeficitKcal)
