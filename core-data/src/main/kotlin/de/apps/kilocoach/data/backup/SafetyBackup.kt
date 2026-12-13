// Diese Datei schreibt das Sicherheits-Backup vor einem Import und räumt alte Backups auf (D-11).
// Eingaben sind der Backup-Ordner (später filesDir/backups), die Clock für den Dateinamen und der fertige JSON-Inhalt.
// Genutzt wird sie von JsonBackupService; Dateinamen sind kilocoach-backup-yyyyMMdd-HHmmssSSS.json in UTC, die neuesten 5 bleiben.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.domain.time.Clock
import java.io.File
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

internal class SafetyBackup(
    private val dir: File,
    private val clock: Clock,
    private val keep: Int = KEEP,
) {
    /** Schreibt [content] atomar (Temp-Datei, dann Umbenennen), löscht ältere Backups über [keep] und liefert den Dateinamen. */
    fun write(content: ByteArray): String {
        check(dir.isDirectory || dir.mkdirs()) { "Backup-Ordner nicht anlegbar" }
        val name = "$PREFIX${FORMAT.format(clock.now())}$SUFFIX"
        val tmp = File(dir, "$name.tmp")
        tmp.writeBytes(content)
        val target = File(dir, name)
        check(tmp.renameTo(target) || (target.delete() && tmp.renameTo(target))) { "Backup nicht schreibbar" }
        prune()
        return name
    }

    private fun prune() {
        val files = dir.listFiles { f -> NAME.matches(f.name) }.orEmpty().sortedBy { it.name }
        files.dropLast(keep).forEach { it.delete() }
    }

    companion object {
        const val KEEP = 5
        private const val PREFIX = "kilocoach-backup-"
        private const val SUFFIX = ".json"
        /** UTC: die Namen sortieren dann chronologisch, auch über Zeitumstellungen und Zeitzonenwechsel hinweg. */
        private val FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmssSSS").withZone(ZoneOffset.UTC)
        private val NAME = Regex("""kilocoach-backup-\d{8}-\d{9}\.json""")
    }
}
