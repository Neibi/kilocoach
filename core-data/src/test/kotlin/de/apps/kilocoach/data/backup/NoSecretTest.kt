// Diese Datei testet, dass der API-Key (SecretStore, D-14) nie in einem Backup landet, der Export aber kein aiModelName mehr schreibt und alte Dateien mit diesem Feld weiter importierbar sind.
// Sie legt einen Fake-SecretStore mit Geheimnis an, exportiert, importiert (inkl. Sicherheits-Backup) und durchsucht alle Ausgaben.
// Getestet wird JsonBackupService.kt; der Service darf den SecretStore nicht einmal als Konstruktor-Abhängigkeit haben.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.SecretStore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class NoSecretTest {
    private lateinit var env: BackupEnv

    private class MapSecretStore : SecretStore {
        val map = mutableMapOf<String, String>()
        override suspend fun get(key: String) = map[key]
        override suspend fun put(key: String, value: String) { map[key] = value }
        override suspend fun clear(key: String) { map.remove(key) }
    }

    @Before fun setUp() {
        env = BackupEnv()
    }

    @After fun tearDown() = env.close()

    @Test fun exportAndSafetyBackupNeverContainTheSecret() = runBlocking {
        val secrets = MapSecretStore()
        secrets.put("openrouter", "sk-or-SECRET123")
        env.seedFull()

        val json = env.export()
        assertFalse(json.contains("SECRET123"))
        assertFalse(json.contains("sk-or"))
        assertFalse(json.contains("openrouter"))
        assertFalse(json.contains("aiModelName"))

        val result = env.import(json, ImportMode.MERGE)
        assertFalse(File(env.dir, result.safetyBackupFileName).readText().contains("SECRET123"))
        assertTrue(secrets.get("openrouter") == "sk-or-SECRET123")
    }

    @Test fun importOfOldFileWithAiModelNameSucceeds() = runBlocking {
        env.seedFull()
        val old = editData(env.export()) { data ->
            val settings = data.getValue("settings").jsonObject.toMutableMap()
            settings["aiModelName"] = JsonPrimitive("modell-x")
            data["settings"] = JsonObject(settings)
        }
        assertTrue(old.contains("\"aiModelName\":\"modell-x\""))
        env.import(old, ImportMode.REPLACE)
        assertEquals(1.5, env.appSettings().divergenceThresholdKg)
    }

    @Test fun serviceHasNoSecretStoreDependency() {
        val types = JsonBackupService::class.java.constructors.flatMap { it.parameterTypes.toList() } +
            JsonBackupService::class.java.declaredFields.map { it.type }
        assertTrue(types.none { SecretStore::class.java.isAssignableFrom(it) })
    }
}
