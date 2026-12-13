// Diese Testdatei prüft die reine Größenberechnung ImagePreparer.scaledSize: Quer-, Hochformat, kleine Bilder und quadratische Bilder.
// Die Bitmap-Verarbeitung selbst läuft nur auf dem Gerät und ist Teil der manuellen Prüfung in Aufgabe 26.
package de.apps.kilocoach.aiestimation

import org.junit.Test
import kotlin.test.assertEquals

class ImagePreparerTest {
    @Test fun landscape() = assertEquals(1024 to 768, ImagePreparer.scaledSize(4000, 3000))

    @Test fun portrait() = assertEquals(768 to 1024, ImagePreparer.scaledSize(3000, 4000))

    @Test fun smallStaysUnchanged() = assertEquals(800 to 600, ImagePreparer.scaledSize(800, 600))

    @Test fun square() = assertEquals(1024 to 1024, ImagePreparer.scaledSize(1025, 1025))
}
