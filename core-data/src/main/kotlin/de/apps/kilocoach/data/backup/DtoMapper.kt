// Diese Datei übersetzt zwischen Domain-Modellen (BackupSnapshot) und den DTOs des JSON-Schemas v1 (dto/BackupDto.kt).
// Beim Export sortiert sie deterministisch (Datum, dann id), beim Import prüft sie Datum, Zeitstempel, Enums und Wertebereiche.
// Genutzt wird sie von JsonBackupService (Export/Import); Fehler landen als BackupError in der Vorschau bzw. in der Exception.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.data.codec.CompositionCodec
import de.apps.kilocoach.data.backup.dto.ActivityDto
import de.apps.kilocoach.data.backup.dto.ActivityTypeDto
import de.apps.kilocoach.data.backup.dto.BackupDataDto
import de.apps.kilocoach.data.backup.dto.BackupFileDto
import de.apps.kilocoach.data.backup.dto.DayRecordDto
import de.apps.kilocoach.data.backup.dto.DishDto
import de.apps.kilocoach.data.backup.dto.DrinkTypeDto
import de.apps.kilocoach.data.backup.dto.IntakeDto
import de.apps.kilocoach.data.backup.dto.ProfileDto
import de.apps.kilocoach.data.backup.dto.SettingsDto
import de.apps.kilocoach.data.backup.dto.SettingsPeriodDto
import de.apps.kilocoach.data.backup.dto.WeightDto
import de.apps.kilocoach.domain.activity.StepsLimits
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.domain.intake.DrinkTapCounts
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.BackupError
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.time.EveningSchedule
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** Alle Daten einer Sicherung als Domain-Objekte. `settings = null` heißt beim Schreiben „nicht ändern“. */
internal data class BackupSnapshot(
    val profile: Profile? = null,
    val weights: List<WeightMeasurement> = emptyList(),
    val intake: List<IntakeEntry> = emptyList(),
    val dishes: List<Dish> = emptyList(),
    val drinkTypes: List<DrinkType> = emptyList(),
    val activityTypes: List<ActivityType> = emptyList(),
    val activities: List<ActivityEntry> = emptyList(),
    val dayRecords: List<DayRecord> = emptyList(),
    val settings: AppSettings? = null,
    val periods: List<SettingsPeriod> = emptyList(),
)

internal object DtoMapper {

    /** Baut die Wurzel für den Export; `exportedAt` wird auf Millisekunden gekürzt. [snapshot] braucht `settings`. */
    fun toDto(snapshot: BackupSnapshot, exportedAt: Instant): BackupFileDto {
        val settings = requireNotNull(snapshot.settings) { "Export braucht AppSettings" }
        return BackupFileDto(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAt.truncatedTo(ChronoUnit.MILLIS).toString(),
            data = BackupDataDto(
                profile = snapshot.profile?.toDto(),
                weights = snapshot.weights.sortedWith(compareBy({ it.logicalDate }, { it.id })).map { it.toDto() },
                intake = snapshot.intake.sortedWith(compareBy({ it.logicalDate }, { it.id })).map { it.toDto() },
                dishes = snapshot.dishes.sortedBy { it.id }.map { it.toDto() },
                drinkTypes = snapshot.drinkTypes.sortedBy { it.id }.map { it.toDto() },
                activityTypes = snapshot.activityTypes.sortedBy { it.id }.map { it.toDto() },
                activities = snapshot.activities.sortedWith(compareBy({ it.logicalDate }, { it.id })).map { it.toDto() },
                dayRecords = snapshot.dayRecords.sortedWith(compareBy({ it.logicalDate }, { it.id })).map { it.toDto() },
                settings = settings.toDto(),
                settingsPeriods = snapshot.periods.sortedWith(compareBy({ it.validFrom }, { it.id })).map { it.toDto() },
            ),
        )
    }

    /**
     * Wandelt [dto] in Domain-Objekte um und meldet Fehler in [errors]. Records mit unlesbarem Datum, Zeitstempel oder
     * Enum werden ausgelassen; Wertebereichsfehler (kcal, kg ...) und doppelte ids melden nur, der Record bleibt.
     */
    fun toSnapshot(dto: BackupDataDto, errors: MutableList<BackupError>): BackupSnapshot {
        val c = Converter(errors)
        c.duplicates("weights", dto.weights.map { it.id })
        c.duplicates("intake", dto.intake.map { it.id })
        c.duplicates("dishes", dto.dishes.map { it.id })
        c.duplicates("drinkTypes", dto.drinkTypes.map { it.id })
        c.duplicates("activityTypes", dto.activityTypes.map { it.id })
        c.duplicates("activities", dto.activities.map { it.id })
        c.duplicates("dayRecords", dto.dayRecords.map { it.id })
        c.duplicates("dayRecords.logicalDate", dto.dayRecords.map { it.logicalDate })
        c.duplicates("settingsPeriods", dto.settingsPeriods.map { it.id })
        c.duplicates("settingsPeriods.validFrom", dto.settingsPeriods.map { it.validFrom })
        return BackupSnapshot(
            profile = dto.profile?.let { c.conv("profile", it.id, it, c::profile) },
            weights = dto.weights.mapNotNull { c.conv("weights", it.id, it, c::weight) },
            intake = dto.intake.mapNotNull { c.conv("intake", it.id, it, c::intake) },
            dishes = dto.dishes.mapNotNull { c.conv("dishes", it.id, it, c::dish) },
            drinkTypes = dto.drinkTypes.mapNotNull { c.conv("drinkTypes", it.id, it, c::drinkType) },
            activityTypes = dto.activityTypes.mapNotNull { c.conv("activityTypes", it.id, it, c::activityType) },
            activities = dto.activities.mapNotNull { c.conv("activities", it.id, it, c::activity) },
            dayRecords = dto.dayRecords.mapNotNull { c.conv("dayRecords", it.id, it, c::dayRecord) },
            settings = c.conv("settings", "-", dto.settings, c::settings),
            periods = dto.settingsPeriods.mapNotNull { c.conv("settingsPeriods", it.id, it, c::period) },
        )
    }

    private class Bad(val error: BackupError) : Exception()

    private class Converter(val errors: MutableList<BackupError>) {
        private var scope = ""

        /** Wandelt [dto] um; bei [Bad] wird der Fehler gemeldet und `null` geliefert. */
        fun <D, T> conv(type: String, id: String, dto: D, convert: (D) -> T): T? {
            scope = "$type[$id]"
            return try {
                convert(dto)
            } catch (e: Bad) {
                errors += e.error
                null
            }
        }

        fun duplicates(type: String, keys: List<String>) {
            keys.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach {
                errors += BackupError(BackupErrorCode.DUPLICATE_ID, "$type[$it]")
            }
        }

        private fun bad(code: BackupErrorCode, field: String): Nothing = throw Bad(BackupError(code, "$scope.$field"))

        private fun flag(code: BackupErrorCode, field: String) {
            errors += BackupError(code, "$scope.$field")
        }

        private fun instant(text: String, field: String): Instant =
            try { Instant.parse(text) } catch (_: DateTimeParseException) { bad(BackupErrorCode.INVALID_VALUE, field) }

        private fun date(text: String, field: String): LogicalDate =
            try { LogicalDate.parse(text) } catch (_: DateTimeParseException) { bad(BackupErrorCode.INVALID_VALUE, field) }

        private inline fun <reified E : Enum<E>> enum(text: String, field: String): E =
            enumValues<E>().firstOrNull { it.name == text } ?: bad(BackupErrorCode.UNKNOWN_ENUM_VALUE, field)

        private fun kcal(value: Int?, field: String) {
            if (value != null && value < 0) flag(BackupErrorCode.NEGATIVE_KCAL, field)
        }

        private fun kg(value: Double?, field: String) {
            if (value != null && value <= 0.0) flag(BackupErrorCode.NON_POSITIVE_KG, field)
        }

        private fun nonNegative(value: Double?, field: String) {
            if (value != null && value < 0.0) flag(BackupErrorCode.INVALID_VALUE, field)
        }

        fun profile(d: ProfileDto) =
            Profile(d.id, instant(d.updatedAt, "updatedAt"), d.heightCm, d.birthYear, enum<Sex>(d.sex, "sex"), date(d.createdDate, "createdDate"))

        fun weight(d: WeightDto): WeightMeasurement {
            kg(d.kg, "kg")
            return WeightMeasurement(d.id, instant(d.updatedAt, "updatedAt"), date(d.logicalDate, "logicalDate"), instant(d.timestamp, "timestamp"), d.kg)
        }

        fun intake(d: IntakeDto): IntakeEntry {
            kcal(d.kcal, "kcal")
            nonNegative(d.liters, "liters")
            return IntakeEntry(
                d.id, instant(d.updatedAt, "updatedAt"), date(d.logicalDate, "logicalDate"), instant(d.timestamp, "timestamp"),
                d.name, d.kcal, enum<IntakeSource>(d.source, "source"), d.dishId, d.drinkTypeId, d.liters,
                CompositionCodec.fromJson(d.composition),
                DrinkTapCounts.normalize(d.drinkTaps.orEmpty().mapNotNull { (k, v) -> k.trim().toIntOrNull()?.let { it to v } }.toMap()),
            )
        }

        fun dish(d: DishDto): Dish {
            kcal(d.kcal, "kcal")
            return Dish(d.id, instant(d.updatedAt, "updatedAt"), d.name, d.kcal, d.lastUsedAt?.let { instant(it, "lastUsedAt") }, CompositionCodec.fromJson(d.composition), enum<DishOrigin>(d.origin, "origin"), d.favorite)
        }

        fun drinkType(d: DrinkTypeDto): DrinkType {
            kcal(d.kcalPerLiter, "kcalPerLiter")
            return DrinkType(d.id, instant(d.updatedAt, "updatedAt"), d.name, d.kcalPerLiter, DrinkAmounts.sanitize(d.amountsMl), d.favorite)
        }

        fun activityType(d: ActivityTypeDto): ActivityType {
            // Alte Backups (D-113): kind/defaultKm/avgSpeedKmh/kcalPerHour werden ignoriert (ignoreUnknownKeys); kcal-pro-Stunde-Typen haben met = null.
            return ActivityType(d.id, instant(d.updatedAt, "updatedAt"), d.name, d.met, d.hcExerciseType)
        }

        fun activity(d: ActivityDto): ActivityEntry {
            if (d.durationMin < 0) flag(BackupErrorCode.INVALID_VALUE, "durationMin")
            nonNegative(d.distanceKm, "distanceKm")
            nonNegative(d.garminActiveKcal, "garminActiveKcal")
            if ((d.garminSessionSteps ?: 0) < 0) flag(BackupErrorCode.INVALID_VALUE, "garminSessionSteps")
            return ActivityEntry(
                d.id, instant(d.updatedAt, "updatedAt"), date(d.logicalDate, "logicalDate"), d.typeId, d.durationMin,
                d.distanceKm, enum<ActivitySource>(d.source, "source"), d.sourceApp, d.externalId, d.excluded, d.steps, d.garminActiveKcal, d.garminSessionSteps,
            )
        }

        fun dayRecord(d: DayRecordDto) = DayRecord(
            d.id, instant(d.updatedAt, "updatedAt"), date(d.logicalDate, "logicalDate"), d.closed, d.closedAt?.let { instant(it, "closedAt") },
        )

        /** Unlesbare Uhrzeit ergibt den Standard, Werte außerhalb des erlaubten Bereichs werden begrenzt (D-79). */
        private fun reminderTime(text: String): LocalTime =
            runCatching { EveningSchedule.coerce(LocalTime.parse(text)) }.getOrDefault(EveningSchedule.EVENING_TIME)

        fun settings(d: SettingsDto): AppSettings {
            kg(d.targetWeightKg, "targetWeightKg")
            return AppSettings(
                instant(d.updatedAt, "updatedAt"), d.startDate?.let { date(it, "startDate") }, d.targetWeightKg,
                d.divergenceThresholdKg, d.portionFactorSmall, d.portionFactorLarge,
                d.eveningReminderEnabled, reminderTime(d.eveningReminderTime), StepsLimits.snapBaseline(d.stepBaseline),
            )
        }

        fun period(d: SettingsPeriodDto) =
            SettingsPeriod(d.id, instant(d.updatedAt, "updatedAt"), date(d.validFrom, "validFrom"), d.baseFactor, d.targetDeficitKcal)
    }

    private fun Profile.toDto() = ProfileDto(id, updatedAt.toString(), heightCm, birthYear, sex.name, createdDate.toString())
    private fun WeightMeasurement.toDto() = WeightDto(id, updatedAt.toString(), logicalDate.toString(), timestamp.toString(), kg)
    private fun IntakeEntry.toDto() = IntakeDto(
        id, updatedAt.toString(), logicalDate.toString(), timestamp.toString(), name, kcal, source.name, dishId, drinkTypeId, liters,
        composition?.let(CompositionCodec::toJson),
        drinkTaps.takeIf { it.isNotEmpty() }?.mapKeys { it.key.toString() },
    )
    private fun Dish.toDto() = DishDto(id, updatedAt.toString(), name, kcal, lastUsedAt?.toString(), composition?.let(CompositionCodec::toJson), origin.name, favorite)
    private fun DrinkType.toDto() = DrinkTypeDto(id, updatedAt.toString(), name, kcalPerLiter, amountsMl, favorite)
    private fun ActivityType.toDto() = ActivityTypeDto(id, updatedAt.toString(), name, met, hcExerciseType)
    private fun ActivityEntry.toDto() = ActivityDto(
        id, updatedAt.toString(), logicalDate.toString(), typeId, durationMin, distanceKm, source.name, sourceApp, externalId, excluded, steps, garminActiveKcal, garminSessionSteps,
    )
    private fun DayRecord.toDto() = DayRecordDto(id, updatedAt.toString(), logicalDate.toString(), closed, closedAt?.toString())
    private fun AppSettings.toDto() = SettingsDto(
        updatedAt.toString(), startDate?.toString(), targetWeightKg, divergenceThresholdKg, portionFactorSmall, portionFactorLarge,
        eveningReminderEnabled, eveningReminderTime.format(DateTimeFormatter.ofPattern("HH:mm")), stepBaseline,
    )
    private fun SettingsPeriod.toDto() = SettingsPeriodDto(id, updatedAt.toString(), validFrom.toString(), baseFactor, targetDeficitKcal)
}
