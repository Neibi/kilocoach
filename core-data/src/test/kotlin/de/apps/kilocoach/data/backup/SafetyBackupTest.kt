// Diese Datei testet das Sicherheits-Backup vor jedem Import: Dateiname, Inhalt, Aufräumen auf die neuesten 5 Dateien.
// Die Clock ist fest und wird pro Import um eine Sekunde weitergestellt; der Backup-Ordner existiert zu Beginn nicht.
// Getestet werden SafetyBackup.kt und der Ablauf in JsonBackupService.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.repository.ImportMode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class SafetyBackupTest {
    private lateinit var env: BackupEnv

    @Before fun setUp() {
        env = BackupEnv()
    }

    @After fun tearDown() = env.close()

    @Test fun backupHoldsStateBeforeImportAndUsesUtcClockName() = runBlocking {
        env.seedFull()
        env.clock.instant = Instant.parse("2025-06-01T22:30:15.123Z")
        val before = env.export()
        val file = fileFrom { put(dishOf("x", "Neu", "06-02T00:00:00")) }

        val result = env.import(file, ImportMode.REPLACE)

        assertEquals("kilocoach-backup-20250601-223015123.json", result.safetyBackupFileName)
        assertEquals(listOf(result.safetyBackupFileName), env.backupFiles())
        assertEquals(before, File(env.dir, result.safetyBackupFileName).readText())
    }

    @Test fun mergeImportAlsoCreatesBackup() = runBlocking {
        val result = env.import(fileFrom { seedFull() }, ImportMode.MERGE)
        assertTrue(File(env.dir, result.safetyBackupFileName).isFile)
    }

    @Test fun sixImportsKeepExactlyTheNewestFive() = runBlocking {
        val file = fileFrom { seedFull() }
        val names = (1..6).map {
            env.clock.instant = env.clock.instant.plusSeconds(1)
            env.import(file, if (it % 2 == 0) ImportMode.MERGE else ImportMode.REPLACE).safetyBackupFileName
        }
        assertEquals(6, names.toSet().size)
        assertEquals(5, env.backupFiles().size)
        assertFalse(names.first() in env.backupFiles())
        assertEquals(names.drop(1).sorted(), env.backupFiles())
    }

    @Test fun otherFilesInBackupDirAreNotTouched() = runBlocking {
        env.dir.mkdirs()
        File(env.dir, "notizen.txt").writeText("bleibt")
        val file = fileFrom { seedFull() }
        repeat(7) {
            env.clock.instant = env.clock.instant.plusSeconds(1)
            env.import(file, ImportMode.MERGE)
        }
        assertEquals(6, env.backupFiles().size)
        assertTrue("notizen.txt" in env.backupFiles())
    }

    @Test fun noTempFilesRemain() = runBlocking {
        env.import(fileFrom { seedFull() }, ImportMode.MERGE)
        assertTrue(env.backupFiles().none { it.endsWith(".tmp") })
    }

    @Test fun previewAndExportCreateNoBackup() = runBlocking {
        val file = fileFrom { seedFull() }
        env.preview(file)
        env.export()
        assertTrue(env.backupFiles().isEmpty())
    }
}
