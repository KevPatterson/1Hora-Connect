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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.battery.TrackingStatus
import com.onehora.connect.bluetooth.Aut212Status

@Composable
internal fun SystemScreen(
    status: Aut212Status,
    tracking: TrackingStatus,
    sessionsCount: Int,
    hasNotificationPermission: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRequestNotification: () -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionEyebrow("SISTEMA")
            Text(
                "Estado del\nsistema.",
                color = palette.textPrimary,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text(
                "Diagnóstico transparente de la conexión, la apariencia y las funciones verificadas.",
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        PanelSurface {
            SectionEyebrow("APARIENCIA")
            Text("Tema de la interfaz", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.values().forEach { mode ->
                    ThemeChip(
                        label = themeLabel(mode),
                        selected = mode == themeMode,
                        onClick = { onThemeModeChange(mode) }
                    )
                }
            }
            Text(
                "Automático sigue el tema claro u oscuro del sistema. La preferencia se guarda en este teléfono.",
                color = palette.textSecondary,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }

        PanelSurface {
            SectionEyebrow("ESTADO ACTUAL")
            DiagnosticRow(
                "Auriculares",
                if (status.isConnected) "Conectados" else "Desconectados",
                status.isConnected
            )
            Hairline()
            DiagnosticRow(
                "Perfil HFP",
                if (status.isConnected) "Disponible" else "Sin conexión",
                status.isConnected
            )
            Hairline()
            DiagnosticRow(
                "Batería HFP",
                status.batteryPercent?.let { "$it% · indicador ${status.rawBatteryIndicator}/9" }
                    ?: "Esperando lectura",
                status.batteryPercent != null
            )
            Hairline()
            DiagnosticRow(
                "Último evento",
                status.batteryUpdatedAtMillis?.let { formatClock(it) } ?: "No recibido en esta sesión",
                status.batteryUpdatedAtMillis != null
            )
            Hairline()
            DiagnosticRow(
                "Seguimiento en segundo plano",
                when {
                    tracking.running -> "Activo"
                    tracking.desired -> "Iniciando"
                    else -> "Pausado"
                },
                tracking.running
            )
            Hairline()
            DiagnosticRow("Sesiones guardadas", sessionsCount.toString(), true)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PanelSurface(tint = if (hasNotificationPermission) palette.panel else palette.panelSoft) {
                SectionEyebrow("NOTIFICACIONES")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Permiso de notificaciones",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            if (hasNotificationPermission) {
                                "Concedido. La notificación del seguimiento puede mostrarse."
                            } else {
                                "Denegado o no solicitado. Android 13 o superior lo necesita para mostrar la notificación del seguimiento."
                            },
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    StatusPill(
                        if (hasNotificationPermission) "CONCEDIDO" else "PENDIENTE",
                        if (hasNotificationPermission) palette.positive else palette.warning
                    )
                }
                if (!hasNotificationPermission) {
                    PrimaryButton("Permitir notificaciones", onRequestNotification)
                }
            }
        }

        PanelSurface {
            SectionEyebrow("PROTOCOLOS OBSERVADOS EN CAPTURAS")
            DiagnosticRow("Bluetooth Classic / BR-EDR", "Observado", true)
            Hairline()
            DiagnosticRow("HFP · batería y voz", "Observado", true)
            Hairline()
            DiagnosticRow("AVRCP · controles", "Observado", true)
            Hairline()
            DiagnosticRow("A2DP · audio", "Observado", true)
            Hairline()
            DiagnosticRow("BLE / GATT", "Sin servicio identificado", false)
            Hairline()
            DiagnosticRow("OTA de firmware", "No identificado", false)
            Hairline()
            DiagnosticRow("Escritura en DSP / EQ", "No identificado", false)
        }

        PanelSurface {
            SectionEyebrow("PRIVACIDAD")
            Text("Datos solo locales", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
                "No se guardan direcciones MAC ni identificadores del dispositivo. Las sesiones contienen modo, horas, porcentaje y motivos de interrupción. La app no declara permiso de Internet, no usa BLE y no envía datos a ningún servidor.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
            Text(
                "Las copias de seguridad en la nube y la transferencia entre dispositivos están excluidas para los datos de la app.",
                color = palette.textTertiary,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }

        PanelSurface {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Comparte un diagnóstico", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Copia los datos técnicos visibles de esta sesión. No incluye direcciones MAC ni registros privados del sistema.",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                PrimaryButton("Copiar diagnóstico", onCopyDiagnostics)
            }
        }

        Text(
            "1Hora Connect 0.1.0 · Documentación técnica en la carpeta docs del proyecto.",
            color = palette.textTertiary,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun RowScope.ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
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

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Automático"
    ThemeMode.LIGHT -> "Claro"
    ThemeMode.DARK -> "Oscuro"
}
