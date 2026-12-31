package com.onehora.connect.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun relativeAgeUsesSecondsForFreshReports() {
        assertEquals(
            "hace unos segundos",
            formatRelativeAge(100_000L, 159_000L)
        )
    }

    @Test
    fun relativeAgeUsesWholeMinutes() {
        assertEquals("hace 4 min", formatRelativeAge(100_000L, 340_000L))
    }

    @Test
    fun relativeAgeUsesWholeHours() {
        assertEquals("hace 3 h", formatRelativeAge(100_000L, 10_900_000L))
    }

    @Test
    fun relativeAgeUsesWholeDays() {
        assertEquals("hace 2 días", formatRelativeAge(100_000L, 172_900_000L))
    }

    @Test
    fun futureTimestampsAreTreatedAsFreshRatherThanNegativeAge() {
        assertEquals("hace unos segundos", formatRelativeAge(200_000L, 100_000L))
    }
}
