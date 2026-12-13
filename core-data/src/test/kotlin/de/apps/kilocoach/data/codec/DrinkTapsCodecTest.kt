// Diese Testdatei prüft den DrinkTapsCodec (D-101): Rundreise "330:2,500:1", leere Zähler als null und toleranter Umgang mit Müll.
// Getestet wird codec/DrinkTapsCodec.kt; es sind keine Fakes nötig.
package de.apps.kilocoach.data.codec

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DrinkTapsCodecTest {
    @Test fun roundtrip() {
        assertEquals("330:2,500:1", DrinkTapsCodec.encode(mapOf(500 to 1, 330 to 2)))
        assertEquals(mapOf(330 to 2, 500 to 1), DrinkTapsCodec.decode("330:2,500:1"))
    }

    @Test fun emptyIsNull() {
        assertNull(DrinkTapsCodec.encode(emptyMap()))
        assertNull(DrinkTapsCodec.encode(mapOf(500 to 0)))
        assertEquals(emptyMap(), DrinkTapsCodec.decode(null))
        assertEquals(emptyMap(), DrinkTapsCodec.decode(""))
    }

    @Test fun garbageIsEmpty() {
        assertEquals(emptyMap(), DrinkTapsCodec.decode("abc"))
        assertEquals(emptyMap(), DrinkTapsCodec.decode("330:x"))
        assertEquals(mapOf(500 to 1), DrinkTapsCodec.decode("abc,500:1,330:x,1:2:3"))
    }
}
