package com.onehora.connect.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryAutonomyCalculatorTest {
    private val hour = 60L * 60L * 1000L

    @Test fun estimatesRemainingRuntimeFromObservedDrain() {
        val samples = listOf(
            BatterySample(0L, 90),
            BatterySample(hour, 70)
        )
        val estimate = BatteryAutonomyCalculator.estimate(samples, hour)
        assertEquals(210, estimate.remainingMinutes)
        assertEquals(20.0, estimate.drainPercentPerHour!!, 0.001)
        assertEquals(Confidence.LOW, estimate.confidence)
    }

    @Test fun refusesEstimateWithOnlyOneReading() {
        val result = BatteryAutonomyCalculator.estimate(listOf(BatterySample(0L, 90)), 0L)
        assertNull(result.remainingMinutes)
        assertEquals(Confidence.INSUFFICIENT, result.confidence)
    }

    @Test fun refusesEstimateWhenBatteryHasNotDropped() {
        val result = BatteryAutonomyCalculator.estimate(
            listOf(BatterySample(0L, 90), BatterySample(hour, 90)), hour
        )
        assertNull(result.remainingMinutes)
    }

    @Test fun refusesEstimateForTooShortObservationWindow() {
        val result = BatteryAutonomyCalculator.estimate(
            listOf(BatterySample(0L, 90), BatterySample(5L * 60L * 1000L, 80)),
            5L * 60L * 1000L
        )
        assertNull(result.remainingMinutes)
    }

    @Test fun doesNotEstimateAcrossAChargingTransition() {
        val result = BatteryAutonomyCalculator.estimate(
            listOf(
                BatterySample(0L, 40),
                BatterySample(hour, 30),
                BatterySample(2 * hour, 90),
                BatterySample(3 * hour, 80)
            ),
            3 * hour
        )
        assertEquals(480, result.remainingMinutes)
        assertEquals(10.0, result.drainPercentPerHour!!, 0.001)
    }

    @Test fun calculatesRelativeEnduranceTrendOnlyAfterThreeCompletedSessions() {
        val result = BatteryAutonomyCalculator.enduranceTrend(listOf(300, 290, 240, 230, 220, 210))
        assertEquals(295, result.baselineMinutes)
        assertEquals(215, result.recentMinutes)
        assertEquals(72, result.retainedPercent)
        assertEquals(6, result.completedSessions)
    }

    @Test fun doesNotCallOneOrTwoSessionsAHealthTrend() {
        val result = BatteryAutonomyCalculator.enduranceTrend(listOf(300, 280))
        assertNull(result.retainedPercent)
        assertEquals(Confidence.INSUFFICIENT, result.confidence)
    }

    @Test fun usesOldestSessionsAsBaselineAndNewestAsRecent() {
        val result = BatteryAutonomyCalculator.enduranceTrend(
            listOf(200, 210, 200, 100, 110, 90)
        )
        assertEquals(205, result.baselineMinutes)
        assertEquals(100, result.recentMinutes)
        assertEquals(48, result.retainedPercent)
        assertEquals(Confidence.LOW, result.confidence)
    }

    @Test fun requiresEightSessionsForModerateTrendConfidence() {
        val result = BatteryAutonomyCalculator.enduranceTrend(
            listOf(300, 300, 300, 300, 280, 280, 280, 280)
        )
        assertEquals(300, result.baselineMinutes)
        assertEquals(280, result.recentMinutes)
        assertEquals(Confidence.MODERATE, result.confidence)
    }
}
