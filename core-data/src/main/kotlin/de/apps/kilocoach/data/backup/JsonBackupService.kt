// Diese Datei implementiert BackupService mit JSON-Schema v1: Export, Vorschau und Import (Ersetzen/Zusammenführen).
// Sie liest und schreibt über die DAOs der KilocoachDatabase und das SettingsRepository; den SecretStore kennt sie nicht (D-14).
// Genutzt wird sie später von der Export-/Import-Oberfläche (Aufgabe 11) über :app; Hilfsklassen liegen im selben Package.
package de.apps.kilocoach.data.backup

import androidx.room.withTransaction
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.data.mapper.toEntity
import de.apps.kilocoach.data.backup.dto.BackupFileDto
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupImportException
import de.apps.kilocoach.domain.repository.BackupService
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.ImportPreview
import de.apps.kilocoach.domain.repository.ImportResult
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * JSON-Sicherung (Schema v1). [backupDir] ist der Ordner für Sicherheits-Backups (später `filesDir/backups`),
 * [clock] liefert `exportedAt` und den Namen der Backup-Datei. [csvExporter] übernimmt `exportCsv` (ohne ihn wirft es). Importe laufen nacheinander (Mutex).
 */
class JsonBackupService(
    private val db: KilocoachDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock,
    backupDir: File,
    migrations: MigrationChain = MigrationChain(),
    private val csvExporter: CsvExporter? = null,
) : BackupService {
    private val validator = BackupValidator(migrations)
    private val safetyBackup = SafetyBackup(backupDir, clock)
    private val importLock = Mutex()

    override suspend fun exportJson(out: OutputStream) {
        out.write(encode(readLocal()))
        out.flush()
    }

    override suspend fun exportCsv(out: OutputStream) {
        checkNotNull(csvExporter) { "Kein CsvExporter konfiguriert" }.export(out)
    }

    override suspend fun preview(input: InputStream): ImportPreview {
        val v = validator.validate(input.readBytes())
        val s = v.snapshot
        val counts = BackupDataType.entries.associateWith { 0 }.toMutableMap()
        val dates = mutableListOf<LogicalDate>()
        if (s != null) {
            counts[BackupDataType.PROFILE] = if (s.profile != null) 1 else 0
            counts[BackupDataType.WEIGHTS] = s.weights.size
            counts[BackupDataType.INTAKE] = s.intake.size
            counts[BackupDataType.DISHES] = s.dishes.size
            counts[BackupDataType.DRINK_TYPES] = s.drinkTypes.size
            counts[BackupDataType.ACTIVITY_TYPES] = s.activityTypes.size
            counts[BackupDataType.ACTIVITIES] = s.activities.size
            counts[BackupDataType.DAY_RECORDS] = s.dayRecords.size
            counts[BackupDataType.SETTINGS] = if (s.settings != null) 1 else 0
            counts[BackupDataType.SETTINGS_PERIODS] = s.periods.size
            s.weights.mapTo(dates) { it.logicalDate }
            s.intake.mapTo(dates) { it.logicalDate }
            s.activities.mapTo(dates) { it.logicalDate }
            s.dayRecords.mapTo(dates) { it.logicalDate }
        }
        return ImportPreview(
            schemaVersion = v.schemaVersion,
            exportedAt = v.exportedAt,
            counts = counts,
            dateFrom = dates.minOrNull(),
            dateTo = dates.maxOrNull(),
            warnings = v.warnings,
            errors = v.errors,
            needsMigration = v.needsMigration,
        )
    }

    override suspend fun import(input: InputStream, mode: ImportMode): ImportResult {
        val v = validator.validate(input.readBytes())
        val imported = v.snapshot
        if (v.errors.isNotEmpty() || imported == null) throw BackupImportException(v.errors)
        return importLock.withLock {
            val local = readLocal()
            val backupName = safetyBackup.write(encode(local))
            val outcome = if (mode == ImportMode.REPLACE) MergeEngine.replace(imported) else MergeEngine.merge(local, imported)
            // Room zuerst in einer Transaktion, AppSettings (DataStore) zuletzt: beides zusammen ist nicht atomar.
            write(outcome.write, clearFirst = mode == ImportMode.REPLACE)
            outcome.write.settings?.let { settings.save(it) }
            ImportResult(outcome.perType, outcome.warnings, backupName)
        }
    }

    private fun encode(snapshot: BackupSnapshot): ByteArray =
        backupJson.encodeToString(BackupFileDto.serializer(), DtoMapper.toDto(snapshot, clock.now())).toByteArray(Charsets.UTF_8)

    private suspend fun readLocal(): BackupSnapshot {
        val appSettings = settings.observe().first()
        return db.withTransaction {
            BackupSnapshot(
                profile = db.profileDao().getAll().firstOrNull()?.toDomain(),
                weights = db.weightDao().getAll().map { it.toDomain() },
                intake = db.intakeDao().getAll().map { it.toDomain() },
                dishes = db.dishDao().getAll().map { it.toDomain() },
                drinkTypes = db.drinkTypeDao().getAll().map { it.toDomain() },
                activityTypes = db.activityTypeDao().getAll().map { it.toDomain() },
                activities = db.activityEntryDao().getAll().map { it.toDomain() },
                dayRecords = db.dayRecordDao().getAll().map { it.toDomain() },
                settings = appSettings,
                periods = db.settingsPeriodDao().getAll().map { it.toDomain() },
            )
        }
    }

    private suspend fun write(w: BackupSnapshot, clearFirst: Boolean) {
        db.withTransaction {
            if (clearFirst) {
                db.profileDao().deleteAll()
                db.weightDao().deleteAll()
                db.intakeDao().deleteAll()
                db.dishDao().deleteAll()
                db.drinkTypeDao().deleteAll()
                db.activityTypeDao().deleteAll()
                db.activityEntryDao().deleteAll()
                db.dayRecordDao().deleteAll()
                db.settingsPeriodDao().deleteAll()
            }
            w.profile?.let {
                db.profileDao().deleteAll()
                db.profileDao().upsert(it.toEntity())
            }
            w.weights.forEach { db.weightDao().upsert(it.toEntity()) }
            w.intake.forEach { db.intakeDao().upsert(it.toEntity()) }
            w.dishes.forEach { db.dishDao().upsert(it.toEntity()) }
            w.drinkTypes.forEach { db.drinkTypeDao().upsert(it.toEntity()) }
            w.activityTypes.forEach { db.activityTypeDao().upsert(it.toEntity()) }
            w.activities.forEach { db.activityEntryDao().upsert(it.toEntity()) }
            w.dayRecords.forEach { db.dayRecordDao().upsert(it.toEntity()) }
            w.periods.forEach { db.settingsPeriodDao().upsert(it.toEntity()) }
        }
    }
}
