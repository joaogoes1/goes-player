package com.goesplayer.presentation.components

import org.junit.Assert.assertEquals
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
}
