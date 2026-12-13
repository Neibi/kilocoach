// Diese Testdatei prüft TempPhotoStore mit einem temporären Verzeichnis: neue Dateien liegen unter capture/, delete und clear löschen nur dort (nichts außerhalb, auch nicht über „..“), junge Dateien bleiben bei minAgeMs.
package de.apps.kilocoach.intake.photo

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TempPhotoStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun `clear loescht nur Inhalte unterhalb von capture`() {
        val cache = tmp.root
        val outside = File(cache, "keep.txt").apply { writeText("x") }
        val sibling = File(cache, "other").apply { mkdirs() }
        val siblingFile = File(sibling, "a.jpg").apply { writeText("x") }
        val store = TempPhotoStore.forCacheDir(cache)
        val a = store.newFile().apply { writeText("x") }
        val nested = File(File(cache, "capture"), "sub").apply { mkdirs() }
        val b = File(nested, "b.jpg").apply { writeText("x") }
        store.clear()
        assertFalse(a.exists())
        assertFalse(b.exists())
        assertTrue(File(cache, "capture").isDirectory)
        assertTrue(outside.exists())
        assertTrue(siblingFile.exists())
    }

    @Test fun `delete ignoriert Dateien ausserhalb von capture`() {
        val store = TempPhotoStore.forCacheDir(tmp.root)
        val outside = File(tmp.root, "keep.txt").apply { writeText("x") }
        val sneaky = File(File(tmp.root, "capture"), "../keep.txt")
        assertFalse(store.delete(outside))
        assertFalse(store.delete(sneaky))
        assertTrue(outside.exists())
        val inside = store.newFile()
        assertTrue(store.delete(inside))
        assertFalse(inside.exists())
    }

    @Test fun `clear mit Mindestalter laesst junge Dateien stehen`() {
        val store = TempPhotoStore.forCacheDir(tmp.root)
        val young = store.newFile()
        val old = store.newFile().apply { setLastModified(1_000L) }
        store.clear(minAgeMs = TempPhotoStore.STALE_AFTER_MS)
        assertTrue(young.exists())
        assertFalse(old.exists())
        assertEquals(1, File(tmp.root, "capture").listFiles()!!.size)
    }
}
