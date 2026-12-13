// Diese Datei definiert das Interface BarcodeScanner mit dem Ergebnis ScanResult und die Implementierung GmsBarcodeScanner über den Code-Scanner der Google-Play-Dienste (Aufgabe 26b).
// Der Scanner läuft in einer eigenen Oberfläche der Play-Dienste, deshalb braucht die App keine CAMERA-Berechtigung. BarcodeEntryScreen erzeugt ihn aus der aktuellen Activity,
// das BarcodeViewModel nutzt nur das Interface (Tests mit Fake). Ein Fehler der Scan-Aufgabe (z. B. Modul nicht ladbar) gilt als „nicht verfügbar“, ein Abbruch als „abgebrochen“.
package de.apps.kilocoach.intake.barcode

import android.app.Activity
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface ScanResult {
    data class Code(val value: String) : ScanResult

    data object Cancelled : ScanResult

    data object Unavailable : ScanResult
}

interface BarcodeScanner {
    /** Öffnet den Scanner und wartet auf Code, Abbruch oder Fehler; wirft nie (außer bei Abbruch der Coroutine). */
    suspend fun scan(): ScanResult
}

/** Scanner über `play-services-code-scanner` für EAN-13, EAN-8, UPC-A und UPC-E. */
class GmsBarcodeScanner(private val activity: Activity) : BarcodeScanner {
    override suspend fun scan(): ScanResult = suspendCancellableCoroutine { cont ->
        fun finish(result: ScanResult) {
            if (cont.isActive) cont.resume(result)
        }
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build()
            GmsBarcodeScanning.getClient(activity, options).startScan()
                .addOnSuccessListener { barcode ->
                    val value = barcode.rawValue
                    finish(if (value.isNullOrBlank()) ScanResult.Cancelled else ScanResult.Code(value))
                }
                .addOnCanceledListener { finish(ScanResult.Cancelled) }
                .addOnFailureListener { finish(ScanResult.Unavailable) }
        } catch (e: Exception) {
            finish(ScanResult.Unavailable)
        }
    }
}
