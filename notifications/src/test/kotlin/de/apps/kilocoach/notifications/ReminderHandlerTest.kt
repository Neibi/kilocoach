// Diese Testdatei prüft ReminderHandler, EveningAlarmScheduler und NotificationBuilder unter Robolectric mit Fakes aus den testFixtures von core-domain.
// Testwerte: Uhr fest auf 2026-06-05 20:00 UTC (22:00 in Berlin), Starttag 2026-06-01.
// Sie deckt Aus/An, Uhrzeit, die Erinnerung ohne Statusprüfung (D-81), Text, Deep-Link-Ziele von Tippen und „Ergänzen“ und die Neuplanung ab.
package de.apps.kilocoach.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class ReminderHandlerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val berlin = ZoneId.of("Europe/Berlin")

    private inner class Env(reminder: Boolean = true, time: LocalTime = LocalTime.of(22, 0), now: String = "2026-06-05T20:00:00Z") :
        NotificationDependencies {
        override val clock: Clock = FixedClock(Instant.parse(now))
        override val zoneProvider: ZoneProvider = FixedZoneProvider(berlin)
        override val settingsRepository: SettingsRepository = FakeSettingsRepository(
            AppSettings(t0, start, null, 1.0, 0.75, 1.25, reminder, time),
            listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
        )
        val scheduler = EveningAlarmScheduler(context, clock, zoneProvider)
        val handler = ReminderHandler(this, scheduler, NotificationController(context))
    }

    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
    private val nextAlarm get() = shadowOf(context.getSystemService(AlarmManager::class.java)).nextScheduledAlarm

    @Test fun `Alarm zeigt Benachrichtigung und plant den naechsten Tag`() = runTest {
        Env().handler.onAlarm()
        assertEquals(1, notifications.size)
        // Genau 22:00 Berlin (20:00 UTC) ist nicht „nach jetzt“: der nächste Alarm ist morgen.
        assertEquals(Instant.parse("2026-06-06T20:00:00Z").toEpochMilli(), nextAlarm!!.triggerAtMs)
    }

    @Test fun `Erinnerung aus zeigt nichts und loescht den Alarm`() = runTest {
        val env = Env()
        env.scheduler.scheduleAt(Instant.parse("2026-06-06T20:00:00Z"))
        assertNotNull(nextAlarm)
        val off = Env(reminder = false)
        off.handler.onAlarm()
        assertTrue(notifications.isEmpty())
        assertNull(nextAlarm)
        off.handler.reschedule()
        assertNull(nextAlarm)
    }

    @Test fun `eingestellte Uhrzeit bestimmt den naechsten Alarm`() = runTest {
        Env(time = LocalTime.of(23, 30)).handler.reschedule()
        assertEquals(Instant.parse("2026-06-05T21:30:00Z").toEpochMilli(), nextAlarm!!.triggerAtMs)
    }

    @Test fun `Text und genau eine Aktion Ergaenzen`() = runTest {
        Env().handler.onAlarm()
        val n = notifications.single()
        assertEquals("Kilocoach", n.extras.getCharSequence("android.title").toString())
        assertEquals("Hast du heute alles eingetragen?", n.extras.getCharSequence("android.text").toString())
        assertEquals(1, n.actions.size)
        assertEquals("Ergänzen", n.actions.single().title.toString())
    }

    @Test fun `Tippen und Ergaenzen oeffnen den Tagescheck von heute`() = runTest {
        Env().handler.onAlarm()
        val n = notifications.single()
        val add = shadowOf(n.actions.single().actionIntent)
        assertTrue(add.isActivityIntent)
        assertEquals("kilocoach://daycheck/2026-06-05", add.savedIntent.dataString)
        assertEquals(Intent.ACTION_VIEW, add.savedIntent.action)
        assertEquals("kilocoach://daycheck/2026-06-05", shadowOf(n.contentIntent).savedIntent.dataString)
    }

    @Test fun `02 30 gehoert zum Vortag im Deep Link`() = runTest {
        Env(now = "2026-06-06T00:30:00Z").handler.onAlarm() // 02:30 in Berlin
        assertEquals("kilocoach://daycheck/2026-06-05", shadowOf(notifications.single().contentIntent).savedIntent.dataString)
    }
}
