package com.onehora.connect.battery

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/**
 * Solo guarda observaciones de porcentaje y hora. No afirma tener acceso a la capacidad de la
 * celda, ciclos de carga, temperatura ni contadores de salud del fabricante.
 *
 * Las muestras se recogen mientras el monitor HFP está activo, en primer plano o mediante el
 * servicio opcional en primer plano. Las estimaciones se basan solo en datos observados.
 */
data class BatterySample(val timestampMillis: Long, val percent: Int)

data class AutonomyEstimate(
    val remainingMinutes: Int?,
    val drainPercentPerHour: Double?,
    val sampleCount: Int,
    val confidence: Confidence
)

enum class Confidence { INSUFFICIENT, LOW, MODERATE, GOOD }

data class EnduranceTrend(
    val baselineMinutes: Int?,
    val recentMinutes: Int?,
    val retainedPercent: Int?,
    val completedSessions: Int,
    val confidence: Confidence
)

object BatteryAutonomyCalculator {
    private const val MIN_INTERVAL_MS = 15 * 60 * 1000L
    private const val MAX_WINDOW_MS = 12 * 60 * 60 * 1000L

    /** Estima la descarga solo a partir de una caída real entre lecturas HFP con marca de tiempo. */
    fun estimate(samples: List<BatterySample>, nowMillis: Long): AutonomyEstimate {
        val recent = samples
            .filter { it.timestampMillis <= nowMillis && nowMillis - it.timestampMillis <= MAX_WINDOW_MS }
            .sortedBy { it.timestampMillis }
            .distinctBy { it.timestampMillis to it.percent }

        if (recent.size < 2) return AutonomyEstimate(null, null, recent.size, Confidence.INSUFFICIENT)

        // Un ascenso del porcentaje indica carga o una nueva sesión de carga. Nunca se calcula
        // una pendiente de descarga cruzando ese límite; se usan solo las observaciones posteriores al último ascenso.
        val lastChargeIndex = (1 until recent.size)
            .lastOrNull { recent[it].percent > recent[it - 1].percent }
        val discharge = if (lastChargeIndex != null) recent.drop(lastChargeIndex) else recent
        if (discharge.size < 2) {
            return AutonomyEstimate(null, null, discharge.size, Confidence.INSUFFICIENT)
        }

        val first = discharge.first()
        val last = discharge.last()
        val elapsed = last.timestampMillis - first.timestampMillis
        val drop = first.percent - last.percent
        if (elapsed < MIN_INTERVAL_MS || drop <= 0 || last.percent <= 0) {
            return AutonomyEstimate(null, null, recent.size, Confidence.INSUFFICIENT)
        }

        val hours = elapsed / 3_600_000.0
        val drainPerHour = drop / hours
        if (!drainPerHour.isFinite() || drainPerHour <= 0.0) {
            return AutonomyEstimate(null, null, recent.size, Confidence.INSUFFICIENT)
        }

        val remaining = (last.percent / drainPerHour * 60.0).toInt().coerceAtLeast(0)
        val confidence = when {
            recent.size >= 6 && elapsed >= 2 * 60 * 60 * 1000L -> Confidence.GOOD
            recent.size >= 4 && elapsed >= 60 * 60 * 1000L -> Confidence.MODERATE
            else -> Confidence.LOW
        }
        return AutonomyEstimate(remaining, drainPerHour, discharge.size, confidence)
    }

    /**
     * Compara sesiones completas observadas por el usuario. Es una tendencia de autonomía,
     * no un estado de salud electroquímico (SOH). Las sesiones deben ser comparables en uso.
     *
     * [completedRuntimeMinutes] debe venir ordenada cronológicamente de la más antigua a la
     * más reciente: la línea base se toma de las primeras sesiones y el estado reciente de
     * las últimas.
     */
    fun enduranceTrend(completedRuntimeMinutes: List<Int>): EnduranceTrend {
        val valid = completedRuntimeMinutes.filter { it > 0 }
        if (valid.size < 3) return EnduranceTrend(null, null, null, valid.size, Confidence.INSUFFICIENT)

        val groupSize = max(1, valid.size / 3)
        val baseline = valid.take(groupSize).average().toInt()
        val recent = valid.takeLast(groupSize).average().toInt()
        if (baseline <= 0) return EnduranceTrend(null, null, null, valid.size, Confidence.INSUFFICIENT)
        val retained = (recent * 100.0 / baseline).toInt().coerceIn(0, 200)
        val confidence = if (valid.size >= 8) Confidence.MODERATE else Confidence.LOW
        return EnduranceTrend(baseline, recent, retained, valid.size, confidence)
    }

    /**
     * Tendencia de autonomía para un modo de uso concreto. Solo usa sesiones completas,
     * del mismo modo y ordenadas por fecha de inicio. La duración se normaliza linealmente
     * a 100 puntos de batería porque el indicador HFP tiene pasos de 10 puntos.
     */
    fun sessionEnduranceTrend(sessions: List<BatterySession>, mode: EarbudMode): EnduranceTrend {
        val runtimes = sessions
            .asSequence()
            .filter { it.mode == mode && it.isUsableForTrend }
            .sortedBy { it.startedAtMillis }
            .mapNotNull { it.estimatedFullRuntimeMinutes }
            .toList()
        return enduranceTrend(runtimes)
    }
}

/** Persistencia local ligera; sin sincronización en la nube y sin identificadores Bluetooth. */
class BatteryAutonomyTracker(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("battery_autonomy_v1", Context.MODE_PRIVATE)

    @Synchronized
    fun record(percent: Int, timestampMillis: Long) {
        if (percent !in 0..100) return
        val samples = readSamples().toMutableList()
        val last = samples.lastOrNull()
        if (last != null && timestampMillis <= last.timestampMillis) return
        if (last != null && kotlin.math.abs(last.percent - percent) < 1) return
        samples += BatterySample(timestampMillis, percent)
        val cutoff = timestampMillis - 30L * 24 * 60 * 60 * 1000
        val retained = samples.filter { it.timestampMillis >= cutoff }.takeLast(500)
        val json = JSONArray()
        retained.forEach { sample ->
            json.put(JSONObject().put("t", sample.timestampMillis).put("p", sample.percent))
        }
        prefs.edit().putString(KEY_SAMPLES, json.toString()).apply()
    }

    /**
     * Rompe la ventana de estimación cuando se pierde la conexión. El historial de sesiones
     * permanece intacto, pero no calculamos una tasa de descarga atravesando horas sin HFP.
     */
    /**
     * Starts a fresh live-estimation window without deleting prior local observations. Older
     * samples remain available for future history features but cannot influence the new slope.
     */
    @Synchronized
    fun startNewObservationWindow(timestampMillis: Long) {
        prefs.edit().putLong(KEY_ESTIMATE_WINDOW_START, timestampMillis).apply()
    }

    @Synchronized
    fun estimate(nowMillis: Long): AutonomyEstimate =
        BatteryAutonomyCalculator.estimate(
            readSamples().filter { it.timestampMillis >= observationWindowStart() },
            nowMillis
        )

    @Synchronized
    fun sampleCount(): Int =
        readSamples().count { it.timestampMillis >= observationWindowStart() }

    private fun observationWindowStart(): Long =
        prefs.getLong(KEY_ESTIMATE_WINDOW_START, Long.MIN_VALUE)

    private fun readSamples(): List<BatterySample> {
        val raw = prefs.getString(KEY_SAMPLES, null) ?: return emptyList()
        return runCatching {
            val json = JSONArray(raw)
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.getJSONObject(index)
                    add(BatterySample(item.getLong("t"), item.getInt("p")))
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_SAMPLES = "samples"
        private const val KEY_ESTIMATE_WINDOW_START = "estimate_window_start"
    }
}
