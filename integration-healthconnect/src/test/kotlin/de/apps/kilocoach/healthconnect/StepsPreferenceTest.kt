package de.apps.kilocoach.healthconnect

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StepsPreferenceTest {
    @Test fun garminWinsAndFitIsNotRead() = runBlocking {
        val calls = mutableListOf<String>()
        val count = preferredStepCount { calls.add(it); 1250L }
        assertEquals(1250L, count)
        assertEquals(listOf(HealthConnectStepsSource.GARMIN_ORIGIN_PACKAGE), calls)
    }

    @Test fun garminZeroIsNotReplacedByFit() = runBlocking {
        val count = preferredStepCount { if (it == HealthConnectStepsSource.GARMIN_ORIGIN_PACKAGE) 0L else 500L }
        assertEquals(0L, count)
    }

    @Test fun fitIsFallbackOnlyWhenGarminHasNoData() = runBlocking {
        val count = preferredStepCount { if (it == HealthConnectStepsSource.STEPS_ORIGIN_PACKAGE) 500L else null }
        assertEquals(500L, count)
    }

    @Test fun noRecordsStayUnknown() = runBlocking {
        assertNull(preferredStepCount { null })
    }
}
