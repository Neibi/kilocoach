// Diese Datei enthält die reine Startentscheidung: aus dem Ladezustand des Profils wird das Startziel
// (Laden, Onboarding oder Home). Die Eingabe liefert StartViewModel, die Ausgabe wertet KilocoachRoot aus.
// Ohne Profil landet der Nutzer nie im Home-Bereich; solange geladen wird, zeigt die App eine leere Fläche.
package de.apps.kilocoach

import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.ui.state.Loadable

/** Mögliches Startziel der App. */
enum class StartDestination { Loading, Onboarding, Home }

/** [Loadable.Loading] ergibt Loading, ohne Profil Onboarding, mit Profil Home. */
fun resolveStart(profile: Loadable<Profile?>): StartDestination = when (profile) {
    Loadable.Loading -> StartDestination.Loading
    is Loadable.Loaded -> if (profile.value == null) StartDestination.Onboarding else StartDestination.Home
}
