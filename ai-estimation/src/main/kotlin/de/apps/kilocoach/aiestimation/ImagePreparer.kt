// Diese Datei verkleinert ein Foto vor dem Senden an die KI: längste Kante höchstens 1024 px, EXIF-Rotation angewendet, JPEG-Qualität 80.
// Die Eingabe sind die Bytes aus dem Photo Picker/der Kamera (Aufgabe 26); das Ergebnis geht an CalorieEstimator.estimate.
// Die Größenberechnung (scaledSize) ist rein und separat testbar.
package de.apps.kilocoach.aiestimation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImagePreparer {
    const val MAX_EDGE = 1024
    const val JPEG_QUALITY = 80

    /** Zielgröße (Breite, Höhe) bei längster Kante [max]; kleinere Bilder bleiben unverändert. */
    fun scaledSize(w: Int, h: Int, max: Int = MAX_EDGE): Pair<Int, Int> {
        val longest = max(w, h)
        if (longest <= max) return w to h
        val factor = max.toDouble() / longest
        return maxOf(1, (w * factor).roundToInt()) to maxOf(1, (h * factor).roundToInt())
    }

    /** Dekodiert, dreht nach EXIF, skaliert und kodiert als JPEG. Wirft [IllegalArgumentException] bei unlesbaren Bytes. */
    fun prepare(bytes: ByteArray): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Bild nicht lesbar" }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
        val decoded = requireNotNull(
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }),
        ) { "Bild nicht lesbar" }

        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val (tw, th) = scaledSize(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            postScale(tw.toFloat() / decoded.width, th.toFloat() / decoded.height)
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
            }
        }
        val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        return ByteArrayOutputStream().use { out ->
            result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    }
}
