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

    @Test
    fun headroomDisabledLeavesRequestedCurveUntouched() {
        val requested = listOf(300, 800, -100)
        assertEquals(requested, EqCurves.applyHeadroom(requested, -1500, 1500, false))
        assertEquals(0, EqCurves.headroomReductionMb(requested, false))
    }

    @Test
    fun headroomEnabledOffsetsCurveByItsLargestPositiveBoost() {
        val requested = listOf(300, 800, -100)
        assertEquals(800, EqCurves.headroomReductionMb(requested, true))
        assertEquals(
            listOf(-500, 0, -900),
            EqCurves.applyHeadroom(requested, -1500, 1500, true)
        )
    }

    @Test
    fun headroomDoesNotAddAttenuationToFlatOrCutOnlyCurves() {
        val flat = listOf(0, 0, 0)
        val cutOnly = listOf(-200, -500, -1000)
        assertEquals(0, EqCurves.headroomReductionMb(flat, true))
        assertEquals(flat, EqCurves.applyHeadroom(flat, -1500, 1500, true))
        assertEquals(0, EqCurves.headroomReductionMb(cutOnly, true))
        assertEquals(cutOnly, EqCurves.applyHeadroom(cutOnly, -1500, 1500, true))
    }

    @Test
    fun headroomRespectsHardwareMinimumAndMaximum() {
        val requested = listOf(1200, 800, -1400)
        val actual = EqCurves.applyHeadroom(requested, -1000, 1000, true)
        assertEquals(listOf(0, -400, -1000), actual)
        assertTrue(actual.all { it in -1000..1000 })
    }
}
