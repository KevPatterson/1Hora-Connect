package com.onehora.connect.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySessionCodecTest {
    @Test
    fun roundTripsSessionWithSamplesAndInterruptions() {
        val session = BatterySession(
            id = "session-1",
            mode = EarbudMode.LEFT,
            startedAtMillis = 1_000L,
            endedAtMillis = 7_200_000L,
            startBatteryPercent = 90,
            endBatteryPercent = 60,
            samples = listOf(
                BatterySample(1_000L, 90),
                BatterySample(3_600_000L, 80),
                BatterySample(7_200_000L, 60)
            ),
            interruptions = listOf(
                SessionInterruption(InterruptionKind.CHARGING_DETECTED, 3_500_000L)
            ),
            integrity = SessionIntegrity.INTERRUPTED,
            confidence = Confidence.INSUFFICIENT
        )

        val decoded = BatterySessionCodec.decode(BatterySessionCodec.encode(listOf(session)))

        assertEquals(listOf(session), decoded)
    }

    @Test
    fun roundTripsActiveSessionWithOptionalFieldsAbsent() {
        val session = BatterySession(
            id = "session-2",
            mode = EarbudMode.BOTH,
            startedAtMillis = 5_000L,
            startBatteryPercent = 100,
            samples = listOf(BatterySample(5_000L, 100))
        )
        val decoded = BatterySessionCodec.decode(BatterySessionCodec.encode(listOf(session))).single()
        assertEquals(session, decoded)
        assertNull(decoded.endedAtMillis)
        assertNull(decoded.endBatteryPercent)
    }

    @Test
    fun returnsEmptyListForCorruptOrBlankStorage() {
        assertTrue(BatterySessionCodec.decode(null).isEmpty())
        assertTrue(BatterySessionCodec.decode("   ").isEmpty())
        assertTrue(BatterySessionCodec.decode("{not-json").isEmpty())
        assertTrue(BatterySessionCodec.decode("[{\"id\":\"x\",\"mode\":\"UNKNOWN\",\"startedAt\":1,\"integrity\":\"COMPLETE\"}]").isEmpty())
    }
}
