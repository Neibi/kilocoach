// Diese Datei definiert die typsicheren Navigationsrouten des Features profile als @Serializable-Objekte.
// Sie werden in ProfileGraph.kt registriert und von :app für Bottom-Bar und „Mehr“ angesteuert; es gibt
// keine String-Routen. Die Screens dahinter sind bis zur jeweiligen Fachaufgabe Platzhalter.
package de.apps.kilocoach.profile

import kotlinx.serialization.Serializable

/** Graph des Onboardings (läuft ohne Bottom-Bar). */
@Serializable
data object OnboardingGraphRoute

/** Onboarding-Screen. */
@Serializable
data object OnboardingRoute

/** Graph für Profil, Zielmarke und Einstellungen. */
@Serializable
data object ProfileGraphRoute

/** Profil bearbeiten. */
@Serializable
data object ProfileRoute

/** Zielmarke (Zielgewicht). */
@Serializable
data object TargetMarkRoute

/** Einstellungen. */
@Serializable
data object SettingsRoute
