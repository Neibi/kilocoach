// Diese Datei enthält das Material-3-Theme der App. Wegen minSdk 31 gibt es immer dynamische Farben;
// hell oder dunkel richtet sich nach dem System; dazu kommen die StatusColors (StatusColors.kt) und die GaugeColors (GaugeColors.kt). MainActivity (:app) setzt es um den gesamten Inhalt.
package de.apps.kilocoach.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

/** Material-3-Theme mit dynamischen Farben (Android 12+, minSdk 31); dazu die festen [StatusColors] und [GaugeColors] über [LocalStatusColors] und [LocalGaugeColors]. */
@Composable
fun KilocoachTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colorScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    CompositionLocalProvider(
        LocalStatusColors provides if (dark) DarkStatusColors else LightStatusColors,
        LocalGaugeColors provides if (dark) DarkGaugeColors else LightGaugeColors,
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
