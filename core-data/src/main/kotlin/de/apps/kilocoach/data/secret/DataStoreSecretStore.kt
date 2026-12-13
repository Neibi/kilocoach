// Diese Datei implementiert den SecretStore: Werte werden mit einem SecretCipher verschlüsselt und als Base64 im DataStore abgelegt.
// Eingaben sind der eigene DataStore "secrets" (von :app) und der Cipher; genutzt wird der Store von der KI-Anbindung und den Einstellungen.
// Beschädigte oder nicht entschlüsselbare Werte ergeben null, es wird nichts geloggt.
package de.apps.kilocoach.data.secret

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.apps.kilocoach.domain.repository.SecretStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.util.Base64

/** [SecretStore] mit AES-GCM-verschlüsselten Werten (Base64) im Preferences-DataStore. */
class DataStoreSecretStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
) : SecretStore {

    /** Liefert `null` bei unbekanntem Schlüssel und bei jedem Fehler (Base64, Tag, Keystore). Der kaputte Wert bleibt bis zum nächsten [put]. */
    override suspend fun get(key: String): String? {
        val stored = dataStore.data.first()[stringPreferencesKey(key)] ?: return null
        return try {
            String(cipher.decrypt(Base64.getDecoder().decode(stored)), Charsets.UTF_8)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun put(key: String, value: String) {
        val encoded = Base64.getEncoder().encodeToString(cipher.encrypt(value.toByteArray(Charsets.UTF_8)))
        dataStore.edit { it[stringPreferencesKey(key)] = encoded }
    }

    override suspend fun clear(key: String) {
        dataStore.edit { it.remove(stringPreferencesKey(key)) }
    }
}
