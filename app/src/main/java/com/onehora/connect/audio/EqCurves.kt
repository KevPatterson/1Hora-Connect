package com.onehora.connect.audio

import kotlin.math.exp
import kotlin.math.ln

/**
 * Perfiles de ecualización local. MANUAL representa niveles elegidos por el usuario y
 * FLAT devuelve todos los valores a 0 mB. No escriben nada en el firmware de los auriculares.
 */
enum class EqProfile { FLAT, BASS, VOCAL, BRIGHT, MANUAL }

object EqCurves {
    const val MIN_CENTER_HZ = 60.0
    const val MAX_CENTER_HZ = 14000.0

    /**
     * Calcula la ganancia en milibeles para una frecuencia central y el rango soportado
     * por el efecto Android. El resultado siempre queda dentro de [minLevelMb, maxLevelMb].
     */
    fun levelMb(profile: EqProfile, centerHz: Int, minLevelMb: Int, maxLevelMb: Int): Int {
        val low = minOf(minLevelMb, maxLevelMb)
        val high = maxOf(minLevelMb, maxLevelMb)
        val raw = rawGainMb(profile, centerHz)
        return raw.coerceIn(low.toFloat(), high.toFloat()).toInt()
    }

    private fun rawGainMb(profile: EqProfile, centerHz: Int): Float {
        if (profile == EqProfile.FLAT || profile == EqProfile.MANUAL) return 0f
        val hz = centerHz.coerceAtLeast(1).toDouble()
        val span = ln(MAX_CENTER_HZ / MIN_CENTER_HZ)
        val position = (ln(hz / MIN_CENTER_HZ) / span).coerceIn(0.0, 1.0)
        return when (profile) {
            EqProfile.BASS -> (700.0 - 900.0 * position).toFloat()
            EqProfile.VOCAL -> {
                val distance = position - 0.55
                (650.0 * exp(-(distance * distance) / (2.0 * 0.22 * 0.22)) - 80.0).toFloat()
            }
            EqProfile.BRIGHT -> (-150.0 + 850.0 * position).toFloat()
            EqProfile.FLAT, EqProfile.MANUAL -> 0f
        }
    }
}
