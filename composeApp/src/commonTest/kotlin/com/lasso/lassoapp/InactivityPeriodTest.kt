package com.lasso.lassoapp

import com.lasso.lassoapp.screens.clients.inactive.*
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class InactivityPeriodTest {
    @Test fun monthsClampToMonthEndAndYearHandlesLeapDay() {
        val march = Instant.parse("2026-03-31T18:30:00Z")
        val month = inactivityRange(InactivityPeriod(1, InactivityUnit.Months), march, TimeZone.UTC)!!
        assertEquals(Instant.parse("2026-02-28T18:30:00Z").toEpochMilliseconds(), month.startEpoch)
        assertEquals(march.toEpochMilliseconds(), month.endEpoch)
        val year = inactivityRange(InactiveClientsFilter.Year.period!!,
            Instant.parse("2024-02-29T12:00:00Z"), TimeZone.UTC)!!
        assertEquals(Instant.parse("2023-02-28T12:00:00Z").toEpochMilliseconds(), year.startEpoch)
    }

    @Test fun weeksAndDaysPreserveLocalTimeAcrossDaylightSaving() {
        val now = Instant.parse("2026-03-10T16:00:00Z") // New York noon, after DST change.
        val range = inactivityRange(InactiveClientsFilter.Week.period!!, now, TimeZone.of("America/New_York"))!!
        assertEquals(Instant.parse("2026-03-03T17:00:00Z").toEpochMilliseconds(), range.startEpoch)
        val days = inactivityRange(InactivityPeriod(7, InactivityUnit.Days), now, TimeZone.of("America/New_York"))!!
        assertEquals(range, days)
    }

    @Test fun rejectsNonpositiveOverflowingAndPreEpochPeriods() {
        val now = Instant.parse("2026-12-05T18:00:00Z")
        for (amount in listOf(0, -1, Int.MAX_VALUE)) {
            for (unit in InactivityUnit.entries) {
                assertNull(inactivityRange(InactivityPeriod(amount, unit), now, TimeZone.UTC))
            }
        }
        assertNull(inactivityRange(InactivityPeriod(1000, InactivityUnit.Months), now, TimeZone.UTC))
    }
}
