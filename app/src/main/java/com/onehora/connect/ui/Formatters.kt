package com.onehora.connect.ui

import com.onehora.connect.battery.Confidence
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.InterruptionKind
import com.onehora.connect.battery.SessionIntegrity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatMinutes(totalMinutes: Int?): String {
    if (totalMinutes == null) return "—"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} h ${minutes} min" else "${minutes} min"
}

internal fun formatDurationMillis(durationMillis: Long?): String {
    if (durationMillis == null) return "—"
    val totalMinutes = (durationMillis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} h ${minutes} min" else "${minutes} min"
}

internal fun formatClock(timestampMillis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestampMillis))

internal fun formatDateTime(timestampMillis: Long): String =
    SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()).format(Date(timestampMillis))

internal fun formatBandHz(centerHz: Int): String =
    if (centerHz >= 1000) {
        val khz = centerHz / 1000.0
        if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else String.format(Locale.getDefault(), "%.1f kHz", khz)
    } else {
        "$centerHz Hz"
    }

internal fun modeLabel(mode: EarbudMode): String = when (mode) {
    EarbudMode.LEFT -> "Izquierdo"
    EarbudMode.RIGHT -> "Derecho"
    EarbudMode.BOTH -> "Ambos"
}

internal fun integrityLabel(integrity: SessionIntegrity): String = when (integrity) {
    SessionIntegrity.ACTIVE -> "Activa"
    SessionIntegrity.COMPLETE -> "Completa"
    SessionIntegrity.INCOMPLETE -> "Incompleta"
    SessionIntegrity.INTERRUPTED -> "Interrumpida"
}

internal fun confidenceLabel(confidence: Confidence): String = when (confidence) {
    Confidence.INSUFFICIENT -> "Insuficiente"
    Confidence.LOW -> "Baja"
    Confidence.MODERATE -> "Moderada"
    Confidence.GOOD -> "Alta"
}

internal fun interruptionLabel(kind: InterruptionKind): String = when (kind) {
    InterruptionKind.MONITORING_PAUSED -> "App en segundo plano sin servicio"
    InterruptionKind.SERVICE_STOPPED -> "Servicio detenido"
    InterruptionKind.DEVICE_DISCONNECTED -> "Auriculares desconectados"
    InterruptionKind.CHARGING_DETECTED -> "Carga detectada"
    InterruptionKind.PROCESS_RESTART -> "Reinicio del proceso"
}

internal fun formatRelativeAge(timestampMillis: Long, nowMillis: Long): String {
    val elapsed = (nowMillis - timestampMillis).coerceAtLeast(0L)
    return when {
        elapsed < 60_000L -> "hace unos segundos"
        elapsed < 60L * 60L * 1000L -> "hace ${elapsed / 60_000L} min"
        elapsed < 24L * 60L * 60L * 1000L -> "hace ${elapsed / (60L * 60L * 1000L)} h"
        else -> "hace ${elapsed / (24L * 60L * 60L * 1000L)} días"
    }
}
