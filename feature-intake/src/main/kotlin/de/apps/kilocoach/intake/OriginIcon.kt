// Diese Datei bildet die Herkunft eines Eintrags oder Gerichts (D-113) auf ein kleines Symbol ab: Kamera, Barcode, Zettel oder Glas, je 20 dp mit Beschreibung.
// Die Zuordnung (Quelle bzw. DishOrigin zu OriginIconKind) ist reine Logik und wird vom IntakeViewModel-Zustand und den Tests genutzt; gezeichnet wird in IntakeScreen und dishes/DishList.
// Die Drawables ic_photo_camera, ic_barcode, ic_note und ic_drink liegen in res/drawable.
package de.apps.kilocoach.intake

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource

/** Welches Herkunftssymbol gezeigt wird. */
enum class OriginIconKind { CAMERA, BARCODE, NOTE, DRINK }

fun DishOrigin.toOriginIcon(): OriginIconKind = when (this) {
    DishOrigin.PHOTO -> OriginIconKind.CAMERA
    DishOrigin.BARCODE -> OriginIconKind.BARCODE
    DishOrigin.MANUAL -> OriginIconKind.NOTE
}

/** Symbol eines Eintrags: DISH nach der Herkunft des Gerichts aus [dishOrigins] (Gericht gelöscht: Zettel), sonst nach der Quelle. */
fun IntakeEntry.originIcon(dishOrigins: Map<String, DishOrigin>): OriginIconKind = when (source) {
    IntakeSource.PHOTO_AI -> OriginIconKind.CAMERA
    IntakeSource.BARCODE -> OriginIconKind.BARCODE
    IntakeSource.DRINK -> OriginIconKind.DRINK
    IntakeSource.DISH -> (dishId?.let(dishOrigins::get) ?: DishOrigin.MANUAL).toOriginIcon()
    IntakeSource.MANUAL -> OriginIconKind.NOTE
}

@Composable
fun OriginIcon(kind: OriginIconKind, modifier: Modifier = Modifier) {
    val (drawable, description) = when (kind) {
        OriginIconKind.CAMERA -> R.drawable.ic_photo_camera to R.string.intake_photo_entry_cd
        OriginIconKind.BARCODE -> R.drawable.ic_barcode to R.string.intake_origin_barcode_cd
        OriginIconKind.NOTE -> R.drawable.ic_note to R.string.intake_origin_note_cd
        OriginIconKind.DRINK -> R.drawable.ic_drink to R.string.intake_origin_drink_cd
    }
    Icon(painterResource(drawable), contentDescription = stringResource(description), modifier = modifier.size(20.dp))
}
