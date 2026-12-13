// Diese Datei prüft auf einem Gerät oder Emulator den echten AndroidKeyStore: Schlüssel wird angelegt, Roundtrip, simulierter Neustart.
// Sie nutzt KeystoreKeyProvider und AesGcmCipher und löscht den Alias vor und nach jedem Test, damit sie wiederholbar ist.
// Gestartet wird sie in Android Studio oder mit :core-data:connectedDebugAndroidTest (siehe README).
package de.apps.kilocoach.data.secret

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

@RunWith(AndroidJUnit4::class)
class KeystoreKeyProviderTest {
    private val plain = "sk-test-123".toByteArray()

    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun deleteAlias() {
        store().deleteEntry(KeystoreKeyProvider.ALIAS)
    }

    @Before fun setUp() = deleteAlias()

    @After fun tearDown() = deleteAlias()

    @Test fun keyIsCreated() {
        assertTrue(!store().containsAlias(KeystoreKeyProvider.ALIAS))
        KeystoreKeyProvider().key()
        assertTrue(store().containsAlias(KeystoreKeyProvider.ALIAS))
    }

    @Test fun roundtrip() {
        val cipher = AesGcmCipher(KeystoreKeyProvider())
        val encrypted = cipher.encrypt(plain)
        assertEquals(12 + plain.size + 16, encrypted.size)
        assertArrayEquals(plain, cipher.decrypt(encrypted))
    }

    @Test fun secondProviderInstanceDecryptsDataOfFirst() {
        val encrypted = AesGcmCipher(KeystoreKeyProvider()).encrypt(plain)
        val restarted = AesGcmCipher(KeystoreKeyProvider())
        assertArrayEquals(plain, restarted.decrypt(encrypted))
    }
}
