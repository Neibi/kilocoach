// Diese Datei implementiert SecretCipher mit AES/GCM/NoPadding, 12-Byte-IV vorangestellt und 128-Bit-Tag.
// Den Schlüssel liefert ein SecretKeyProvider (KeystoreKeyProvider auf Android, ein Software-Schlüssel in JVM-Tests).
// Genutzt wird sie von DataStoreSecretStore.
package de.apps.kilocoach.data.secret

import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Liefert den AES-Schlüssel; wird bei jeder Operation neu abgefragt. */
fun interface SecretKeyProvider {
    fun key(): SecretKey
}

/**
 * AES-GCM. Beim Verschlüsseln wird keine IV vorgegeben: Keystore-Schlüssel verlangen zufällige IVs, die Cipher erzeugt sie
 * (12 Byte) und sie wird dem Chiffretext vorangestellt. Das Ergebnis ist `IV || Chiffretext || Tag`.
 */
class AesGcmCipher(private val keyProvider: SecretKeyProvider) : SecretCipher {

    override fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.key())
        val iv = cipher.iv
        return iv + cipher.doFinal(plain)
    }

    override fun decrypt(data: ByteArray): ByteArray {
        if (data.size < IV_BYTES + TAG_BYTES) throw GeneralSecurityException("Daten zu kurz")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider.key(), GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES))
        return cipher.doFinal(data, IV_BYTES, data.size - IV_BYTES)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val TAG_BYTES = TAG_BITS / 8
    }
}
