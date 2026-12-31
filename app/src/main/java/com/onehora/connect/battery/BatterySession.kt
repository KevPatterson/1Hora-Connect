package com.onehora.connect.battery

/** Modo de uso declarado explícitamente por el usuario; HFP no informa el lado. */
enum class EarbudMode { LEFT, RIGHT, BOTH }

/** Motivos por los que una sesión deja de ser continua o comparable. */
enum class InterruptionKind {
    MONITORING_PAUSED,
    SERVICE_STOPPED,
    DEVICE_DISCONNECTED,
    CHARGING_DETECTED,
    PROCESS_RESTART
}

data class SessionInterruption(
    val kind: InterruptionKind,
    val atMillis: Long
)

enum class SessionIntegrity { ACTIVE, COMPLETE, INCOMPLETE, INTERRUPTED }

/**
 * Sesión de uso con modo explícito. Las muestras solo contienen porcentaje y tiempo;
 * nunca se guardan direcciones Bluetooth ni identificadores del dispositivo.
 */
data class BatterySession(
    val id: String,
    val mode: EarbudMode,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val startBatteryPercent: Int? = null,
    val endBatteryPercent: Int? = null,
    val samples: List<BatterySample> = emptyList(),
    val interruptions: List<SessionInterruption> = emptyList(),
    val integrity: SessionIntegrity = SessionIntegrity.ACTIVE,
    val confidence: Confidence = Confidence.INSUFFICIENT
) {
    val durationMillis: Long?
        get() = endedAtMillis?.let { (it - startedAtMillis).coerceAtLeast(0L) }

    val batteryDropPercent: Int?
        get() {
            val start = startBatteryPercent ?: return null
            val end = endBatteryPercent ?: return null
            return start - end
        }

    val latestPercent: Int?
        get() = samples.lastOrNull()?.percent ?: endBatteryPercent ?: startBatteryPercent

    /** Solo las sesiones completas, con caída real y confianza asignada sirven para tendencias. */
    val isUsableForTrend: Boolean
        get() = integrity == SessionIntegrity.COMPLETE &&
            confidence != Confidence.INSUFFICIENT &&
            (batteryDropPercent ?: 0) > 0

    /**
     * Duración lineal extrapolada a un ciclo completo de 100 puntos porcentuales.
     * Es una estimación de autonomía por sesión, no una medición de salud química (SOH).
     */
    val estimatedFullRuntimeMinutes: Int?
        get() {
            if (!isUsableForTrend) return null
            val duration = durationMillis ?: return null
            val drop = batteryDropPercent ?: return null
            if (drop <= 0 || duration <= 0) return null
            return (duration / 60_000.0 * 100.0 / drop).toInt().coerceAtLeast(1)
        }
}

object BatterySessionRules {
    const val MIN_COMPLETE_DROP_PERCENT = 20
    const val MIN_COMPLETE_DURATION_MS = 30L * 60L * 1000L
    const val MODERATE_DROP_PERCENT = 30
    const val MODERATE_DURATION_MS = 60L * 60L * 1000L
    const val GOOD_DROP_PERCENT = 50
    const val GOOD_DURATION_MS = 120L * 60L * 1000L

    /** Cierra una sesión y decide su integridad y confianza con reglas explícitas y testeables. */
    fun finalizeSession(
        session: BatterySession,
        nowMillis: Long,
        extraInterruption: InterruptionKind? = null
    ): BatterySession {
        val endedAt = maxOf(nowMillis, session.startedAtMillis)
        val interruptions = if (extraInterruption != null &&
            session.interruptions.none { it.kind == extraInterruption }
        ) {
            session.interruptions + SessionInterruption(extraInterruption, endedAt)
        } else {
            session.interruptions
        }
        val endBattery = session.samples.lastOrNull()?.percent ?: session.endBatteryPercent
        val drop = session.startBatteryPercent?.let { start -> endBattery?.let { start - it } }
        val duration = endedAt - session.startedAtMillis
        val integrity = when {
            interruptions.isNotEmpty() -> SessionIntegrity.INTERRUPTED
            drop != null && drop >= MIN_COMPLETE_DROP_PERCENT &&
                duration >= MIN_COMPLETE_DURATION_MS && session.samples.size >= 2 ->
                SessionIntegrity.COMPLETE
            else -> SessionIntegrity.INCOMPLETE
        }
        val confidence = if (integrity == SessionIntegrity.COMPLETE && drop != null) {
            confidenceFor(duration, drop)
        } else {
            Confidence.INSUFFICIENT
        }
        return session.copy(
            endedAtMillis = endedAt,
            endBatteryPercent = endBattery,
            interruptions = interruptions,
            integrity = integrity,
            confidence = confidence
        )
    }

    fun confidenceFor(durationMillis: Long, dropPercent: Int): Confidence = when {
        durationMillis >= GOOD_DURATION_MS && dropPercent >= GOOD_DROP_PERCENT -> Confidence.GOOD
        durationMillis >= MODERATE_DURATION_MS && dropPercent >= MODERATE_DROP_PERCENT -> Confidence.MODERATE
        else -> Confidence.LOW
    }

    /**
     * Si el proceso muere con una sesión abierta, solo se cuentan como duración las
     * observaciones realmente registradas y la sesión queda marcada como interrumpida.
     */
    fun recoverInterruptedSession(session: BatterySession, nowMillis: Long): BatterySession {
        if (session.integrity != SessionIntegrity.ACTIVE) return session
        val lastObservedAt = session.samples.lastOrNull()?.timestampMillis ?: session.startedAtMillis
        val interruption = SessionInterruption(InterruptionKind.PROCESS_RESTART, nowMillis)
        return finalizeSession(
            session.copy(interruptions = session.interruptions + interruption),
            nowMillis = lastObservedAt.coerceAtLeast(session.startedAtMillis)
        )
    }
}
