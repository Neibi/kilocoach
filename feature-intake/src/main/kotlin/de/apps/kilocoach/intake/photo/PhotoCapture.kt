// Diese Datei enthält die Android-Teile der Foto-Erfassung: FileProvider-Uri für die Kamera-Aufnahme (cache/capture/, keine CAMERA-Berechtigung),
// Lesen und Verkleinern des Bildes (ImagePreparer) auf Dispatchers.IO, die Vorschau-Bitmap und die Factory des PhotoViewModel mit den Abhängigkeiten aus IntakeDependencies.
// IntakeGraph ruft die Factory auf, PhotoEntryScreen nutzt Uri und Vorschau; das ViewModel selbst bleibt Android-frei.
package de.apps.kilocoach.intake.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.createSavedStateHandle
import de.apps.kilocoach.aiestimation.ImagePreparer
import de.apps.kilocoach.domain.intake.RepeatIntake
import de.apps.kilocoach.domain.meal.PortionFactors
import de.apps.kilocoach.domain.meal.ResolveComponents
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import de.apps.kilocoach.intake.dishes.SaveDish
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** FileProvider-Uri einer Temp-Datei; die Authority steht im Manifest von feature-intake (`${applicationId}.capture`). */
internal fun captureUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.capture", file)

/** Liest das Bild hinter [uri] (Kamera-Datei oder Galerie) und verkleinert es für die Schätzung; wirft bei unlesbaren Daten. */
internal suspend fun readPreparedImage(context: Context, uri: String): ByteArray = withContext(Dispatchers.IO) {
    val raw = context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() } ?: throw IOException("Foto nicht lesbar")
    ImagePreparer.prepare(raw)
}

/** Vorschau-Bitmap (die verkleinerte, gedrehte Fassung, die auch gesendet wird) mit `inSampleSize`; `null` bei Fehlern. */
internal suspend fun loadPreviewBitmap(context: Context, uri: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bytes = readPreparedImage(context, uri)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 2 })
    }.getOrNull()
}

/** Factory des [PhotoViewModel]; [dateIso] ist der Kontext-Tag, `null` = heute; [entryId] = Bearbeiten-Modus (26c); [dishMode]/[dishId]/[dishName] = Gericht-Seite (36b); [manualMode] = manueller Eintrag mit Zutaten (D-105); [copyOf] = Nachschlag-Modus (D-113). */
internal fun photoViewModelFactory(deps: IntakeDependencies, appContext: Context, dateIso: String?,
    entryId: String? = null,
    dishMode: Boolean = false,
    dishId: String? = null,
    dishName: String = "",
    manualMode: Boolean = false,
    copyOf: String? = null,
): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            val resolver = ResolveComponents(deps.foodCatalog)
            PhotoViewModel(
                date = { dateIso?.let { runCatching { LogicalDate.parse(it) }.getOrNull() } ?: deps.observeCurrentLogicalDate().first() },
                estimator = deps.calorieEstimator,
                resolveComponents = { withContext(Dispatchers.IO) { resolver(it) } },
                addManualIntake = deps.addManualIntake,
                updatePhotoIntake = deps.updatePhotoIntake,
                intakeRepository = deps.intakeRepository,
                entryId = entryId,
                dishRepository = deps.dishRepository,
                dishMode = dishMode,
                dishId = dishId,
                dishName = dishName,
                manualMode = manualMode,
                copyOf = copyOf,
                repeatIntake = RepeatIntake(deps.intakeRepository, deps.clock),
                readFactors = {
                    val s = deps.settingsRepository.observe().first()
                    runCatching { PortionFactors.snapped(s.portionFactorSmall, s.portionFactorLarge) }.getOrDefault(PortionFactors())
                },
                providerName = { deps.activeProviderName() },
                onDevice = { deps.activeModelOnDevice() },
                readImage = { readPreparedImage(appContext, it) },
                tempStore = TempPhotoStore.forCacheDir(appContext.cacheDir),
                foodCatalog = deps.foodCatalog,
                saveDish = SaveDish(deps.dishRepository, deps.clock),
                saved = createSavedStateHandle(),
            )
        }
    }
