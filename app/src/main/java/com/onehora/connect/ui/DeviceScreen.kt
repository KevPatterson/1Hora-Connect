
package com.onehora.connect.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.battery.AutonomyEstimate
import com.onehora.connect.battery.BatterySession
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.TrackingStatus
import com.onehora.connect.bluetooth.Aut212Status
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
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
    onEndSession: () -> Unit,
    isFinderPlaying: Boolean,
    onToggleFinder: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    var selectedModeName by rememberSaveable { mutableStateOf(EarbudMode.BOTH.name) }
    val selectedMode = runCatching { EarbudMode.valueOf(selectedModeName) }.getOrDefault(EarbudMode.BOTH)
    var confirmEndSession by remember { mutableStateOf(false) }
    var confirmFinder by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        DeviceHero(status = status)
        BatteryCard(status = status)

        if (!hasPermission) {
            PanelSurface(tint = palette.panelSoft) {
                Text(
                    "Conecta tu AUT212 con 1Hora Connect",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
                Text(
                    "Android necesita el permiso de Dispositivos cercanos para detectar el perfil HFP y recibir la lectura de batería.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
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
            SectionEyebrow("BUSCAR AURICULARES")
            Text(
                "Emitir tono de b?squeda",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Text(
                "Reproduce un tono desde el tel?fono por la salida de audio activa. Si los AUT212 est?n conectados como salida, el tono se oir? en ellos. No usa protocolo propietario ni escribe en el auricular.",
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            if (isFinderPlaying) {
                PrimaryButton("Detener tono", onToggleFinder)
            } else {
                SecondaryButton(
                    label = "Iniciar tono de b?squeda",
                    onClick = { confirmFinder = true },
                    enabled = status.isConnected
                )
            }
            if (!status.isConnected) {
                Text(
                    "Conecta los AUT212 para usar esta funci?n.",
                    color = palette.textTertiary,
                    fontSize = 12.sp
                )
            }
        }

        PanelSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Batería del estuche",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        "El porcentaje del estuche todavía no está disponible mediante un protocolo verificado.",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.size(12.dp))
                StatusPill("EN ESTUDIO", palette.warning)
            }
        }

        PanelSurface {
            Text(
                "Gestos identificados",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GestureTag("Play", "0x44")
                GestureTag("Pausa", "0x46")
                GestureTag("Siguiente", "0x4B")
                GestureTag("Anterior", "0x4C")
            }
            Text(
                "Estos comandos se han observado en las capturas Bluetooth. La personalización de gestos todavía no está implementada.",
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(12.dp))
    }

    if (confirmFinder) {
        AlertDialog(
            onDismissRequest = { confirmFinder = false },
            title = {
                Text(
                    "?Reproducir tono de b?squeda?",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    "El tel?fono emitir? un tono por la salida de audio activa. Baja el volumen si llevas los auriculares puestos. Esta funci?n no localiza el estuche y no usa GPS.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmFinder = false
                    onToggleFinder()
                }) {
                    Text("Reproducir", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinder = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            }
        )
    }

    if (confirmEndSession) {
        AlertDialog(
            onDismissRequest = { confirmEndSession = false },
            title = {
                Text(
                    "¿Finalizar la sesión?",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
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
                }) {
                    Text("Finalizar", color = palette.accent, fontWeight = FontWeight.Bold)
                }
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
    val shape = RoundedCornerShape(28.dp)
    val muted = Color(0xFFB6C0C5)
    val title = Color(0xFFF5F3EF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .clip(shape)
            .background(Color(0xFF090D11))
            .border(1.dp, Color(0xFF30383E), shape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF20282D),
                        Color(0xFF0B1014),
                        Color(0xFF15100E)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x4DD58D67),
                        Color(0x16B96E4A),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.53f, size.height * 0.47f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.53f, size.height * 0.47f)
            )

            drawOval(
                color = Color(0x1FFFFFFF),
                topLeft = Offset(size.width * 0.08f, size.height * 0.17f),
                size = Size(size.width * 0.84f, size.height * 0.63f),
                style = Stroke(width = 0.8.dp.toPx())
            )
            drawLine(
                color = Color(0x26FFFFFF),
                start = Offset(size.width * 0.08f, size.height * 0.83f),
                end = Offset(size.width * 0.92f, size.height * 0.83f),
                strokeWidth = 0.8.dp.toPx()
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "1HORA",
                    color = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "WIRELESS AUDIO",
                    color = muted,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp
                )
            }
            StatusPill(
                label = if (status.isConnected) "CONECTADO" else "DESCONECTADO",
                color = if (status.isConnected) Color(0xFF9DD5B5) else Color(0xFFB6C0C5)
            )
        }

        AnimatedAut212EarbudsArtwork(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(272.dp)
                .padding(horizontal = 6.dp)
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 19.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    "AUT212",
                    color = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = (-1.3).sp,
                    maxLines = 1
                )
                Text(
                    "Auriculares inalámbricos",
                    color = muted,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.size(8.dp))
            Text(
                "PRODUCT SERIES",
                color = Color(0xFFD59A7D),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(bottom = 7.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BatteryCard(status: Aut212Status) {
    val palette = LocalOneHoraPalette.current
    val percent = status.batteryPercent?.coerceIn(0, 100)
    val updatedAt = status.batteryUpdatedAtMillis
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(updatedAt) {
        nowMillis = System.currentTimeMillis()
        if (updatedAt != null) {
            while (true) {
                delay(30_000L)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "Batería",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        percent?.toString() ?: "—",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 52.sp,
                        lineHeight = 56.sp,
                        letterSpacing = (-2.2).sp
                    )
                    if (percent != null) {
                        Text(
                            "%",
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(start = 3.dp, bottom = 7.dp)
                        )
                    }
                }
                Text(
                    when {
                        percent != null -> "Último nivel reportado por el perfil HFP"
                        status.isConnected -> "Monitor activo, esperando informe de batería"
                        else -> "Esperando el primer informe de batería"
                    },
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Column(
                modifier = Modifier.weight(0.92f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                StatusPill(
                    label = when {
                        percent != null -> "VALOR HFP"
                        status.isConnected -> "ESPERANDO HFP"
                        else -> "SIN LECTURA"
                    },
                    color = if (percent != null) palette.positive else palette.warning
                )
                Text(
                    when {
                        percent != null -> "El nivel recibido corresponde al indicador disponible del dispositivo. HFP no identifica el auricular izquierdo o derecho."
                        status.isConnected -> "La monitorización está activa. La lectura aparece automáticamente cuando los AUT212 envían el informe HFP de batería; puede tardar o llegar cuando cambie el nivel."
                        else -> "Conecta los AUT212 y espera a que Android reciba un informe HFP."
                    },
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                updatedAt?.let { timestamp ->
                    Text(
                        "Último informe: ${formatClock(timestamp)} · ${formatRelativeAge(timestamp, nowMillis)}",
                        color = palette.textTertiary,
                        fontSize = 12.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(palette.panelRaised)
        ) {
            if (percent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percent / 100f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }
        }
    }
}
