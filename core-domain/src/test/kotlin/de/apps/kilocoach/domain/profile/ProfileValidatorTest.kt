// Diese Testdatei prüft ProfileValidator und ProfileLimits mit der Grenzwerttabelle aus Aufgabe 09.
// Heute ist der 2026-06-01; geprüft werden Größe, Gewicht, Geburtsjahr (Alter 14 bis 100), Pflichtfelder und Ganzzahligkeit.
// Sie sichert Akzeptanzkriterium 7 (Grenzen als Konstanten, getestet).
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileValidatorTest {
    private val today = LogicalDate.parse("2026-06-01")

    private fun errors(
        height: Double? = 180.0,
        year: Double? = 1986.0,
        sex: Sex? = Sex.MALE,
        weight: Double? = 80.0,
    ) = ProfileValidator.validate(height, year, sex, weight, today)

    @Test fun `gueltige Angaben ergeben keine Fehler`() = assertTrue(errors().isEmpty())

    @Test fun `Groesse Grenzen`() {
        assertEquals(ProfileError.OUT_OF_RANGE, errors(height = 119.0)[ProfileField.HEIGHT])
        assertEquals(null, errors(height = 120.0)[ProfileField.HEIGHT])
        assertEquals(null, errors(height = 230.0)[ProfileField.HEIGHT])
        assertEquals(ProfileError.OUT_OF_RANGE, errors(height = 231.0)[ProfileField.HEIGHT])
    }

    @Test fun `Gewicht Grenzen`() {
        assertEquals(ProfileError.OUT_OF_RANGE, errors(weight = 29.9)[ProfileField.WEIGHT])
        assertEquals(null, errors(weight = 30.0)[ProfileField.WEIGHT])
        assertEquals(null, errors(weight = 300.0)[ProfileField.WEIGHT])
        assertEquals(ProfileError.OUT_OF_RANGE, errors(weight = 300.1)[ProfileField.WEIGHT])
    }

    @Test fun `Geburtsjahr Grenzen bei heute 2026`() {
        assertEquals(null, errors(year = 2012.0)[ProfileField.BIRTH_YEAR])
        assertEquals(ProfileError.OUT_OF_RANGE, errors(year = 2013.0)[ProfileField.BIRTH_YEAR])
        assertEquals(null, errors(year = 1926.0)[ProfileField.BIRTH_YEAR])
        assertEquals(ProfileError.OUT_OF_RANGE, errors(year = 1925.0)[ProfileField.BIRTH_YEAR])
    }

    @Test fun `Geburtsjahr Bereich folgt ProfileLimits`() =
        assertEquals(1926..2012, ProfileLimits.birthYearRange(2026))

    @Test fun `fehlende Felder sind Pflichtfehler`() {
        val e = errors(height = null, year = null, sex = null, weight = null)
        assertEquals(ProfileError.REQUIRED, e[ProfileField.HEIGHT])
        assertEquals(ProfileError.REQUIRED, e[ProfileField.BIRTH_YEAR])
        assertEquals(ProfileError.REQUIRED, e[ProfileField.SEX])
        assertEquals(ProfileError.REQUIRED, e[ProfileField.WEIGHT])
    }

    @Test fun `Groesse und Geburtsjahr muessen ganzzahlig sein`() {
        assertEquals(ProfileError.INVALID, errors(height = 180.5)[ProfileField.HEIGHT])
        assertEquals(ProfileError.INVALID, errors(year = 1986.5)[ProfileField.BIRTH_YEAR])
    }

    @Test fun `nicht endliches Gewicht ist ungueltig`() =
        assertEquals(ProfileError.INVALID, errors(weight = Double.NaN)[ProfileField.WEIGHT])

    @Test fun `Alter richtet sich nach dem logischen Tag`() {
        val newYear = LogicalDate.parse("2027-01-01")
        assertEquals(null, ProfileValidator.validate(ProfileInput(180, 2012, Sex.MALE, 80.0), newYear)[ProfileField.BIRTH_YEAR])
        assertEquals(
            ProfileError.OUT_OF_RANGE,
            ProfileValidator.validate(ProfileInput(180, 1926, Sex.MALE, 80.0), newYear)[ProfileField.BIRTH_YEAR],
        )
    }
}
