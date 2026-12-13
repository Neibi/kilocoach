// Diese Datei liefert den AES-256-Schlüssel aus dem AndroidKeyStore und legt ihn beim ersten Zugriff an.
// Der Schlüssel ist nicht exportierbar, nicht an Nutzerauthentifizierung gebunden und liegt nicht in der StrongBox.
// Genutzt wird sie von :app als Schlüsselquelle für AesGcmCipher; geprüft wird sie vom androidTest KeystoreKeyProviderTest.
package de.apps.kilocoach.data.secret

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** [SecretKeyProvider] auf Basis des AndroidKeyStore mit dem Alias [ALIAS]. */
class KeystoreKeyProvider : SecretKeyProvider {

    @Synchronized
    override fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(spec)
            generateKey()
        }
    }

    companion object {
        const val ALIAS = "kilocoach_secret_key"
        private const val PROVIDER = "AndroidKeyStore"
        private const val KEY_SIZE_BITS = 256
    }
}
