// Diese Datei ist die einzige Activity der App (Single-Activity, edge-to-edge). Sie holt den AppContainer
// aus KilocoachApp und zeigt KilocoachRoot im KilocoachTheme (core-ui). Das Android-System startet sie
// über das Manifest (launchMode singleTop, damit der Deep Link der Benachrichtigung die laufende Instanz nutzt); Drehen wird nicht selbst
// behandelt (rememberNavController und ViewModel halten den Zustand). onResume liest den Benachrichtigungsstatus neu; bei jedem Start der Activity werden die Schritte aus Health Connect synchronisiert (Aufgabe 29).
package de.apps.kilocoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.apps.kilocoach.ui.theme.KilocoachTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        // Der Nutzer kann Benachrichtigungen in den Systemeinstellungen ändern: Hinweis im Dashboard aktuell halten.
        (application as KilocoachApp).container.refreshNotificationsEnabled()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KilocoachApp).container
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { container.syncStepsNow(); container.syncGarminNow() }
        }
        setContent {
            KilocoachTheme {
                KilocoachRoot(container)
            }
        }
    }
}
