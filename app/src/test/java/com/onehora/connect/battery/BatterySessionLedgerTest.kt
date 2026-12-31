package com.onehora.connect.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySessionLedgerTest {
    private val minute = 60_000L
    private val hour = 60 * minute

    private class InMemoryPersistence(
        initial: List<BatterySession> = emptyList()
    ) : SessionPersistence {
        var saved: List<BatterySession> = initial
        var saveCount = 0
        override fun load(): List<BatterySession> = saved
        override fun save(sessions: List<BatterySession>) {
            saved = sessions
            saveCount++
        }
    }

    /** Simula el disco guardando el texto real que produce el códec de la app. */
    private class EncodedPersistence(var raw: String? = null) : SessionPersistence {
        override fun load(): List<BatterySession> = BatterySessionCodec.decode(raw)
        override fun save(sessions: List<BatterySession>) {
            raw = BatterySessionCodec.encode(sessions)
        }
    }

    private fun ledger(persistence: SessionPersistence = InMemoryPersistence()): SessionLedger {
        var nextId = 0
        return SessionLedger(persistence, idFactory = { "sesion-${++nextId}" })
    }

    private fun completeSession(
        id: String,
        mode: EarbudMode,
        startAt: Long,
        durationMinutes: Long,
        drop: Int
    ): BatterySession {
        val endedAt = startAt + durationMinutes * minute
        return BatterySession(
            id = id,
            mode = mode,
            startedAtMillis = startAt,
            endedAtMillis = endedAt,
            startBatteryPercent = 100,
            endBatteryPercent = 100 - drop,
            samples = listOf(
                BatterySample(startAt, 100),
                BatterySample(endedAt, 100 - drop)
            ),
            integrity = SessionIntegrity.COMPLETE,
            confidence = BatterySessionRules.confidenceFor(durationMinutes * minute, drop)
        )
    }

    @Test
    fun classifiesCompleteSessionAndEstimatesFullRuntime() {
        val persistence = InMemoryPersistence()
        val ledger = ledger(persistence)
        val started = ledger.startSession(EarbudMode.BOTH, 100, 0L)
        assertTrue(started is StartSessionResult.Started)

        ledger.recordReading(90, hour)
        ledger.recordReading(80, 2 * hour)
        ledger.recordReading(70, 3 * hour)
        val ended = ledger.endActiveSession(3 * hour)

        assertNotNull(ended)
        assertEquals(SessionIntegrity.COMPLETE, ended!!.integrity)
        assertEquals(Confidence.MODERATE, ended.confidence)
        assertEquals(30, ended.batteryDropPercent)
        assertEquals(3 * hour, ended.durationMillis)
        assertEquals(600, ended.estimatedFullRuntimeMinutes)
        assertTrue(ended.isUsableForTrend)
        assertEquals(1, persistence.saved.size)
    }

    @Test
    fun marksShortOrSmallDropSessionAsIncomplete() {
        val shortLedger = ledger()
        shortLedger.startSession(EarbudMode.LEFT, 100, 0L)
        shortLedger.recordReading(90, 10 * minute)
        val shortSession = shortLedger.endActiveSession(10 * minute)

        assertEquals(SessionIntegrity.INCOMPLETE, shortSession!!.integrity)
        assertEquals(Confidence.INSUFFICIENT, shortSession.confidence)
        assertFalse(shortSession.isUsableForTrend)
        assertNull(shortSession.estimatedFullRuntimeMinutes)

        val smallDropLedger = ledger()
        smallDropLedger.startSession(EarbudMode.RIGHT, 100, 0L)
        smallDropLedger.recordReading(90, 40 * minute)
        val smallDrop = smallDropLedger.endActiveSession(40 * minute)
        assertEquals(SessionIntegrity.INCOMPLETE, smallDrop!!.integrity)
    }

    @Test
    fun marksInterruptedSessionAndDoesNotDuplicateSameKind() {
        val ledger = ledger()
        ledger.startSession(EarbudMode.LEFT, 100, 0L)
        ledger.recordReading(80, 2 * hour)
        ledger.markInterruption(InterruptionKind.DEVICE_DISCONNECTED, hour)
        ledger.markInterruption(InterruptionKind.DEVICE_DISCONNECTED, hour + minute)
        val ended = ledger.endActiveSession(2 * hour)

        assertEquals(SessionIntegrity.INTERRUPTED, ended!!.integrity)
        assertEquals(Confidence.INSUFFICIENT, ended.confidence)
        assertEquals(1, ended.interruptions.size)
        assertEquals(InterruptionKind.DEVICE_DISCONNECTED, ended.interruptions.first().kind)
        assertFalse(ended.isUsableForTrend)
    }

    @Test
    fun risingBatteryMarksChargingInterruptionAndDuplicatePercentIsIgnored() {
        val ledger = ledger()
        ledger.startSession(EarbudMode.BOTH, 80, 0L)
        ledger.recordReading(70, hour)
        ledger.recordReading(70, hour + minute)
        ledger.recordReading(90, 2 * hour)
        val active = ledger.activeSession()!!

        assertEquals(3, active.samples.size)
        assertTrue(active.interruptions.any { it.kind == InterruptionKind.CHARGING_DETECTED })
        val ended = ledger.endActiveSession(3 * hour)
        assertEquals(SessionIntegrity.INTERRUPTED, ended!!.integrity)
    }

    @Test
    fun requiresExplicitModeAndBatteryReadingToStart() {
        val ledger = ledger()
        assertTrue(ledger.startSession(EarbudMode.LEFT, null, 0L) is StartSessionResult.BatteryUnavailable)
        assertTrue(ledger.startSession(EarbudMode.LEFT, 101, 0L) is StartSessionResult.BatteryUnavailable)

        val started = ledger.startSession(EarbudMode.RIGHT, 90, 0L)
        assertTrue(started is StartSessionResult.Started)
        assertEquals(EarbudMode.RIGHT, (started as StartSessionResult.Started).session.mode)
        assertTrue(ledger.startSession(EarbudMode.LEFT, 90, minute) is StartSessionResult.AlreadyActive)
    }

    @Test
    fun recoversOpenSessionAfterProcessRestartWithoutCountingUnobservedTime() {
        val persistence = EncodedPersistence()
        // El códec real rechaza timestamps 0; se usa una base tipo época Unix.
        val base = 1_700_000_000_000L
        val firstProcess = ledger(persistence)
        firstProcess.startSession(EarbudMode.BOTH, 100, base)
        firstProcess.recordReading(80, base + 2 * hour)

        val restartedProcess = ledger(persistence)
        val recovered = restartedProcess.recoverActiveSessions(base + 10 * hour)

        assertEquals(1, recovered.size)
        val session = recovered.first()
        assertEquals(SessionIntegrity.INTERRUPTED, session.integrity)
        assertEquals(Confidence.INSUFFICIENT, session.confidence)
        assertEquals(base + 2 * hour, session.endedAtMillis)
        assertTrue(session.interruptions.any { it.kind == InterruptionKind.PROCESS_RESTART })
        assertTrue(restartedProcess.activeSession() == null)
    }

    @Test
    fun persistsAndRestoresSessionsFromEncodedStorage() {
        val persistence = EncodedPersistence()
        val base = 1_700_000_000_000L
        val firstLedger = ledger(persistence)
        firstLedger.startSession(EarbudMode.BOTH, 100, base)
        firstLedger.recordReading(80, base + 2 * hour)
        val ended = firstLedger.endActiveSession(base + 2 * hour)
        assertNotNull(ended)
        assertNotNull(persistence.raw)

        val restoredLedger = ledger(persistence)
        val restored = restoredLedger.sessions.value.single()
        assertEquals(ended!!.id, restored.id)
        assertEquals(EarbudMode.BOTH, restored.mode)
        assertEquals(SessionIntegrity.COMPLETE, restored.integrity)
        // 2 h con 20 puntos de caída cumple el mínimo de sesión completa, pero la confianza es LOW.
        assertEquals(Confidence.LOW, restored.confidence)
        assertEquals(100, restored.startBatteryPercent)
        assertEquals(80, restored.endBatteryPercent)
        assertEquals(2, restored.samples.size)
        assertEquals(2 * hour, restored.durationMillis)
    }

    @Test
    fun trendUsesChronologicalOrderAndOnlyCompleteSessionsOfSameMode() {
        val base = 1_000_000L
        val validDurations = listOf(60L, 58L, 48L, 46L, 44L, 42L)
        val validSessions = validDurations.mapIndexed { index, duration ->
            completeSession(
                id = "valid-$index",
                mode = EarbudMode.BOTH,
                startAt = base + index * 100 * hour,
                durationMinutes = duration,
                drop = 20
            )
        }
        val otherMode = completeSession("left", EarbudMode.LEFT, base + 30 * hour, 60, 20)
        val incomplete = completeSession("incomplete", EarbudMode.BOTH, base + 40 * hour, 300, 20)
            .copy(integrity = SessionIntegrity.INCOMPLETE, confidence = Confidence.INSUFFICIENT)
        val shuffled = (validSessions + otherMode + incomplete).reversed()

        val trend = BatteryAutonomyCalculator.sessionEnduranceTrend(shuffled, EarbudMode.BOTH)

        assertEquals(295, trend.baselineMinutes)
        assertEquals(215, trend.recentMinutes)
        assertEquals(72, trend.retainedPercent)
        assertEquals(6, trend.completedSessions)
        assertEquals(Confidence.LOW, trend.confidence)
    }

    @Test
    fun sessionTrendRefusesFewerThanThreeComparableSessions() {
        val base = 1_000_000L
        val sessions = listOf(
            completeSession("a", EarbudMode.RIGHT, base, 60, 20),
            completeSession("b", EarbudMode.LEFT, base + 100 * hour, 60, 20)
        )
        val trend = BatteryAutonomyCalculator.sessionEnduranceTrend(sessions, EarbudMode.RIGHT)
        assertNull(trend.retainedPercent)
        assertEquals(1, trend.completedSessions)
        assertEquals(Confidence.INSUFFICIENT, trend.confidence)
    }

    @Test
    fun clearHistoryRemovesStoredSessionsWhenNoActiveSessionExists() {
        val persistence = EncodedPersistence()
        val base = 1_700_000_000_000L
        val first = ledger(persistence)
        first.startSession(EarbudMode.BOTH, 100, base)
        first.recordReading(80, base + 2 * hour)
        first.endActiveSession(base + 2 * hour)
        assertEquals(1, first.sessions.value.size)

        val cleared = first.clearHistory()
        assertTrue(cleared)
        assertTrue(first.sessions.value.isEmpty())

        val restored = ledger(persistence)
        assertTrue(restored.sessions.value.isEmpty())
    }

    @Test
    fun clearHistoryRefusesWhenThereIsAnActiveSession() {
        val persistence = EncodedPersistence()
        val base = 1_700_000_000_000L
        val current = ledger(persistence)
        current.startSession(EarbudMode.BOTH, 100, base)

        val cleared = current.clearHistory()

        assertFalse(cleared)
        assertEquals(1, current.sessions.value.size)
        assertNotNull(current.activeSession())
    }
}
