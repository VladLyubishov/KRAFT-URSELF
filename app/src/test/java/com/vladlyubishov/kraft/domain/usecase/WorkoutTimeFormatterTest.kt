package com.vladlyubishov.kraft.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutTimeFormatterTest {

    @Test
    fun `formats sub-hour durations as minutes and seconds`() {
        assertEquals("00:00", WorkoutTimeFormatter.format(0L))
        assertEquals("00:01", WorkoutTimeFormatter.format(1_000L))
        assertEquals("59:59", WorkoutTimeFormatter.format(3_599_000L))
    }

    @Test
    fun `formats hours without dropping leading components`() {
        assertEquals("1:00:00", WorkoutTimeFormatter.format(3_600_000L))
        assertEquals("1:02:03", WorkoutTimeFormatter.format(3_723_000L))
    }

    @Test
    fun `truncates partial seconds`() {
        assertEquals("00:05", WorkoutTimeFormatter.format(5_999L))
    }

    @Test
    fun `negative elapsed time is clamped to zero instead of rendering a negative timer`() {
        assertEquals("00:00", WorkoutTimeFormatter.format(-1_000L))
    }
}
