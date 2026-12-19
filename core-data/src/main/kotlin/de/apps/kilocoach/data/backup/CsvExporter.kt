// Diese Datei schreibt den CSV-Export als ZIP mit tage.csv, mahlzeiten.csv, aktivitaeten.csv und gewichte.csv (D-27, D-79).
// Sie liest Zufuhr, Gewichte, Aktivitäten und Typen aus der KilocoachDatabase, Tageswerte über die übergebene Funktion
// (in :app ObserveDaySummaries) und formatiert mit CsvFormat. Aufgerufen wird sie von JsonBackupService.exportCsv.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.domain.activity.ActivityEnergy
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.flow.first
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * CSV-Export. [daySummaries] liefert die berechneten Tage von..bis (beide inklusive), im Betrieb `ObserveDaySummaries(...)(from, to).first()`.
 * Die Tage laufen vom Starttag bis heute; ohne Starttag hat `tage.csv` nur die Kopfzeile.
 */
class CsvExporter(
    private val db: KilocoachDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
    private val daySummaries: suspend (from: LogicalDate, to: LogicalDate) -> List<DaySummary>,
) {
    /** Schreibt das ZIP nach [out]; der Stream wird nicht geschlossen. */
    suspend fun export(out: OutputStream) {
        val zone = zoneProvider.zone()
        val today = LogicalDay.of(clock.now(), zone)
        val start = settings.observe().first().startDate
        val days = if (start == null || start > today) emptyList() else daySummaries(start, today)
        val bmrByDate = days.associate { it.date to it.bmr }
        val types = db.activityTypeDao().getAll().map { it.toDomain() }.associateBy { it.id }

        val dayRows = days.sortedBy { it.date }.map {
            CsvFormat.row(
                CsvFormat.date(it.date), statusText(it.status), it.intakeKcal.toString(), it.activityKcal.roundToInt().toString(),
                it.tdee.toString(), it.balance.toString(), CsvFormat.decimal1(it.trendKg),
            )
        }
        val mealRows = db.intakeDao().getAll().map { it.toDomain() }.sortedWith(compareBy({ it.timestamp }, { it.id })).map {
            CsvFormat.row(CsvFormat.date(it.logicalDate), CsvFormat.time(it.timestamp, zone), it.name, it.kcal.toString(), sourceText(it.source))
        }
        val allActivities = db.activityEntryDao().getAll().map { it.toDomain() }
        val activityDays = allActivities.groupBy { it.logicalDate }
        val activityRows = allActivities.filter { !it.excluded }
            .sortedWith(compareBy({ it.logicalDate }, { it.updatedAt }, { it.id })).map {
                val type = types[it.typeId]
                // Tage ohne Tageswerte (vor dem Starttag) haben keinen Grundumsatz und ergeben 0 kcal.
                val kcal = ActivityEnergy.netKcal(it, type, bmrByDate[it.logicalDate] ?: 0.0, activityDays[it.logicalDate].orEmpty()).roundToInt()
                CsvFormat.row(CsvFormat.date(it.logicalDate), type?.name ?: UNKNOWN_ACTIVITY, it.durationMin.toString(), kcal.toString())
            }
        val weightRows = db.weightDao().getAll().map { it.toDomain() }.sortedWith(compareBy({ it.timestamp }, { it.id })).map {
            CsvFormat.row(CsvFormat.date(it.logicalDate), CsvFormat.time(it.timestamp, zone), CsvFormat.decimal1(it.kg))
        }

        val zip = ZipOutputStream(out)
        zip.add("tage.csv", DAY_HEADER, dayRows)
        zip.add("mahlzeiten.csv", MEAL_HEADER, mealRows)
        zip.add("aktivitaeten.csv", ACTIVITY_HEADER, activityRows)
        zip.add("gewichte.csv", WEIGHT_HEADER, weightRows)
        zip.finish()
        zip.flush()
    }

    private fun ZipOutputStream.add(name: String, header: List<String>, rows: List<String>) {
        putNextEntry(ZipEntry(name))
        write(CsvFormat.file(header, rows))
        closeEntry()
    }

    private fun statusText(status: DayStatus) = when (status) {
        DayStatus.OPEN -> "OFFEN"
        DayStatus.CLOSED -> "ABGESCHLOSSEN"
        DayStatus.INVALID -> "UNGÜLTIG"
    }

    private fun sourceText(source: IntakeSource) = when (source) {
        IntakeSource.MANUAL -> "Manuell"
        IntakeSource.DISH -> "Gericht"
        IntakeSource.PHOTO_AI -> "Foto-KI"
        IntakeSource.BARCODE -> "Barcode"
        IntakeSource.DRINK -> "Getränk"
    }

    private companion object {
        val DAY_HEADER = listOf("Datum", "Status", "Zufuhr_kcal", "Aktivität_kcal", "TDEE_kcal", "Bilanz_kcal", "Trendgewicht_kg")
        val MEAL_HEADER = listOf("Datum", "Uhrzeit", "Name", "kcal", "Quelle")
        val ACTIVITY_HEADER = listOf("Datum", "Aktivität", "Dauer_min", "kcal")
        val WEIGHT_HEADER = listOf("Datum", "Uhrzeit", "Gewicht_kg")
        const val UNKNOWN_ACTIVITY = "Unbekannt"
    }
}
