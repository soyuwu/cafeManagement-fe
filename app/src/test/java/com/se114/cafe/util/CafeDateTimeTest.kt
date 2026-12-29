package com.se114.cafe.util

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class CafeDateTimeTest {
    @Test
    fun formatsUtcTimestampInCafeTimezone() {
        assertEquals("22:00", CafeDateTime.clock("2026-12-29T15:00:00Z"))
        assertEquals("30/12/2026 · 00:00", CafeDateTime.fullDateTime("2026-12-29T17:00:00Z"))
    }

    @Test
    fun acceptsOffsetTimestampAndCalculatesElapsedTimeAsAnInstant() {
        val now = Instant.parse("2026-12-29T15:05:00Z")
        assertEquals("22:00", CafeDateTime.clock("2026-12-29T22:00:00+07:00"))
        assertEquals(5L, CafeDateTime.minutesSince("2026-12-29T15:00:00Z", now))
    }

    @Test
    fun todayUsesBusinessTimezoneAtUtcDayBoundary() {
        assertEquals(
            java.time.LocalDate.parse("2026-12-30"),
            CafeDateTime.today(Instant.parse("2026-12-29T17:00:00Z"))
        )
    }
}
