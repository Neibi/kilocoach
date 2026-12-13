// Diese Datei liest die Bytes einer Sicherungsdatei, prüft Format, Version und Inhalt und liefert ein Validated-Ergebnis.
// Eingabe sind die Dateibytes und die MigrationChain; sie dekodiert über dto/BackupDto.kt und DtoMapper.kt.
// Genutzt wird sie von JsonBackupService (Vorschau und Import); Warnungen zu verwaisten Verweisen kommen aus MergeEngine.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.data.backup.dto.BackupFileDto
import de.apps.kilocoach.domain.repository.BackupError
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.repository.BackupWarning
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.time.Instant
import java.time.format.DateTimeParseException

/** Gemeinsame Json-Konfiguration: deterministische Ausgabe, `encodeDefaults = true`, lesend tolerant gegenüber Zusatzfeldern. */
internal val backupJson = Json {
    encodeDefaults = true
    prettyPrint = true
    ignoreUnknownKeys = true
}

/** Ergebnis der Prüfung. [snapshot] ist bei Fehlern nur bestmöglich befüllt oder `null`; importierbar ist nur ohne [errors]. */
internal class Validated(
    val schemaVersion: Int,
    val needsMigration: Boolean,
    val exportedAt: Instant?,
    val snapshot: BackupSnapshot?,
    val errors: List<BackupError>,
    val warnings: List<BackupWarning>,
)

internal class BackupValidator(private val chain: MigrationChain) {

    /** Prüft [bytes]; wirft nie. */
    fun validate(bytes: ByteArray): Validated {
        val root = try {
            backupJson.parseToJsonElement(String(bytes, Charsets.UTF_8)) as? JsonObject
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } ?: return failed(0, false, BackupErrorCode.NOT_JSON)

        val versionPrimitive = root["schemaVersion"] as? JsonPrimitive
        val version = versionPrimitive?.takeIf { !it.isString }?.intOrNull
            ?: return failed(0, false, BackupErrorCode.MISSING_SCHEMA_VERSION)
        if (version > CURRENT_SCHEMA_VERSION) return failed(version, false, BackupErrorCode.NEWER_VERSION)
        val needsMigration = version < CURRENT_SCHEMA_VERSION

        val migrated = try {
            chain.migrate(root, version)
        } catch (e: Exception) {
            return failed(version, needsMigration, BackupErrorCode.MIGRATION_FAILED, e.message)
        } ?: return failed(version, needsMigration, BackupErrorCode.UNKNOWN_VERSION, version.toString())

        val file = try {
            backupJson.decodeFromJsonElement(BackupFileDto.serializer(), migrated)
        } catch (e: MissingFieldException) {
            return failed(version, needsMigration, BackupErrorCode.MISSING_FIELD, e.message)
        } catch (e: SerializationException) {
            return failed(version, needsMigration, BackupErrorCode.INVALID_VALUE, e.message)
        } catch (e: IllegalArgumentException) {
            return failed(version, needsMigration, BackupErrorCode.INVALID_VALUE, e.message)
        }

        val errors = mutableListOf<BackupError>()
        val exportedAt = try {
            Instant.parse(file.exportedAt)
        } catch (_: DateTimeParseException) {
            errors += BackupError(BackupErrorCode.INVALID_VALUE, "exportedAt")
            null
        }
        val snapshot = DtoMapper.toSnapshot(file.data, errors)
        val warnings = MergeEngine.fixOrphans(snapshot).warnings
        return Validated(version, needsMigration, exportedAt, snapshot, errors, warnings)
    }

    private fun failed(version: Int, needsMigration: Boolean, code: BackupErrorCode, detail: String? = null) =
        Validated(version, needsMigration, null, null, listOf(BackupError(code, detail)), emptyList())
}
