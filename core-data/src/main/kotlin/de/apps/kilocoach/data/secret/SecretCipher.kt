// Diese Datei definiert das Interface zum Ver- und Entschlüsseln von Bytes.
// Implementiert wird es von AesGcmCipher (echt) und in Tests durch einfache Fakes; der Aufrufer ist DataStoreSecretStore.
// Fehler beim Entschlüsseln werden als Exception gemeldet, die der SecretStore abfängt.
package de.apps.kilocoach.data.secret

/** Symmetrische Verschlüsselung für Geheimnisse. */
interface SecretCipher {
    /** Verschlüsselt [plain]; das Ergebnis enthält alles, was [decrypt] braucht (z. B. die IV). */
    fun encrypt(plain: ByteArray): ByteArray

    /** Entschlüsselt die Ausgabe von [encrypt]; wirft bei beschädigten oder manipulierten Daten. */
    fun decrypt(data: ByteArray): ByteArray
}
