// Diese Datei testet CsvExporter und CsvFormat: BOM je Datei, Dezimalkomma, Maskierung, Statustexte, Aktivitäts-kcal und ZIP-Inhalt.
// Sie nutzt BackupEnv (In-Memory-DB, Uhr) und übergibt dem Exporter fertige DaySummary-Werte statt echter Berechnung.
// Die erwarteten Zeilen stammen aus docs/tasks/11-export-import-ui-csv.md (Testfälle und Klärung D-79).
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.domain.activity.ActivityEnergy
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneId
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class CsvExporterTest {
    private lateinit var env: BackupEnv
    private var summaries: List<DaySummary> = emptyList()

    @Before fun setUp() {
        env = BackupEnv(Instant.parse("2025-06-03T10:00:00Z"))
    }

    @After fun tearDown() = env.close()

    private fun summary(day: String, status: DayStatus, intake: Int, tdee: Int, activity: Double = 0.0, bmr: Double = 1700.0) =
        DaySummary(date(day), 80.0, bmr, 1.35, 500, activity, tdee, intake, 1500, intake - tdee, status)

    private fun export(): Map<String, ByteArray> = runBlocking {
        env.put(settingsOf("06-01T00:00:00", "06-01"))
        val exporter = CsvExporter(env.db, env.settings, env.clock, FixedZoneProvider(ZoneId.of("Europe/Berlin"))) { _, _ -> summaries }
        val out = ByteArrayOutputStream()
        exporter.export(out)
        val files = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            generateSequence { zip.nextEntry }.forEach { files[it.name] = zip.readBytes() }
        }
        files
    }

    private fun Map<String, ByteArray>.lines(name: String) = getValue(name).toString(Charsets.UTF_8).removePrefix("﻿").trimEnd().split("\r\n")

    @Test fun `weight row uses decimal comma and device zone`() = runBlocking {
        env.put(WeightMeasurement("w1", at("06-01T00:00:00"), date("06-01"), at("06-01T05:30:00"), 80.5))
        assertEquals(listOf("Datum;Uhrzeit;Gewicht_kg", "01.06.2025;07:30;80,5"), export().lines("gewichte.csv"))
    }

    @Test fun `meal names with semicolon and quotes are quoted`() = runBlocking {
        fun meal(id: String, name: String, ts: String, source: IntakeSource = IntakeSource.MANUAL) =
            IntakeEntry(id, at(ts), date("06-01"), at(ts), name, 700, source, null, null, null)
        env.put(
            meal("i1", "Pizza; groß", "06-01T10:15:00"),
            meal("i2", "Das \"Beste\"", "06-01T11:00:00"),
            meal("i3", "Cola", "06-01T12:00:00", IntakeSource.DRINK),
        )
        assertEquals(
            listOf(
                "Datum;Uhrzeit;Name;kcal;Quelle",
                "01.06.2025;12:15;\"Pizza; groß\";700;Manuell",
                "01.06.2025;13:00;\"Das \"\"Beste\"\"\";700;Manuell",
                "01.06.2025;14:00;Cola;700;Getränk",
            ),
            export().lines("mahlzeiten.csv"),
        )
    }

    @Test fun `day row has status, activity kcal and ascii minus`() {
        summaries = listOf(
            summary("06-01", DayStatus.CLOSED, 1900, 2328, activity = 428.4),
            summary("06-02", DayStatus.OPEN, 100, 2000),
            summary("06-03", DayStatus.INVALID, 900, 2000),
        )
        val lines = export().lines("tage.csv")
        assertEquals("Datum;Status;Zufuhr_kcal;Aktivität_kcal;TDEE_kcal;Bilanz_kcal;Trendgewicht_kg", lines[0])
        assertEquals("01.06.2025;ABGESCHLOSSEN;1900;428;2328;-428;80,0", lines[1])
        assertEquals("02.06.2025;OFFEN;100;0;2000;-1900;80,0", lines[2])
        assertEquals("03.06.2025;UNGÜLTIG;900;0;2000;-1100;80,0", lines[3])
    }

    @Test fun `activity row has net kcal as integer`() = runBlocking {
        val type = ActivityType("t2", at("06-01T00:00:00"), "Sport", 6.0, null)
        env.put(type, activityOf("a1", "06-01", "t2"), activityOf("a2", "06-01", "unbekannt"))
        summaries = listOf(summary("06-01", DayStatus.OPEN, 0, 2000, bmr = 1700.0))
        val expected = ActivityEnergy.netKcal(type, 30, 1700.0).roundToInt()
        assertTrue(expected > 0)
        assertEquals(
            listOf("Datum;Aktivität;Dauer_min;kcal", "01.06.2025;Sport;30;$expected", "01.06.2025;Unbekannt;30;0"),
            export().lines("aktivitaeten.csv"),
        )
    }

    @Test fun `empty database gives four files with header only and zip has exactly four entries`() {
        val files = export()
        assertEquals(listOf("tage.csv", "mahlzeiten.csv", "aktivitaeten.csv", "gewichte.csv"), files.keys.toList())
        files.forEach { (_, bytes) -> assertEquals(listOf(0xEF, 0xBB, 0xBF), bytes.take(3).map { it.toInt() and 0xFF }) }
        files.keys.forEach { assertEquals(1, files.lines(it).size) }
    }
}
