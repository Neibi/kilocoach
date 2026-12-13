// Diese Datei enthält die Ergebnis-Typen von BackupService: Vorschau, Import-Ergebnis, Fehler- und Warncodes.
// Sie werden von JsonBackupService (core-data) befüllt; Texte gibt es hier bewusst nicht, nur Codes mit Detail.
// Die Export-/Import-Oberfläche (Aufgabe 11) ordnet die Codes Texten in strings.xml zu.
package de.apps.kilocoach.domain.repository

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/** Datenarten einer Sicherung, in der Reihenfolge der Datei. */
enum class BackupDataType {
    PROFILE, WEIGHTS, INTAKE, DISHES, DRINK_TYPES, ACTIVITY_TYPES, ACTIVITIES, DAY_RECORDS, SETTINGS, SETTINGS_PERIODS,
}

/** Fehlercodes: Die Datei ist nicht importierbar. */
enum class BackupErrorCode {
    /** Kein gültiges JSON bzw. kein JSON-Objekt. */
    NOT_JSON,

    /** `schemaVersion` fehlt oder ist keine ganze Zahl. */
    MISSING_SCHEMA_VERSION,

    /** Datei stammt aus einer neueren App-Version. */
    NEWER_VERSION,

    /** Ältere Version, für die es keinen Migrationsweg gibt. */
    UNKNOWN_VERSION,

    /** Pflichtfeld fehlt; Detail nennt Feld und Pfad. */
    MISSING_FIELD,

    /** Doppelte `id` (bzw. doppeltes Datum bei Tagesabschlüssen, doppeltes `validFrom` bei Perioden). */
    DUPLICATE_ID,

    /** Kalorienwert kleiner 0. */
    NEGATIVE_KCAL,

    /** Gewicht kleiner oder gleich 0. */
    NON_POSITIVE_KG,

    /** Unbekannter Wert eines Enums (Geschlecht, Quelle, Art). */
    UNKNOWN_ENUM_VALUE,

    /** Wert mit falschem Typ, unlesbares Datum/Zeitstempel oder unzulässiger Wertebereich. */
    INVALID_VALUE,

    /** Ein Migrator ist an der Datei gescheitert. */
    MIGRATION_FAILED,
}

/** Warncodes: Import ist möglich, aber ein Verweis zeigt ins Leere. */
enum class BackupWarningCode {
    /** `dishId` einer Zufuhr existiert nicht; sie wird auf `null` gesetzt. */
    ORPHAN_DISH_ID,

    /** `drinkTypeId` einer Zufuhr existiert nicht; sie wird auf `null` gesetzt. */
    ORPHAN_DRINK_TYPE_ID,

    /** `typeId` einer Aktivität existiert nicht; sie bleibt stehen und zählt fachlich 0 kcal. */
    ORPHAN_ACTIVITY_TYPE_ID,
}

/** Fehler mit optionalem Detail (z. B. betroffene `id` oder Feldname). */
data class BackupError(val code: BackupErrorCode, val detail: String? = null)

/** Warnung mit optionalem Detail (die `id` des betroffenen Eintrags). */
data class BackupWarning(val code: BackupWarningCode, val detail: String? = null)

/**
 * Vorschau einer Sicherungsdatei. Bei ungültiger Datei ist [errors] nicht leer, der Rest ist bestmöglich oder leer
 * (`schemaVersion = 0`, `exportedAt = null`, Anzahlen 0). [counts] enthält alle [BackupDataType]. [dateFrom] und
 * [dateTo] umfassen die `logicalDate` von Gewichten, Zufuhr, Aktivitäten und Tagesabschlüssen.
 */
data class ImportPreview(
    val schemaVersion: Int,
    val exportedAt: Instant?,
    val counts: Map<BackupDataType, Int>,
    val dateFrom: LogicalDate?,
    val dateTo: LogicalDate?,
    val warnings: List<BackupWarning>,
    val errors: List<BackupError>,
    val needsMigration: Boolean,
)

/** Zähler je Datenart eines Imports. */
data class TypeResult(val added: Int, val updated: Int, val unchanged: Int)

/** Ergebnis eines Imports; [safetyBackupFileName] ist der Dateiname im Backup-Ordner. */
data class ImportResult(
    val perType: Map<BackupDataType, TypeResult>,
    val warnings: List<BackupWarning>,
    val safetyBackupFileName: String,
)

/** Wird von `BackupService.import` bei ungültiger Datei geworfen; es wurde nichts geändert und kein Backup angelegt. */
class BackupImportException(val errors: List<BackupError>) :
    Exception("Backup nicht importierbar: ${errors.joinToString { "${it.code}${it.detail?.let { d -> "($d)" } ?: ""}" }}")
