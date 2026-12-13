// Diese Datei definiert das biologische Geschlecht, das die Mifflin-St-Jeor-Formel für den Grundumsatz braucht.
// Der Wert kommt aus dem Profil (Onboarding, Aufgabe 09) und wird an EnergyCalculator.bmr übergeben.
// Genutzt wird er von EnergyCalculator sowie später von Profil und Tageszusammenfassung (04a/04b).
package de.apps.kilocoach.domain.energy

/** Geschlecht für den Grundumsatz [E1]: wählt die Konstante +5 bzw. −161 der Mifflin-St-Jeor-Formel. */
enum class Sex { MALE, FEMALE }
