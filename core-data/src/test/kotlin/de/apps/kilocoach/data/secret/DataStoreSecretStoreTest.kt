// Diese Datei testet DataStoreSecretStore mit einem Fake-Cipher und mit AesGcmCipher samt Software-Schlüssel.
// Sie nutzt einen Datei-DataStore im temporären Ordner unter Robolectric und liest Rohwerte direkt aus dem DataStore.
// Getestet wird DataStoreSecretStore.kt in data/secret.
package de.apps.kilocoach.data.secret

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Base64
import javax.crypto.KeyGenerator
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class DataStoreSecretStoreTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var file: File
    private lateinit var dataStore: DataStore<Preferences>
    private val secret = "sk-test-123"
    private val name = stringPreferencesKey("k")

    /** Umkehrbarer Fake: XOR mit 0x5A. */
    private val xorCipher = object : SecretCipher {
        override fun encrypt(plain: ByteArray) = ByteArray(plain.size) { (plain[it].toInt() xor 0x5A).toByte() }
        override fun decrypt(data: ByteArray) = encrypt(data)
    }
    private val aes = AesGcmCipher { key }

    private companion object {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    @Before fun setUp() {
        file = File.createTempFile("secrets", ".preferences_pb").also { it.delete() }
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    @After fun tearDown() {
        scope.cancel()
        file.delete()
    }

    private suspend fun raw() = dataStore.data.first()[name]

    @Test fun unknownKeyIsNull() = runBlocking {
        assertNull(DataStoreSecretStore(dataStore, aes).get("unbekannt"))
    }

    @Test fun putThenGetWithAes() = runBlocking {
        val store = DataStoreSecretStore(dataStore, aes)
        store.put("k", secret)
        assertEquals(secret, store.get("k"))
    }

    @Test fun rawValueHasNoPlaintextWithFakeCipher() = runBlocking {
        val store = DataStoreSecretStore(dataStore, xorCipher)
        store.put("k", secret)
        assertFalse(raw()!!.contains(secret))
        assertEquals(secret, store.get("k"))
    }

    @Test fun rawValueHasNoPlaintextWithAes() = runBlocking {
        DataStoreSecretStore(dataStore, aes).put("k", secret)
        val stored = raw()!!
        assertFalse(stored.contains(secret))
        assertFalse(String(Base64.getDecoder().decode(stored), Charsets.ISO_8859_1).contains(secret))
    }

    @Test fun samePlaintextTwiceGivesDifferentStoredValues() = runBlocking {
        val store = DataStoreSecretStore(dataStore, aes)
        store.put("k", secret)
        val first = raw()
        store.put("k", secret)
        assertNotEquals(first, raw())
    }

    @Test fun tamperedByteGivesNull() = runBlocking {
        val store = DataStoreSecretStore(dataStore, aes)
        store.put("k", secret)
        val bytes = Base64.getDecoder().decode(raw()!!)
        bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 1).toByte()
        dataStore.edit { it[name] = Base64.getEncoder().encodeToString(bytes) }
        assertNull(store.get("k"))
    }

    @Test fun invalidBase64GivesNullAndKeepsValue() = runBlocking {
        dataStore.edit { it[name] = "%%%kein base64%%%" }
        val store = DataStoreSecretStore(dataStore, aes)
        assertNull(store.get("k"))
        assertTrue(raw() != null)
        store.put("k", secret)
        assertEquals(secret, store.get("k"))
    }

    @Test fun clearRemovesValue() = runBlocking {
        val store = DataStoreSecretStore(dataStore, aes)
        store.put("k", secret)
        store.clear("k")
        assertNull(store.get("k"))
        assertNull(raw())
    }
}
