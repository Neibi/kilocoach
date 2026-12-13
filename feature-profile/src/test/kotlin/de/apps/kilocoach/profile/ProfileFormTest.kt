// Diese Testdatei prüft die Auswertung des Formulars (ProfileFormUi): Dezimalkomma, „80,5kg“, Pflichtfelder, Bereichsfehler
// und die Sichtbarkeit von Fehlern erst nach Berührung. Sie sichert die Eingabe-Testfälle der Aufgabe 09 und Akzeptanzkriterium 2
// auf Ebene der Logik hinter den Screens.
package de.apps.kilocoach.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.profile.ProfileError
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.profile.ProfileInput
import de.apps.kilocoach.domain.time.LogicalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileFormTest {
    private val today = LogicalDate.parse("2026-06-01")
    private val valid = ProfileFormState("180", "1986", Sex.MALE, "80,5")

    private fun ui(form: ProfileFormState, touched: Set<ProfileField> = emptySet()) =
        ProfileFormUi.evaluate(form, touched, today)

    @Test fun `gueltiges Formular mit Dezimalkomma`() {
        val ui = ui(valid)
        assertEquals(ProfileInput(180, 1986, Sex.MALE, 80.5), ui.input)
        assertTrue(ui.canSubmit)
    }

    @Test fun `Gewicht mit Punkt wird akzeptiert`() = assertEquals(80.5, ui(valid.copy(weightText = "80.5")).input?.weightKg)

    @Test fun `80,5kg ist ein Formatfehler`() {
        val ui = ui(valid.copy(weightText = "80,5kg"))
        assertEquals(ProfileError.INVALID, ui.errors[ProfileField.WEIGHT])
        assertFalse(ui.canSubmit)
    }

    @Test fun `leeres Feld ist Pflichtfeld-Fehler`() {
        val ui = ui(valid.copy(weightText = ""))
        assertEquals(ProfileError.REQUIRED, ui.errors[ProfileField.WEIGHT])
        assertFalse(ui.canSubmit)
    }

    @Test fun `Groesse 250 blockiert und ist Bereichsfehler`() {
        val ui = ui(valid.copy(heightText = "250"))
        assertEquals(ProfileError.OUT_OF_RANGE, ui.errors[ProfileField.HEIGHT])
        assertFalse(ui.canSubmit)
    }

    @Test fun `Groesse mit Nachkommastelle ist ungueltig`() =
        assertEquals(ProfileError.INVALID, ui(valid.copy(heightText = "180,5")).errors[ProfileField.HEIGHT])

    @Test fun `ohne Geschlecht nicht abschickbar`() {
        val ui = ui(valid.copy(sex = null))
        assertEquals(ProfileError.REQUIRED, ui.errors[ProfileField.SEX])
        assertFalse(ui.canSubmit)
    }

    @Test fun `leeres Formular zeigt keine Fehler bis zur Beruehrung`() {
        val empty = ProfileFormUi.empty(today)
        assertFalse(empty.canSubmit)
        assertNull(empty.visibleError(ProfileField.HEIGHT))
        val edited = empty.edit(ProfileField.HEIGHT, today) { it.copy(heightText = "") }
        assertEquals(ProfileError.REQUIRED, edited.visibleError(ProfileField.HEIGHT))
        assertNull(edited.visibleError(ProfileField.WEIGHT))
    }

    @Test fun `Geburtsjahr-Bereich fuer den Fehlertext`() = assertEquals(1926..2012, ui(valid).birthYearRange)

    @Test fun `Formatierung`() {
        assertEquals("79,0 kg", formatKg(79.0))
        assertEquals("24,4", formatOneDecimal(24.383))
        assertEquals("24,7", formatOneDecimal(24.69))
        assertEquals("01.06.2026", formatDate(today))
    }
}
