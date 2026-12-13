// Diese Datei verwaltet die temporären Foto-Dateien der Aufnahme unterhalb von cache/capture/: neue Datei anlegen, einzelne löschen, den Ordner leeren.
// PhotoViewModel (Aufnahme, Löschen nach Speichern/Abbruch/Fehler/Verlassen) und KilocoachApp (Aufräumen beim Start) nutzen sie; das Foto wird nie dauerhaft gespeichert (D-52).
package de.apps.kilocoach.intake.photo

import java.io.File

/** Dateiablage für Aufnahmen; [dir] ist `cacheDir/capture` (in file_paths.xml freigegeben). Löscht nie etwas außerhalb von [dir]. */
class TempPhotoStore(private val dir: File) {
    /** Legt eine neue, leere JPEG-Datei in [dir] an (der Ordner wird bei Bedarf erzeugt). */
    fun newFile(): File {
        dir.mkdirs()
        return File.createTempFile("photo_", ".jpg", dir)
    }

    /** Löscht [file], aber nur wenn sie direkt oder tiefer unter [dir] liegt; gibt `true` zurück, wenn danach keine Datei mehr da ist. */
    fun delete(file: File): Boolean {
        if (!isInside(file)) return false
        return !file.exists() || file.delete()
    }

    /** Löscht alle Inhalte unterhalb von [dir] (der Ordner selbst bleibt); mit [minAgeMs] > 0 nur Dateien, die mindestens so alt sind. */
    fun clear(minAgeMs: Long = 0L, now: Long = System.currentTimeMillis()) {
        dir.listFiles()?.forEach { clearEntry(it, minAgeMs, now) }
    }

    private fun clearEntry(file: File, minAgeMs: Long, now: Long) {
        if (file.isDirectory && !java.nio.file.Files.isSymbolicLink(file.toPath())) {
            file.listFiles()?.forEach { clearEntry(it, minAgeMs, now) }
        }
        if (now - file.lastModified() >= minAgeMs) file.delete()
    }

    private fun isInside(file: File): Boolean {
        val base = dir.canonicalFile
        val target = file.canonicalFile
        return target != base && target.path.startsWith(base.path + File.separator)
    }

    companion object {
        /** Beim App-Start werden nur Dateien gelöscht, die älter sind (die Kamera-App könnte unseren Prozess verdrängt haben). */
        const val STALE_AFTER_MS: Long = 10 * 60 * 1000L

        /** Ablage `cacheDir/capture`. */
        fun forCacheDir(cacheDir: File): TempPhotoStore = TempPhotoStore(File(cacheDir, "capture"))
    }
}
