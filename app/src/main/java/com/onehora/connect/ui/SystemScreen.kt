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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.onehora.connect.bluetooth.GattInspectionPhase
import com.onehora.connect.bluetooth.GattInspectionState

@Composable
internal fun SystemScreen(
    status: Aut212Status,
    tracking: TrackingStatus,
    sessionsCount: Int,
    hasNotificationPermission: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRequestNotification: () -> Unit,
    gattInspection: GattInspectionState,
    onInspectGatt: () -> Unit,
    onCancelGatt: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    var confirmClearHistory by remember { mutableStateOf(false) }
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
                fontSize = 12.sp,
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
                            fontSize = 12.sp,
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
            SectionEyebrow("PROTOCOLOS Y CAPACIDADES (EVIDENCIA)")
            DiagnosticRow("Bluetooth Classic / BR-EDR", "Observado", true)
            Hairline()
            DiagnosticRow("HFP · batería y voz", "Observado", true)
            Hairline()
            DiagnosticRow("AVRCP · controles", "Observado", true)
            Hairline()
            DiagnosticRow("A2DP · audio", "Observado", true)
            Hairline()
                        val gattValue = when (gattInspection.phase) {
                GattInspectionPhase.COMPLETE -> {
                    val services = gattInspection.services.size
                    val battery = gattInspection.batteryReadings.count { it.percent != null }
                    val info = gattInspection.deviceInfoReadings.count { !it.value.isNullOrBlank() }
                    when {
                        battery > 0 && info > 0 -> "Inspeccionado: $services servicios, bater?a e info le?das"
                        battery > 0 -> "Inspeccionado: $services servicios, Battery Level le?do"
                        info > 0 -> "Inspeccionado: $services servicios, info de dispositivo le?da"
                        else -> "Inspeccionado: $services servicios (sin lectura est?ndar)"
                    }
                }
                GattInspectionPhase.ERROR -> "No disponible en la prueba"
                GattInspectionPhase.CANCELLED -> "Inspecci?n cancelada"
                GattInspectionPhase.IDLE -> "Sin inspecci?n confirmada"
                GattInspectionPhase.CONNECTING,
                GattInspectionPhase.DISCOVERING,
                GattInspectionPhase.READING_BATTERY,
                GattInspectionPhase.READING_DEVICE_INFO -> "Inspeccionando..."
            }
            val gattOk = gattInspection.phase == GattInspectionPhase.COMPLETE
            DiagnosticRow("BLE / GATT", gattValue, gattOk)
            Hairline()
            DiagnosticRow("OTA de firmware", "No identificado", false)
            Hairline()
            DiagnosticRow("Escritura en DSP / EQ", "No identificado", false)
        }

        GattInspectorPanel(
            isHfpConnected = status.isConnected,
            state = gattInspection,
            onInspect = onInspectGatt,
            onCancel = onCancelGatt
        )

        PanelSurface {
            SectionEyebrow("PRIVACIDAD")
            Text("Datos solo locales", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
                "No se guardan direcciones MAC ni identificadores del dispositivo. Las sesiones contienen modo, horas, porcentaje y motivos de interrupción. La app no declara permiso de Internet ni escanea dispositivos BLE. El inspector GATT solo abre una conexión temporal al AUT212 ya identificado por HFP cuando el usuario lo solicita; no escribe ni envía comandos al auricular.",
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Text(
                "Las copias de seguridad en la nube y la transferencia entre dispositivos están excluidas para los datos de la app.",
                color = palette.textTertiary,
                fontSize = 12.sp,
                lineHeight = 15.sp
            )
        }

        PanelSurface {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionEyebrow("DATOS LOCALES")
                Text("Historial de sesiones", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Puedes borrar las sesiones guardadas en este tel?fono. Esta acci?n no borra el emparejamiento Bluetooth ni afecta a los auriculares.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                SecondaryButton(
                    label = "Borrar historial local",
                    onClick = { confirmClearHistory = true },
                    enabled = sessionsCount > 0
                )
            }
        }

        PanelSurface {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Comparte un diagnóstico", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Copia los datos técnicos visibles de esta sesión. No incluye direcciones MAC ni registros privados del sistema.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                PrimaryButton("Copiar diagnóstico", onCopyDiagnostics)
            }
        }


        if (confirmClearHistory) {
            AlertDialog(
                onDismissRequest = { confirmClearHistory = false },
                title = {
                    Text(
                        "?Borrar el historial local?",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Text(
                        "Se eliminar?n las sesiones guardadas en este tel?fono. Esta acci?n no se puede deshacer. Si hay una sesi?n activa, primero debes finalizarla.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmClearHistory = false
                        onClearHistory()
                    }) {
                        Text("Borrar historial", color = palette.danger, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClearHistory = false }) {
                        Text("Cancelar", color = palette.textSecondary)
                    }
                }
            )
        }
        Text(
            "1Hora Connect 0.1.0 · Documentación técnica en la carpeta docs del proyecto.",
            color = palette.textTertiary,
            fontSize = 12.sp,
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
            .heightIn(min = 48.dp)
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
            fontSize = 12.sp,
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

@Composable
private fun GattInspectorPanel(
    isHfpConnected: Boolean,
    state: GattInspectionState,
    onInspect: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    val statusLabel = when (state.phase) {
        GattInspectionPhase.IDLE -> "SIN EXAMINAR"
        GattInspectionPhase.CONNECTING -> "CONECTANDO"
        GattInspectionPhase.DISCOVERING -> "DESCUBRIENDO"
        GattInspectionPhase.READING_BATTERY -> "LEYENDO BATERÍA"
        GattInspectionPhase.READING_DEVICE_INFO -> "LEYENDO INFORMACIÓN"
        GattInspectionPhase.COMPLETE -> "COMPLETADO"
        GattInspectionPhase.ERROR -> "NO DISPONIBLE"
        GattInspectionPhase.CANCELLED -> "CANCELADO"
    }
    val statusColor = when (state.phase) {
        GattInspectionPhase.COMPLETE -> palette.positive
        GattInspectionPhase.CONNECTING,
        GattInspectionPhase.DISCOVERING,
        GattInspectionPhase.READING_BATTERY,
        GattInspectionPhase.READING_DEVICE_INFO -> palette.accent
        GattInspectionPhase.ERROR -> palette.warning
        else -> palette.textSecondary
    }

    PanelSurface {
        SectionEyebrow("DIAGNÓSTICO BLE")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Inspector GATT de solo lectura",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.size(8.dp))
            StatusPill(statusLabel, statusColor)
        }
        Text(
            "Examina ?nicamente el AUT212 que Android ya identific? mediante HFP. No busca otros dispositivos, no solicita ubicaci?n, no escribe caracter?sticas y no modifica el firmware. Solo lee Battery Level y Device Information est?ndar si est?n disponibles.",
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
        PrimaryButton(
            label = if (state.isRunning) "Inspección en curso…" else "Inspeccionar servicios BLE/GATT",
            onClick = onInspect,
            enabled = isHfpConnected && !state.isRunning
        )
        if (state.isRunning) {
            SecondaryButton(label = "Cancelar inspección", onClick = onCancel)
        }
        if (!isHfpConnected) {
            Text(
                "Conecta primero los AUT212 mediante Bluetooth desde Android. La inspección no inicia un escaneo ni un emparejamiento.",
                color = palette.warning,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Text(
            state.message,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )

        if (state.batteryReadings.isNotEmpty()) {
            Hairline()
            Text(
                "BATTERY LEVEL ESTÁNDAR",
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            )
            state.batteryReadings.forEach { reading ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Servicio #${reading.serviceNumber}: ${reading.percent?.let { "$it%" } ?: "sin valor válido"}",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        reading.detail,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Text(
                "Este valor GATT no se mezcla con HFP ni se atribuye a izquierda, derecha o estuche. La identificación del componente sigue pendiente.",
                color = palette.warning,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }


        if (state.deviceInfoReadings.isNotEmpty()) {
            Hairline()
            Text(
                "INFORMACI?N DEL DISPOSITIVO (EST?NDAR)",
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            )
            state.deviceInfoReadings.forEach { reading ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "${reading.name}: ${reading.value ?: "sin valor legible"}",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        "${reading.uuid} ? ${reading.detail}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Text(
                "Estos campos provienen de Device Information Service (solo lectura). No son identificadores persistidos por la app.",
                color = palette.textTertiary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        if (state.services.isNotEmpty()) {
            Hairline()
            Text(
                "SERVICIOS Y CARACTERÍSTICAS",
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            )
            state.services.forEachIndexed { index, service ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${index + 1}. ${service.name}",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        service.uuid,
                        color = palette.textTertiary,
                        fontSize = 12.sp
                    )
                    service.characteristics.forEach { characteristic ->
                        Column(
                            modifier = Modifier.padding(start = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "${characteristic.name} · ${characteristic.uuid}",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                characteristic.properties.joinToString(" · "),
                                color = palette.textTertiary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                if (index != state.services.lastIndex) Hairline()
            }
        }
    }
}
