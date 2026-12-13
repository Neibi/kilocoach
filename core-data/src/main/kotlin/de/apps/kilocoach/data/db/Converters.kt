// Diese Datei enthält die Room-TypeConverter: LogicalDate als ISO-Text, Instant als Epoch-Millis, Enums als Name.
// Der ISO-Text ist lexikografisch sortierbar, daher funktionieren BETWEEN und ORDER BY auf logicalDate.
// Registriert werden sie an KilocoachDatabase und von den Entities in data/db/entity genutzt.
package de.apps.kilocoach.data.db

import androidx.room.TypeConverter
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

class Converters {
    @TypeConverter
    fun logicalDateToString(value: LogicalDate): String = value.toString()

    @TypeConverter
    fun stringToLogicalDate(text: String): LogicalDate = LogicalDate.parse(text)

    @TypeConverter
    fun instantToLong(value: Instant): Long = value.toEpochMilli()

    @TypeConverter
    fun longToInstant(millis: Long): Instant = Instant.ofEpochMilli(millis)

    @TypeConverter
    fun sexToString(value: Sex): String = value.name

    @TypeConverter
    fun stringToSex(text: String): Sex = Sex.valueOf(text)

    @TypeConverter
    fun intakeSourceToString(value: IntakeSource): String = value.name

    @TypeConverter
    fun stringToIntakeSource(text: String): IntakeSource = IntakeSource.valueOf(text)

    @TypeConverter
    fun activitySourceToString(value: ActivitySource): String = value.name

    @TypeConverter
    fun stringToActivitySource(text: String): ActivitySource = ActivitySource.valueOf(text)
}
