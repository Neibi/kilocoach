// Diese Datei testet AesGcmCipher mit einem Software-Schlüssel aus KeyGenerator (JVM, kein AndroidKeyStore).
// Geprüft werden Roundtrip, zufällige IV, Manipulationserkennung und falsche Schlüssel.
// Getestet wird AesGcmCipher.kt in data/secret.
package de.apps.kilocoach.data.secret

import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class AesGcmCipherTest {
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = AesGcmCipher { key }
    private val plain = "sk-test-123".toByteArray()

    @Test fun roundtrip() {
        assertContentEquals(plain, cipher.decrypt(cipher.encrypt(plain)))
    }

    @Test fun sameInputGivesDifferentCiphertexts() {
        val a = cipher.encrypt(plain)
        val b = cipher.encrypt(plain)
        assertFalse(a.contentEquals(b))
    }

    @Test fun ivIsTwelveBytesPrepended() {
        assertEquals(12 + plain.size + 16, cipher.encrypt(plain).size)
    }

    @Test fun tamperedCiphertextFails() {
        val data = cipher.encrypt(plain)
        data[data.size - 1] = (data[data.size - 1].toInt() xor 1).toByte()
        assertFailsWith<GeneralSecurityException> { cipher.decrypt(data) }
    }

    @Test fun tooShortDataFails() {
        assertFailsWith<GeneralSecurityException> { cipher.decrypt(ByteArray(5)) }
    }

    @Test fun otherKeyFails() {
        val other = AesGcmCipher { KeyGenerator.getInstance("AES").apply { init(256) }.generateKey() }
        assertFailsWith<GeneralSecurityException> { other.decrypt(cipher.encrypt(plain)) }
    }
}
