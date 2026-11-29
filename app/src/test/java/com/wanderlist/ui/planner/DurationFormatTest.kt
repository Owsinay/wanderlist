package com.wanderlist.ui.planner

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {
    @Test
    fun `under a minute rounds up to one minute`() = assertEquals("1 min", formatDuration(12.0))

    @Test
    fun `minutes only`() = assertEquals("45 min", formatDuration(45 * 60.0))

    @Test
    fun `hours and padded minutes`() = assertEquals("1 h 05 min", formatDuration(65 * 60.0))

    @Test
    fun `full hours`() = assertEquals("3 h", formatDuration(3 * 3600.0))

    @Test
    fun `seconds are rounded to nearest minute`() = assertEquals("2 h 12 min", formatDuration(7920.5))
}
