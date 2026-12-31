package com.onehora.connect.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.battery.AutonomyEstimate
import com.onehora.connect.battery.BatterySession
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.TrackingStatus
import com.onehora.connect.bluetooth.Aut212Status
import kotlinx.coroutines.delay

@Composable
internal fun SessionsPanel(
    activeSession: BatterySession?,
    selectedMode: EarbudMode,
    batteryPercent: Int?,
    onSelectMode: (EarbudMode) -> Unit,
    onStartSession: () -> Unit,
    onRequestEnd: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    PanelSurface(tint = palette.panelSoft) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                SectionEyebrow("SESIONES DE AUTONOMÍA")
                Text("Mide tu autonomía real", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(
                if (activeSession != null) "EN CURSO" else "LISTO",
                if (activeSession != null) palette.positive else palette.textSecondary
            )
        }
        if (activeSession != null) {
            ActiveSessionPanel(session = activeSession, onRequestEnd = onRequestEnd)
        } else {
            Text(
                "HFP no informa qué auricular se está midiendo. Elige el modo de uso para que solo compares sesiones equivalentes.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EarbudMode.values().forEach { mode ->
                    ModeChip(
                        label = modeLabel(mode),
                        selected = mode == selectedMode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
            PrimaryButton(
                label = "Iniciar sesión",
                onClick = onStartSession,
                enabled = batteryPercent != null
            )
            Text(
                if (batteryPercent != null) {
                    "Se guardan solo porcentaje, hora y modo. Una sesión cuenta para la tendencia si dura al menos 30 minutos, baja 20 puntos o más y no se interrumpe."
                } else {
                    "Necesitamos una lectura HFP actual para iniciar. Conecta los AUT212 y espera el primer informe de batería."
                },
                color = palette.textSecondary,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun RowScope.ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalOneHoraPalette.current
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panelRaised)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.line,
                shape = RoundedCornerShape(14.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) palette.accentStrong else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ActiveSessionPanel(session: BatterySession, onRequestEnd: () -> Unit) {
    val palette = LocalOneHoraPalette.current
    var now by remember(session.id) { mutableLongStateOf(session.startedAtMillis) }
    LaunchedEffect(session.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.panelRaised)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Modo ${modeLabel(session.mode)}",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                formatDurationMillis((now - session.startedAtMillis).coerceAtLeast(0L)),
                color = palette.cyan,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            )
        }
        Text(
            "Inicio ${formatDateTime(session.startedAtMillis)} · Última lectura ${session.latestPercent?.let { "$it%" } ?: "—"}",
            color = palette.textSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        Text(
            "${session.samples.size} lecturas registradas",
            color = palette.textTertiary,
            fontSize = 10.sp
        )
        val lastInterruption = session.interruptions.lastOrNull()
        if (lastInterruption != null) {
            Text(
                "Señal de interrupción: ${interruptionLabel(lastInterruption.kind)}. La sesión no contará para la tendencia.",
                color = palette.warning,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
        SecondaryButton(label = "Finalizar sesión", onClick = onRequestEnd)
    }
}

@Composable
internal fun AutonomyCard(estimate: AutonomyEstimate, isConnected: Boolean) {
    val palette = LocalOneHoraPalette.current
    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                SectionEyebrow("AUTONOMÍA INTELIGENTE")
                Text("Conoce cuánto te queda.", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(
                if (estimate.remainingMinutes != null) "ESTIMACIÓN" else "APRENDIENDO",
                if (estimate.remainingMinutes != null) palette.positive else palette.warning
            )
        }
        if (estimate.remainingMinutes != null) {
            Text(
                formatMinutes(estimate.remainingMinutes),
                color = palette.cyan,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.8).sp
            )
            Text(
                "Autonomía restante estimada · consumo observado %.1f puntos por hora".format(
                    java.util.Locale.getDefault(),
                    estimate.drainPercentPerHour ?: 0.0
                ),
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Text(
                "Confianza: ${confidenceLabel(estimate.confidence)} · ${estimate.sampleCount} lecturas",
                color = palette.textSecondary.copy(alpha = 0.9f),
                fontSize = 10.sp
            )
        } else {
            Text(
                if (isConnected) {
                    "Estamos recopilando lecturas reales de batería. La estimación aparecerá cuando haya una caída medible durante suficiente tiempo."
                } else {
                    "Conecta los AUT212 y utiliza el dispositivo con 1Hora Connect abierto, o activa el seguimiento, para empezar a construir tu historial."
                },
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
            Text(
                "${estimate.sampleCount} lecturas guardadas en este teléfono",
                color = palette.textSecondary.copy(alpha = 0.85f),
                fontSize = 10.sp
            )
        }
        Hairline()
        Text(
            "El cálculo usa cambios reales del indicador HFP. No es una cifra del fabricante y puede variar con volumen, códec, llamadas y condiciones de uso.",
            color = palette.textSecondary,
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
internal fun BackgroundTrackingCard(
    tracking: TrackingStatus,
    hasNotificationPermission: Boolean,
    onToggle: () -> Unit,
    onRequestNotification: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    var confirmStop by remember { mutableStateOf(false) }
    val active = tracking.running || tracking.desired
    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SectionEyebrow("SEGUIMIENTO CONTINUO")
                Text("Registrar batería en segundo plano", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    "Mantiene un servicio Android activo y una notificación visible para registrar lecturas HFP aunque cambies de aplicación. Puede aumentar el consumo del teléfono.",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(
                when {
                    tracking.running -> "ACTIVO"
                    tracking.desired -> "INICIANDO"
                    else -> "PAUSADO"
                },
                if (tracking.running) palette.positive else if (tracking.desired) palette.warning else palette.textSecondary
            )
        }
        PrimaryButton(
            label = if (active) "Detener seguimiento" else "Activar seguimiento",
            onClick = {
                if (active) confirmStop = true else onToggle()
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            Text(
                "Android 13 o superior exige permiso de notificaciones para mostrar la notificación del seguimiento. Sin ese permiso no se iniciará.",
                color = palette.warning,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
            SecondaryButton(label = "Permitir notificaciones", onClick = onRequestNotification)
        }
        Text(
            "Puedes detenerlo cuando quieras. El seguimiento requiere que Bluetooth permanezca activo y que Android permita el perfil HFP.",
            color = palette.textSecondary.copy(alpha = 0.9f),
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("¿Detener el seguimiento?", color = palette.textPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "El servicio y su notificación se detendrán. Si una sesión está en curso y la app queda en segundo plano, se marcará como interrumpida.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    onToggle()
                }) { Text("Detener", color = palette.warning, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
internal fun ConnectionCard(status: Aut212Status) {
    val palette = LocalOneHoraPalette.current
    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                SectionEyebrow("CONEXIÓN")
                Text("Estado del dispositivo", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    if (status.isConnected) "Perfil manos libres disponible" else "Conecta los AUT212 desde Bluetooth",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(
                if (status.isConnected) "ACTIVO" else "INACTIVO",
                if (status.isConnected) palette.positive else palette.textSecondary,
                glowing = status.isConnected
            )
        }
        Hairline()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniMetric("TRANSPORTE", "Bluetooth clásico")
            MiniMetric("PERFIL", "HFP")
            MiniMetric("DISPOSITIVO", "AUT212")
        }
    }
}
