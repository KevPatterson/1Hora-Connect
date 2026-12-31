package com.onehora.connect.battery

import android.content.Context

/**
 * Codificación local versionada de sesiones, sin dependencias de Android para poder
 * probarla en la JVM. Formato de líneas:
 *   1                         versión
 *   S|id|modo|inicio|integridad|confianza|fin|inicio%|fin%|nMuestras|nInterrupciones
 *   M|timestamp|porcentaje    una por muestra
 *   I|tipo|timestamp          una por interrupción
 * Los campos vacíos representan valores ausentes. Nunca se guardan direcciones Bluetooth.
 */
object BatterySessionCodec {
    private const val VERSION = "1"
    private const val MAX_SAMPLES = 5000
    private const val MAX_INTERRUPTIONS = 100
    private val ID_PATTERN = Regex("^[A-Za-z0-9_-]{1,64}$")

    fun encode(sessions: List<BatterySession>): String = buildString {
        append(VERSION).append('\n')
        sessions.forEach { session ->
            val id = session.id.takeIf { ID_PATTERN.matches(it) } ?: return@forEach
            append("S|").append(id)
                .append('|').append(session.mode.name)
                .append('|').append(session.startedAtMillis)
                .append('|').append(session.integrity.name)
                .append('|').append(session.confidence.name)
                .append('|').append(session.endedAtMillis?.toString().orEmpty())
                .append('|').append(session.startBatteryPercent?.toString().orEmpty())
                .append('|').append(session.endBatteryPercent?.toString().orEmpty())
                .append('|').append(session.samples.size)
                .append('|').append(session.interruptions.size)
                .append('\n')
            session.samples.forEach { sample ->
                append("M|").append(sample.timestampMillis).append('|').append(sample.percent).append('\n')
            }
            session.interruptions.forEach { interruption ->
                append("I|").append(interruption.kind.name).append('|').append(interruption.atMillis).append('\n')
            }
        }
    }

    fun decode(raw: String?): List<BatterySession> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { parse(raw) }.getOrDefault(emptyList())
    }

    private fun parse(raw: String): List<BatterySession> {
        val lines = raw.split('\n')
        if (lines.firstOrNull()?.trim() != VERSION) return emptyList()
        val sessions = mutableListOf<BatterySession>()
        var index = 1
        while (index < lines.size) {
            val header = lines[index].trim()
            index++
            if (!header.startsWith("S|")) continue
            val parsed = decodeHeader(header) ?: continue
            val samples = mutableListOf<BatterySample>()
            repeat(parsed.sampleCount) {
                if (index >= lines.size) return sessions.sortedBy { it.startedAtMillis }
                decodeSample(lines[index].trim())?.let(samples::add)
                index++
            }
            val interruptions = mutableListOf<SessionInterruption>()
            repeat(parsed.interruptionCount) {
                if (index >= lines.size) return sessions.sortedBy { it.startedAtMillis }
                decodeInterruption(lines[index].trim())?.let(interruptions::add)
                index++
            }
            sessions += parsed.toSession(
                samples = samples.sortedBy { it.timestampMillis },
                interruptions = interruptions
            )
        }
        return sessions.sortedBy { it.startedAtMillis }
    }

    private fun decodeHeader(line: String): ParsedHeader? {
        val fields = line.split('|')
        if (fields.size != 11) return null
        val id = fields[1].takeIf { ID_PATTERN.matches(it) } ?: return null
        val mode = enumOrNull<EarbudMode>(fields[2]) ?: return null
        val startedAt = fields[3].toLongOrNull()?.takeIf { it > 0L } ?: return null
        val integrity = enumOrNull<SessionIntegrity>(fields[4]) ?: return null
        val confidence = enumOrNull<Confidence>(fields[5]) ?: Confidence.INSUFFICIENT
        val endedAt = fields[6].toLongOrNull()?.takeIf { it >= startedAt }
        val startPercent = fields[7].toIntOrNull()?.takeIf { it in 0..100 }
        val endPercent = fields[8].toIntOrNull()?.takeIf { it in 0..100 }
        val sampleCount = fields[9].toIntOrNull()?.takeIf { it in 0..MAX_SAMPLES } ?: return null
        val interruptionCount = fields[10].toIntOrNull()
            ?.takeIf { it in 0..MAX_INTERRUPTIONS } ?: return null
        return ParsedHeader(
            id = id,
            mode = mode,
            startedAt = startedAt,
            integrity = integrity,
            confidence = confidence,
            endedAt = endedAt,
            startPercent = startPercent,
            endPercent = endPercent,
            sampleCount = sampleCount,
            interruptionCount = interruptionCount
        )
    }

    private fun decodeSample(line: String): BatterySample? {
        val parts = line.split('|')
        if (parts.size != 3 || parts[0] != "M") return null
        val timestamp = parts[1].toLongOrNull() ?: return null
        val percent = parts[2].toIntOrNull() ?: return null
        if (timestamp <= 0L || percent !in 0..100) return null
        return BatterySample(timestamp, percent)
    }

    private fun decodeInterruption(line: String): SessionInterruption? {
        val parts = line.split('|')
        if (parts.size != 3 || parts[0] != "I") return null
        val kind = enumOrNull<InterruptionKind>(parts[1]) ?: return null
        val at = parts[2].toLongOrNull() ?: return null
        if (at <= 0L) return null
        return SessionInterruption(kind, at)
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String): T? =
        enumValues<T>().firstOrNull { it.name == name }

    private data class ParsedHeader(
        val id: String,
        val mode: EarbudMode,
        val startedAt: Long,
        val integrity: SessionIntegrity,
        val confidence: Confidence,
        val endedAt: Long?,
        val startPercent: Int?,
        val endPercent: Int?,
        val sampleCount: Int,
        val interruptionCount: Int
    ) {
        fun toSession(
            samples: List<BatterySample>,
            interruptions: List<SessionInterruption>
        ): BatterySession = BatterySession(
            id = id,
            mode = mode,
            startedAtMillis = startedAt,
            endedAtMillis = endedAt,
            startBatteryPercent = startPercent,
            endBatteryPercent = endPercent,
            samples = samples,
            interruptions = interruptions,
            integrity = integrity,
            confidence = confidence
        )
    }
}

/** Persistencia privada de la app; los datos no salen del teléfono ni se incluyen en copias. */
class SharedPreferencesSessionPersistence(context: Context) : SessionPersistence {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): List<BatterySession> =
        BatterySessionCodec.decode(prefs.getString(KEY_SESSIONS, null))

    override fun save(sessions: List<BatterySession>) {
        prefs.edit().putString(KEY_SESSIONS, BatterySessionCodec.encode(sessions)).apply()
    }

    companion object {
        const val PREFS_NAME = "battery_sessions_v1"
        private const val KEY_SESSIONS = "sessions"
    }
}
