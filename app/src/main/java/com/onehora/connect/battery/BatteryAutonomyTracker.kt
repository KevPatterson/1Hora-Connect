package com.onehora.connect.battery

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/**
 * Stores only battery percentage/time observations. It does not claim access to cell capacity,
 * charge cycles, temperature, or manufacturer health counters.
 *
 * Samples are collected while the HFP monitor is active. The current app implementation pauses
 * monitoring when its activity stops, so estimates are explicitly based on observed foreground data.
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

    /** Estimates drain only from a real decrease between timestamped HFP readings. */
    fun estimate(samples: List<BatterySample>, nowMillis: Long): AutonomyEstimate {
        val recent = samples
            .filter { it.timestampMillis <= nowMillis && nowMillis - it.timestampMillis <= MAX_WINDOW_MS }
            .sortedBy { it.timestampMillis }
            .distinctBy { it.timestampMillis to it.percent }

        if (recent.size < 2) return AutonomyEstimate(null, null, recent.size, Confidence.INSUFFICIENT)

        // A rise in percentage indicates charging or a new charge session. Never calculate
        // a discharge slope across that boundary; use only observations after the latest rise.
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
     * Compares completed, user-observed full-to-low sessions. This is an endurance trend,
     * not electrochemical state-of-health (SOH). Sessions must be comparable in use conditions.
     */
    fun enduranceTrend(completedRuntimeMinutes: List<Int>): EnduranceTrend {
        val valid = completedRuntimeMinutes.filter { it > 0 }.sorted()
        if (valid.size < 3) return EnduranceTrend(null, null, null, valid.size, Confidence.INSUFFICIENT)

        val baseline = valid.takeLast(max(1, valid.size / 3)).average().toInt()
        val recent = valid.take(max(1, valid.size / 3)).average().toInt()
        if (baseline <= 0) return EnduranceTrend(null, null, null, valid.size, Confidence.INSUFFICIENT)
        val retained = (recent * 100.0 / baseline).toInt().coerceIn(0, 200)
        val confidence = if (valid.size >= 8) Confidence.MODERATE else Confidence.LOW
        return EnduranceTrend(baseline, recent, retained, valid.size, confidence)
    }
}

/** Lightweight local persistence; no cloud sync and no Bluetooth identifiers are stored. */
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

    @Synchronized
    fun estimate(nowMillis: Long): AutonomyEstimate =
        BatteryAutonomyCalculator.estimate(readSamples(), nowMillis)

    @Synchronized
    fun sampleCount(): Int = readSamples().size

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

    companion object { private const val KEY_SAMPLES = "samples" }
}
