package com.onehora.connect.battery

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** Contrato mínimo de persistencia para poder probar el libro de sesiones sin Android. */
interface SessionPersistence {
    fun load(): List<BatterySession>
    fun save(sessions: List<BatterySession>)
}

sealed interface StartSessionResult {
    data class Started(val session: BatterySession) : StartSessionResult
    data object AlreadyActive : StartSessionResult
    data object BatteryUnavailable : StartSessionResult
}

/**
 * Libro de sesiones en memoria con persistencia síncrona y máquina de estados pequeña.
 * Todas las mutaciones son seguras entre hilos mediante un único monitor.
 */
class SessionLedger(
    private val persistence: SessionPersistence,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
    private val maxSessions: Int = DEFAULT_MAX_SESSIONS
) {
    private val lock = Any()
    private val _sessions = MutableStateFlow<List<BatterySession>>(emptyList())
    val sessions: StateFlow<List<BatterySession>> = _sessions.asStateFlow()

    init {
        val restored = runCatching { persistence.load() }
            .getOrDefault(emptyList())
            .sortedBy { it.startedAtMillis }
        _sessions.value = restored
    }

    fun activeSession(): BatterySession? =
        _sessions.value.firstOrNull { it.integrity == SessionIntegrity.ACTIVE }

    fun recoverActiveSessions(nowMillis: Long): List<BatterySession> = synchronized(lock) {
        val current = _sessions.value
        if (current.none { it.integrity == SessionIntegrity.ACTIVE }) return current
        val recovered = current.map { session ->
            if (session.integrity == SessionIntegrity.ACTIVE) {
                BatterySessionRules.recoverInterruptedSession(session, nowMillis)
            } else {
                session
            }
        }
        commit(recovered)
        recovered
    }

    fun startSession(
        mode: EarbudMode,
        startPercent: Int?,
        nowMillis: Long
    ): StartSessionResult = synchronized(lock) {
        if (activeSession() != null) return StartSessionResult.AlreadyActive
        if (startPercent == null || startPercent !in 0..100) return StartSessionResult.BatteryUnavailable
        val session = BatterySession(
            id = idFactory(),
            mode = mode,
            startedAtMillis = nowMillis,
            startBatteryPercent = startPercent,
            samples = listOf(BatterySample(nowMillis, startPercent)),
            integrity = SessionIntegrity.ACTIVE,
            confidence = Confidence.INSUFFICIENT
        )
        commit(_sessions.value + session)
        StartSessionResult.Started(session)
    }

    /** Registra un cambio real del indicador HFP. Un ascenso se marca como carga, no como descarga. */
    fun recordReading(percent: Int, timestampMillis: Long): BatterySession? = synchronized(lock) {
        if (percent !in 0..100) return null
        val active = activeSession() ?: return null
        val effectiveTimestamp = maxOf(timestampMillis, active.startedAtMillis)
        val last = active.samples.lastOrNull()
        if (last != null && last.percent == percent) return active
        var updated = active.copy(samples = active.samples + BatterySample(effectiveTimestamp, percent))
        if (last != null && percent > last.percent &&
            updated.interruptions.none { it.kind == InterruptionKind.CHARGING_DETECTED }
        ) {
            updated = updated.copy(
                interruptions = updated.interruptions + SessionInterruption(
                    InterruptionKind.CHARGING_DETECTED,
                    effectiveTimestamp
                )
            )
        }
        commit(_sessions.value.map { if (it.id == updated.id) updated else it })
        updated
    }

    /** Marca una interrupción una sola vez por tipo para no inflar el historial. */
    fun markInterruption(kind: InterruptionKind, nowMillis: Long): BatterySession? = synchronized(lock) {
        val active = activeSession() ?: return null
        if (active.interruptions.any { it.kind == kind }) return active
        val updated = active.copy(
            interruptions = active.interruptions + SessionInterruption(kind, nowMillis)
        )
        commit(_sessions.value.map { if (it.id == updated.id) updated else it })
        updated
    }

    fun endActiveSession(nowMillis: Long): BatterySession? = synchronized(lock) {
        val active = activeSession() ?: return null
        val ended = BatterySessionRules.finalizeSession(active, nowMillis)
        commit(_sessions.value.map { if (it.id == ended.id) ended else it })
        ended
    }

    fun clearHistory(): Boolean = synchronized(lock) {
        if (activeSession() != null) return false
        commit(emptyList())
        true
    }

    private fun commit(updated: List<BatterySession>) {
        val retained = updated
            .sortedBy { it.startedAtMillis }
            .let { if (it.size > maxSessions) it.takeLast(maxSessions) else it }
        runCatching { persistence.save(retained) }
        _sessions.value = retained
    }

    companion object {
        private const val DEFAULT_MAX_SESSIONS = 200
    }
}
