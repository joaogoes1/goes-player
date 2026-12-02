package com.goesplayer.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DurationsTest {

    @Test
    fun underAnHour_showsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:09", formatDuration(9_000))
        assertEquals("3:42", formatDuration(222_000))
        assertEquals("59:59", formatDuration(3_599_000))
    }

    @Test
    fun fromAnHour_showsTheHours() {
        assertEquals("1:00:00", formatDuration(3_600_000))
        assertEquals("1:02:03", formatDuration(3_723_000))
        assertEquals("25:10:59", formatDuration(90_659_000))
    }

    @Test
    fun partialSeconds_areDropped() {
        assertEquals("0:00", formatDuration(999))
        assertEquals("3:42", formatDuration(222_999))
    }

    @Test
    fun negative_isZero() {
        assertEquals("0:00", formatDuration(-1))
    }

    @Test
    fun parts_splitHoursMinutesAndSeconds() {
        assertEquals(DurationParts(0, 3, 42), durationParts(222_000))
        assertEquals(DurationParts(25, 10, 59), durationParts(90_659_000))
    }

    @Test
    fun total_isRoundedToTheNearestMinute() {
        assertEquals(420_000L, roundTotalDuration(419_000))
        assertEquals(180_000L, roundTotalDuration(209_999))
        assertEquals(240_000L, roundTotalDuration(210_000))
        assertEquals(3_600_000L, roundTotalDuration(3_599_000))
        assertEquals(60_000L, roundTotalDuration(60_000))
    }

    @Test
    fun total_underAMinute_keepsTheSeconds() {
        assertEquals(59_999L, roundTotalDuration(59_999))
        assertEquals(1_000L, roundTotalDuration(1_000))
    }

    @Test
    fun total_underASecond_isUnknown() {
        assertNull(roundTotalDuration(999))
        assertNull(roundTotalDuration(0))
        assertNull(roundTotalDuration(-1))
    }
}
