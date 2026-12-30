package com.onehora.connect

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor
import com.onehora.connect.bluetooth.Aut212Status
import com.onehora.connect.battery.BatteryAutonomyTracker
import com.onehora.connect.battery.BatteryTrackingService
import com.onehora.connect.battery.AutonomyEstimate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF070B14)
private val Panel = Color(0xFF111A2B)
private val PanelRaised = Color(0xFF17243A)
private val Line = Color(0xFF26344D)
private val Muted = Color(0xFF91A0B8)
private val White = Color(0xFFF4F7FF)
private val Blue = Color(0xFF83A7FF)
private val Cyan = Color(0xFF76E3E0)
private val Green = Color(0xFF73D6A2)
private val Amber = Color(0xFFF1C47A)

private enum class AppSection(val label: String, val number: String) {
    DEVICE("Dispositivo", "01"),
    SOUND("Sonido", "02"),
    SYSTEM("Sistema", "03")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Blue,
                    onPrimary = Ink,
                    secondary = Cyan,
                    background = Ink,
                    surface = Panel,
                    surfaceVariant = PanelRaised,
                    onBackground = White,
                    onSurface = White,
                    onSurfaceVariant = Muted
                )
            ) {
                OneHoraApp()
            }
        }
    }
}

@Composable
private fun OneHoraApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val monitor = remember { Aut212BluetoothMonitor(context.applicationContext) }
    val tracker = remember { BatteryAutonomyTracker(context.applicationContext) }
    val status by monitor.status.collectAsStateWithLifecycle()
    var autonomyEstimate by remember { mutableStateOf(tracker.estimate(System.currentTimeMillis())) }
    LaunchedEffect(status.batteryUpdatedAtMillis, status.batteryPercent) {
        val percent = status.batteryPercent
        val timestamp = status.batteryUpdatedAtMillis
        if (percent != null && timestamp != null) tracker.record(percent, timestamp)
        autonomyEstimate = tracker.estimate(System.currentTimeMillis())
    }
    var hasPermission by remember { mutableStateOf(hasBluetoothConnectPermission(context)) }
    var section by remember { mutableStateOf(AppSection.DEVICE) }
    var backgroundTracking by remember {
        mutableStateOf(context.getSharedPreferences(BatteryTrackingService.PREFS, Context.MODE_PRIVATE).getBoolean(BatteryTrackingService.KEY_ENABLED, false))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            Toast.makeText(
                context,
                "El permiso Bluetooth es necesario para leer el estado del AUT212.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    DisposableEffect(lifecycleOwner, monitor, hasPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (hasPermission) monitor.start()
                Lifecycle.Event.ON_STOP -> monitor.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && hasPermission) {
            monitor.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            monitor.stop()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0C1425), Ink, Color(0xFF090F1D)),
                    start = Offset.Zero,
                    end = Offset(900f, 1700f)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x253E78E8), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.88f, size.height * 0.08f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                SectionBar(
                    selected = section,
                    onSelect = { section = it }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            ) {
                AppHeader(status = status)
                Spacer(Modifier.height(22.dp))

                Box(modifier = Modifier.weight(1f)) {
                    when (section) {
                        AppSection.DEVICE -> DeviceScreen(
                            status = status,
                            autonomyEstimate = autonomyEstimate,
                            backgroundTracking = backgroundTracking,
                            onToggleBackgroundTracking = {
                                if (!hasPermission) {
                                    permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                } else if (backgroundTracking) {
                                    context.startService(Intent(context, BatteryTrackingService::class.java).setAction(BatteryTrackingService.ACTION_STOP))
                                    backgroundTracking = false
                                } else {
                                    ContextCompat.startForegroundService(context, Intent(context, BatteryTrackingService::class.java))
                                    backgroundTracking = true
                                }
                            },
                            hasPermission = hasPermission,
                            onRequestPermission = {
                                permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        )
                        AppSection.SOUND -> SoundScreen()
                        AppSection.SYSTEM -> SystemScreen(
                            status = status,
                            onCopyDiagnostics = { copyDiagnostics(context, status) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppHeader(status: Aut212Status) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(14.dp, RoundedCornerShape(14.dp), spotColor = Blue.copy(alpha = 0.24f))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFB9D0FF), Blue, Color(0xFF536FC5))),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("1H", color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
            Spacer(Modifier.size(11.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    "1HORA",
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "CONNECT",
                    color = Muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.8.sp
                )
            }
        }

        StatusPill(
            label = if (status.isConnected) "CONECTADO" else "SIN CONEXIÓN",
            color = if (status.isConnected) Green else Muted,
            glowing = status.isConnected
        )
    }
}

@Composable
private fun StatusPill(label: String, color: Color, glowing: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "statusPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.48f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusAlpha"
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(color.copy(alpha = if (glowing) alpha else 1f), CircleShape)
        )
        Text(
            label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun SectionBar(selected: AppSection, onSelect: (AppSection) -> Unit) {
    Surface(color = Color(0xF20B1220), shadowElevation = 18.dp, tonalElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 10.dp
                )
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF151F31))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AppSection.values().forEach { item ->
                val active = selected == item
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (active) Brush.linearGradient(
                                listOf(Color(0xFF9DBBFF), Color(0xFF688FE9))
                            ) else Brush.linearGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            )
                        )
                        .clickable { onSelect(item) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        item.number,
                        color = if (active) Ink.copy(alpha = 0.62f) else Muted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        item.label,
                        color = if (active) Ink else White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceScreen(
    status: Aut212Status,
    autonomyEstimate: AutonomyEstimate,
    backgroundTracking: Boolean,
    onToggleBackgroundTracking: () -> Unit,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("MI DISPOSITIVO", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
            Text(
                "Tu sonido.\nBajo control.",
                color = White,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.1).sp
            )
            Text("Todo lo que sabemos de tus AUT212, en un solo lugar.", color = Muted, fontSize = 13.sp)
        }

        DeviceHero(status = status)
        BatteryCard(status = status)
        AutonomyCard(estimate = autonomyEstimate, isConnected = status.isConnected)
        BatteryWearCard()
        BackgroundTrackingCard(isEnabled = backgroundTracking, onToggle = onToggleBackgroundTracking)

        if (!hasPermission) {
            CardSurface {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Activa la conexión con 1Hora Connect", color = White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Necesitamos permiso de Dispositivos cercanos para detectar el perfil HFP y recibir la batería.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                    PrimaryButton("Conceder permiso Bluetooth", onRequestPermission)
                }
            }
        }

        ConnectionCard(status = status)

        CardSurface {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow("ESTUCHE DE CARGA")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text("Batería del estuche", color = White, fontWeight = FontWeight.SemiBold)
                        Text(
                            "El porcentaje del estuche aún no está disponible a través de un protocolo verificado.",
                            color = Muted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                    StatusPill("EN ESTUDIO", Amber)
                }
            }
        }

        CardSurface {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow("CONTROLES IDENTIFICADOS")
                Text("Gestos que ya hemos observado", color = White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    GestureTag("Play", "0x44")
                    GestureTag("Pausa", "0x46")
                    GestureTag("Siguiente", "0x4B")
                    GestureTag("Anterior", "0x4C")
                }
                Text(
                    "Estos comandos se han visto en las capturas Bluetooth. La personalización de gestos todavía no está implementada.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DeviceHero(status: Aut212Status) {
    Card(
        modifier = Modifier.fillMaxWidth().height(205.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111D32))
    ) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x334F8CFF), Color.Transparent),
                        center = Offset(size.width * 0.52f, size.height * 0.48f),
                        radius = size.height * 0.9f
                    ),
                    radius = size.height * 0.9f,
                    center = Offset(size.width * 0.52f, size.height * 0.48f)
                )
                drawCircle(
                    color = Color(0x224C75C8),
                    radius = size.height * 0.38f,
                    center = Offset(size.width * 0.52f, size.height * 0.48f),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color(0x184C75C8),
                    radius = size.height * 0.49f,
                    center = Offset(size.width * 0.52f, size.height * 0.48f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            EarbudsArtwork(
                modifier = Modifier.fillMaxWidth().height(165.dp).align(Alignment.Center)
            )
            Column(
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 15.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("1HORA-AUT212", color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.1.sp)
                Text(
                    if (status.isConnected) "Bluetooth clásico · Perfil HFP activo" else "Auriculares inalámbricos",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
            Text(
                "VISUALIZACIÓN ILUSTRATIVA",
                color = Muted.copy(alpha = 0.65f),
                fontSize = 7.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
            )
        }
    }
}

@Composable
private fun EarbudsArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val centerY = size.height * 0.45f
        val scale = size.height / 170f

        fun bud(centerX: Float, centerYLocal: Float, rotation: Float, sizeScale: Float) {
            rotate(rotation, pivot = Offset(centerX, centerYLocal)) {
                val bodyWidth = 48f * scale * sizeScale
                val bodyHeight = 70f * scale * sizeScale
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFF0F5FF), Color(0xFF8FA4C8), Color(0xFF536783)),
                        start = Offset(centerX - bodyWidth, centerYLocal - bodyHeight),
                        end = Offset(centerX + bodyWidth, centerYLocal + bodyHeight)
                    ),
                    topLeft = Offset(centerX - bodyWidth * 0.48f, centerYLocal - bodyHeight * 0.43f),
                    size = Size(bodyWidth * 0.96f, bodyHeight * 0.86f),
                    cornerRadius = CornerRadius(bodyWidth * 0.45f)
                )
                drawRoundRect(
                    color = Color(0xFF35445D),
                    topLeft = Offset(centerX - bodyWidth * 0.19f, centerYLocal + bodyHeight * 0.18f),
                    size = Size(bodyWidth * 0.38f, bodyHeight * 0.58f),
                    cornerRadius = CornerRadius(bodyWidth * 0.19f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF15243A), Color(0xFF7086A8)),
                        center = Offset(centerX, centerYLocal - bodyHeight * 0.07f),
                        radius = bodyWidth * 0.29f
                    ),
                    radius = bodyWidth * 0.24f,
                    center = Offset(centerX, centerYLocal - bodyHeight * 0.07f)
                )
                drawCircle(
                    Color(0xFFAEC9FF).copy(alpha = 0.75f),
                    radius = bodyWidth * 0.065f,
                    center = Offset(centerX - bodyWidth * 0.12f, centerYLocal - bodyHeight * 0.2f)
                )
            }
        }

        bud(size.width * 0.40f, centerY, -24f, 0.92f)
        bud(size.width * 0.62f, centerY - 6f * scale, 22f, 1.02f)
    }
}

@Composable
private fun AutonomyCard(estimate: AutonomyEstimate, isConnected: Boolean) {
    CardSurface {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionEyebrow("AUTONOMÍA INTELIGENTE")
                    Text("Conoce cuánto te queda.", color = White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
                StatusPill(
                    if (estimate.remainingMinutes != null) "ESTIMACIÓN" else "APRENDIENDO",
                    if (estimate.remainingMinutes != null) Green else Amber
                )
            }
            if (estimate.remainingMinutes != null) {
                val hours = estimate.remainingMinutes / 60
                val minutes = estimate.remainingMinutes % 60
                Text(
                    if (hours > 0) "${hours} h ${minutes} min" else "${minutes} min",
                    color = Cyan,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp
                )
                Text(
                    "Autonomía restante estimada · consumo observado %.1f puntos por hora".format(Locale.getDefault(), estimate.drainPercentPerHour ?: 0.0),
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    "Confianza: ${estimate.confidence.name.lowercase().replaceFirstChar { it.uppercase() }} · ${estimate.sampleCount} lecturas",
                    color = Muted.copy(alpha = 0.85f),
                    fontSize = 10.sp
                )
            } else {
                Text(
                    if (isConnected) "Estamos recopilando lecturas reales de batería. La estimación aparecerá cuando haya una caída medible durante suficiente tiempo."
                    else "Conecta los AUT212 y utiliza el dispositivo con 1Hora Connect abierta para empezar a construir tu historial.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
                Text(
                    "${estimate.sampleCount} lecturas guardadas en este teléfono",
                    color = Muted.copy(alpha = 0.82f),
                    fontSize = 10.sp
                )
            }
            Hairline()
            Text(
                "El cálculo usa cambios reales del indicador HFP. No es una cifra del fabricante y puede variar con volumen, códec, llamadas y condiciones de uso.",
                color = Muted,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun BackgroundTrackingCard(isEnabled: Boolean, onToggle: () -> Unit) {
    CardSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SectionEyebrow("SEGUIMIENTO CONTINUO")
                Text("Registrar batería en segundo plano", color = White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    "Mantiene un servicio Android activo y una notificación visible para registrar lecturas HFP aunque cambies de aplicación. Puede aumentar el consumo del teléfono.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(if (isEnabled) "ACTIVO" else "PAUSADO", if (isEnabled) Green else Muted)
        }
        PrimaryButton(
            if (isEnabled) "Detener seguimiento" else "Activar seguimiento",
            onToggle
        )
        Text(
            "Puedes detenerlo cuando quieras. El seguimiento requiere que Bluetooth permanezca activo y que Android permita el perfil HFP.",
            color = Muted.copy(alpha = 0.86f),
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun BatteryWearCard() {
    CardSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SectionEyebrow("DURACIÓN A LARGO PLAZO")
                Text("Tendencia de batería", color = White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    "Estamos construyendo tu referencia personal. Para detectar pérdida de autonomía hacen falta varias sesiones completas y comparables.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            StatusPill("SIN DATOS", Amber)
        }
        Hairline()
        Text(
            "No mostramos un porcentaje de salud inventado: el AUT212 no expone capacidad interna ni ciclos de carga en el protocolo identificado.",
            color = Muted.copy(alpha = 0.88f),
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun BatteryCard(status: Aut212Status) {
    CardSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            BatteryRing(status.batteryPercent)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SectionEyebrow("BATERÍA DEL AURICULAR")
                Text("Nivel de carga", color = White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(
                    if (status.batteryPercent != null) "Lectura recibida desde el perfil HFP." else "Esperando un informe de batería del auricular.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                StatusPill(
                    if (status.batteryPercent != null) "LECTURA REAL" else "SIN LECTURA",
                    if (status.batteryPercent != null) Green else Amber
                )
                status.batteryUpdatedAtMillis?.let { timestamp ->
                    Text(
                        "Actualizado a las ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))}",
                        color = Muted.copy(alpha = 0.78f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryRing(percent: Int?) {
    Box(modifier = Modifier.size(126.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color(0xFF293952),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            percent?.let {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Cyan, Blue, Color(0xFFA5BCFF), Cyan)),
                    startAngle = -90f,
                    sweepAngle = 360f * (it.coerceIn(0, 100) / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                percent?.let { "$it%" } ?: "—",
                color = White,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text("HFP", color = Muted, fontSize = 8.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ConnectionCard(status: Aut212Status) {
    CardSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SectionEyebrow("CONEXIÓN")
                Text("Estado del dispositivo", color = White, fontWeight = FontWeight.SemiBold)
                Text(
                    if (status.isConnected) "Perfil manos libres disponible" else "Conecta los AUT212 desde Bluetooth",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
            StatusPill(
                if (status.isConnected) "ACTIVO" else "INACTIVO",
                if (status.isConnected) Green else Muted,
                glowing = status.isConnected
            )
        }
        Spacer(Modifier.height(2.dp))
        Hairline()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniMetric("TRANSPORTE", "Bluetooth clásico")
            MiniMetric("PERFIL", "HFP")
            MiniMetric("DISPOSITIVO", "AUT212")
        }
    }
}

@Composable
private fun SoundScreen() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionEyebrow("EXPERIENCIA DE AUDIO")
            Text(
                "El sonido,\na tu manera.",
                color = White,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text(
                "Estamos construyendo las herramientas de audio sobre capacidades que podamos verificar.",
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        CardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    SectionEyebrow("ECUALIZADOR")
                    Text("Personaliza tu sonido", color = White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
                StatusPill("EN DESARROLLO", Amber)
            }
            EqualizerArtwork(Modifier.fillMaxWidth().height(112.dp))
            Hairline()
            Text(
                "Las capturas no han revelado un protocolo para escribir ajustes en el DSP interno del AUT212. Estamos evaluando opciones de procesamiento desde Android, que pueden tener limitaciones según la aplicación de audio.",
                color = Muted,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow("FUNCIONES POR INVESTIGAR")
            FeatureStatusCard(
                title = "Modos de cancelación y ambiente",
                description = "No se ha demostrado un comando compatible con este modelo.",
                tag = "SIN PROTOCOLO"
            )
            FeatureStatusCard(
                title = "Modo gaming / baja latencia",
                description = "Necesita un control verificable y mediciones de latencia.",
                tag = "SIN VALIDAR"
            )
            FeatureStatusCard(
                title = "Perfiles de sonido",
                description = "Se habilitarán cuando exista una implementación real y comprobable.",
                tag = "PLANIFICADO"
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EqualizerArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val values = listOf(0.26f, 0.42f, 0.58f, 0.76f, 0.9f, 0.7f, 0.54f, 0.37f, 0.22f)
        val barWidth = size.width / 23f
        val gap = barWidth * 1.25f
        val totalWidth = values.size * barWidth + (values.size - 1) * gap
        val start = (size.width - totalWidth) / 2f
        values.forEachIndexed { index, value ->
            val height = size.height * value
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Cyan, Blue, Color(0xFF4666A8))),
                topLeft = Offset(start + index * (barWidth + gap), (size.height - height) / 2f),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth)
            )
        }
    }
}

@Composable
private fun FeatureStatusCard(title: String, description: String, tag: String) {
    CardSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(title, color = White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(description, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(tag, Amber)
        }
    }
}

@Composable
private fun SystemScreen(status: Aut212Status, onCopyDiagnostics: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionEyebrow("SISTEMA")
            Text(
                "Todo en\norden.",
                color = White,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text("Diagnóstico transparente de la conexión y de las funciones identificadas.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }

        CardSurface {
            SectionEyebrow("ESTADO ACTUAL")
            DiagnosticRow("Auriculares", if (status.isConnected) "Conectados" else "Desconectados", status.isConnected)
            Hairline()
            DiagnosticRow("Perfil HFP", if (status.isConnected) "Disponible" else "Sin conexión", status.isConnected)
            Hairline()
            DiagnosticRow("Batería HFP", status.batteryPercent?.let { "$it% · indicador ${status.rawBatteryIndicator}/9" } ?: "Esperando lectura", status.batteryPercent != null)
            Hairline()
            DiagnosticRow(
                "Último evento",
                status.batteryUpdatedAtMillis?.let {
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it))
                } ?: "No recibido en esta sesión",
                status.batteryUpdatedAtMillis != null
            )
        }

        CardSurface {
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
        }

        CardSurface {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Comparte un diagnóstico", color = White, fontWeight = FontWeight.SemiBold)
                Text(
                    "Copia los datos técnicos visibles de esta sesión. No incluye direcciones MAC ni registros privados del sistema.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                PrimaryButton("Copiar diagnóstico", onCopyDiagnostics)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, positive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(
            value,
            color = if (positive) Green else Amber,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CardSurface(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = 0.96f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SectionEyebrow(text: String) {
    Text(
        text,
        color = Blue,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp
    )
}

@Composable
private fun Hairline() {
    Box(
        Modifier.fillMaxWidth().height(1.dp).background(Line.copy(alpha = 0.8f))
    )
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
        Text(value, color = White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun GestureTag(label: String, code: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PanelRaised)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Text(code, color = Muted, fontSize = 7.sp)
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Ink)
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

private fun hasBluetoothConnectPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
}

private fun copyDiagnostics(context: Context, status: Aut212Status) {
    val battery = status.batteryPercent?.let { "$it% (raw ${status.rawBatteryIndicator}/9)" } ?: "No recibida"
    val eventTime = status.batteryUpdatedAtMillis?.let {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(it))
    } ?: "Ninguno"
    val report = """
        1Hora Connect diagnostic
        Device: ${status.deviceName ?: "1HORA-AUT212"}
        Connected: ${status.isConnected}
        HFP battery: $battery
        Last HFP event: $eventTime
        Evidence: HCI captures from Samsung Galaxy S24 FE
        Privacy: Bluetooth addresses excluded
    """.trimIndent()

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("1Hora Connect diagnostic", report))
    Toast.makeText(context, "Diagnóstico copiado", Toast.LENGTH_SHORT).show()
}
