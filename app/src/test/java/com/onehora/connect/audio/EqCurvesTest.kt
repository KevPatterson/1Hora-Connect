package com.onehora.connect.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqCurvesTest {
    @Test
    fun flatProfileReturnsZeroWhenInsideDeviceRange() {
        assertEquals(0, EqCurves.levelMb(EqProfile.FLAT, 60, -1500, 1500))
        assertEquals(0, EqCurves.levelMb(EqProfile.FLAT, 1000, -1500, 1500))
        assertEquals(0, EqCurves.levelMb(EqProfile.FLAT, 14000, -1500, 1500))
    }

    @Test
    fun bassBoostsLowsAndCutsHighs() {
        val low = EqCurves.levelMb(EqProfile.BASS, 60, -1500, 1500)
        val high = EqCurves.levelMb(EqProfile.BASS, 14000, -1500, 1500)
        assertTrue(low > 500)
        assertTrue(high < 0)
    }

    @Test
    fun brightCutsLowsAndBoostsHighs() {
        val low = EqCurves.levelMb(EqProfile.BRIGHT, 60, -1500, 1500)
        val high = EqCurves.levelMb(EqProfile.BRIGHT, 14000, -1500, 1500)
        assertTrue(low < 0)
        assertTrue(high > 500)
    }

    @Test
    fun vocalPresencePeaksInTheMidrange() {
        val low = EqCurves.levelMb(EqProfile.VOCAL, 60, -1500, 1500)
        val mid = EqCurves.levelMb(EqProfile.VOCAL, 1000, -1500, 1500)
        val high = EqCurves.levelMb(EqProfile.VOCAL, 14000, -1500, 1500)
        assertTrue(mid > low)
        assertTrue(mid > high)
        assertTrue(mid > 300)
    }

    @Test
    fun resultNeverExceedsDeviceRange() {
        listOf(EqProfile.FLAT, EqProfile.BASS, EqProfile.VOCAL, EqProfile.BRIGHT).forEach { profile ->
            listOf(60, 230, 910, 3600, 14000).forEach { hz ->
                EqCurves.levelMb(profile, hz, -250, 300).let { level ->
                    assertTrue(level in -250..300)
                }
            }
        }
    }
}
