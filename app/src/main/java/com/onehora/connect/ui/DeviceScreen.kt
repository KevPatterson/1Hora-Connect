package com.onehora.connect.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.R
import com.onehora.connect.battery.AutonomyEstimate
import com.onehora.connect.battery.BatterySession
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.TrackingStatus
import com.onehora.connect.bluetooth.Aut212Status

@Composable
internal fun DeviceScreen(
    status: Aut212Status,
    estimate: AutonomyEstimate,
    activeSession: BatterySession?,
    tracking: TrackingStatus,
    hasPermission: Boolean,
    hasNotificationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRequestNotification: () -> Unit,
    onToggleTracking: () -> Unit,
    onStartSession: (EarbudMode) -> Unit,
    onEndSession: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    var selectedModeName by rememberSaveable { mutableStateOf(EarbudMode.BOTH.name) }
    val selectedMode = runCatching { EarbudMode.valueOf(selectedModeName) }.getOrDefault(EarbudMode.BOTH)
    var confirmEndSession by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            SectionEyebrow("MI DISPOSITIVO")
            Text(
                "Tus AUT212.\nSin suposiciones.",
                color = palette.textPrimary,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.1).sp
            )
            Text(
                "Conexión, batería y autonomía. Sin inventar datos.",
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        DeviceHero(status = status)
        BatteryCard(status = status)

        if (!hasPermission) {
            PanelSurface(tint = palette.panelSoft) {
                SectionEyebrow("PERMISO NECESARIO")
                Text(
                    "Activa la conexión con 1Hora Connect",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    "Necesitamos permiso de Dispositivos cercanos para detectar el perfil HFP y recibir la batería.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                PrimaryButton("Conceder permiso Bluetooth", onRequestPermission)
            }
        }

        SessionsPanel(
            activeSession = activeSession,
            selectedMode = selectedMode,
            batteryPercent = status.batteryPercent,
            onSelectMode = { selectedModeName = it.name },
            onStartSession = { onStartSession(selectedMode) },
            onRequestEnd = { confirmEndSession = true }
        )

        AutonomyCard(estimate = estimate, isConnected = status.isConnected)

        BackgroundTrackingCard(
            tracking = tracking,
            hasNotificationPermission = hasNotificationPermission,
            onToggle = onToggleTracking,
            onRequestNotification = onRequestNotification
        )

        ConnectionCard(status = status)

        PanelSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    SectionEyebrow("ESTUCHE DE CARGA")
                    Text("Batería del estuche", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        "El porcentaje del estuche aún no está disponible a través de un protocolo verificado.",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.size(10.dp))
                StatusPill("EN ESTUDIO", palette.warning)
            }
        }

        PanelSurface {
            SectionEyebrow("CONTROLES IDENTIFICADOS")
            Text("Gestos que ya hemos observado", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GestureTag("Play", "0x44")
                GestureTag("Pausa", "0x46")
                GestureTag("Siguiente", "0x4B")
                GestureTag("Anterior", "0x4C")
            }
            Text(
                "Estos comandos se han visto en las capturas Bluetooth. La personalización de gestos todavía no está implementada.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmEndSession) {
        AlertDialog(
            onDismissRequest = { confirmEndSession = false },
            title = { Text("¿Finalizar la sesión?", color = palette.textPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "La sesión se cerrará con las lecturas registradas hasta ahora. Si no alcanzó el mínimo de caída y duración, quedará como incompleta y no se usará para la tendencia.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmEndSession = false
                    onEndSession()
                }) { Text("Finalizar", color = palette.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEndSession = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun DeviceHero(status: Aut212Status) {
    val palette = LocalOneHoraPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.heroPanel)
            .border(1.dp, palette.line, RoundedCornerShape(22.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val railColor = if (status.isConnected) palette.accent else palette.line
            val y = 22.dp.toPx()
            val left = size.width * 0.58f
            val segment = 15.dp.toPx()
            val gap = 6.dp.toPx()
            repeat(4) { index ->
                val x = left + index * (segment + gap)
                drawLine(
                    color = if (status.isConnected || index == 0) railColor else palette.line.copy(alpha = 0.55f),
                    start = Offset(x, y),
                    end = Offset(x + segment, y),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.aut212_product_alt),
            contentDescription = "Fotografía real de los auriculares 1Hora AUT212",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.Center)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 15.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                "1HORA-AUT212",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.1.sp
            )
            Text(
                if (status.isConnected) "Bluetooth clásico · Perfil HFP activo" else "Auriculares inalámbricos",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
        }
        Text(
            "FOTO REAL",
            color = palette.textSecondary,
            fontSize = 9.sp,
            letterSpacing = 1.0.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
        )
    }
}

@Composable
private fun BatteryCard(status: Aut212Status) {
    val palette = LocalOneHoraPalette.current
    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BatteryRing(status.batteryPercent)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SectionEyebrow("BATERÍA DEL AURICULAR")
                Text("Nivel de carga", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(
                    if (status.batteryPercent != null) "Lectura recibida desde el perfil HFP."
                    else "Esperando un informe de batería del auricular.",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                StatusPill(
                    if (status.batteryPercent != null) "LECTURA REAL" else "SIN LECTURA",
                    if (status.batteryPercent != null) palette.positive else palette.warning
                )
                status.batteryUpdatedAtMillis?.let { timestamp ->
                    Text(
                        "Actualizado a las ${formatClock(timestamp)}",
                        color = palette.textSecondary.copy(alpha = 0.85f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}
