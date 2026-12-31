package com.onehora.connect

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onehora.connect.audio.EqProfile
import com.onehora.connect.audio.LocalEqualizer
import com.onehora.connect.battery.BatteryRepository
import com.onehora.connect.battery.BatteryTrackingService
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.InterruptionKind
import com.onehora.connect.battery.SessionIntegrity
import com.onehora.connect.battery.StartSessionResult
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor
import com.onehora.connect.bluetooth.Aut212Status
import com.onehora.connect.mind.MindAudioEngine
import com.onehora.connect.ui.AppBackdrop
import com.onehora.connect.ui.AppHeader
import com.onehora.connect.ui.AppSection
import com.onehora.connect.ui.DeviceScreen
import com.onehora.connect.ui.HistoryScreen
import com.onehora.connect.ui.MindAudioScreen
import com.onehora.connect.ui.LocalReduceMotion
import com.onehora.connect.ui.OneHoraTheme
import com.onehora.connect.ui.SectionBar
import com.onehora.connect.ui.SoundScreen
import com.onehora.connect.ui.SystemScreen
import com.onehora.connect.ui.ThemeMode
import com.onehora.connect.ui.findActivity
import com.onehora.connect.ui.integrityLabel
import com.onehora.connect.ui.loadThemeMode
import com.onehora.connect.ui.modeLabel
import com.onehora.connect.ui.saveThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var themeMode by remember { mutableStateOf(loadThemeMode(applicationContext)) }
            OneHoraTheme(mode = themeMode) {
                OneHoraApp(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        saveThemeMode(applicationContext, mode)
                    }
                )
            }
        }
    }
}

@Composable
private fun OneHoraApp(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val repository = remember { BatteryRepository.get(context.applicationContext) }
    val monitor = remember { Aut212BluetoothMonitor.shared(context.applicationContext) }
    val equalizer = remember { LocalEqualizer.get(context.applicationContext) }
    val mindAudioEngine = remember { MindAudioEngine.get(context.applicationContext) }

    val status by monitor.status.collectAsStateWithLifecycle()
    val sessions by repository.sessions.collectAsStateWithLifecycle()
    val tracking by repository.tracking.collectAsStateWithLifecycle()
    val estimate by repository.estimation.collectAsStateWithLifecycle()
    val eqState by equalizer.state.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    var section by remember { mutableStateOf(AppSection.DEVICE) }
    var hasBluetoothPermission by remember { mutableStateOf(hasBluetoothConnectPermission(context)) }
    var hasNotificationPermission by remember { mutableStateOf(hasNotificationPermission(context)) }
    var pendingAfterBluetooth by remember { mutableStateOf(false) }
    var pendingAfterNotification by remember { mutableStateOf(false) }

    val showToast: (String) -> Unit = { message ->
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    val startTrackingNow: () -> Unit = {
        if (BatteryTrackingService.start(context)) {
            showToast("Seguimiento iniciado")
        } else {
            showToast("Android no permitió iniciar el seguimiento en segundo plano")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingAfterNotification
        pendingAfterNotification = false
        hasNotificationPermission = granted
        when {
            granted && shouldStart -> startTrackingNow()
            granted -> showToast("Permiso de notificaciones concedido")
            else -> showToast("Sin permiso de notificaciones no se puede mostrar el seguimiento")
        }
    }

    val uiMonitorStarted = remember { booleanArrayOf(false) }
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldContinue = pendingAfterBluetooth
        pendingAfterBluetooth = false
        hasBluetoothPermission = granted
        if (!granted) {
            showToast("El permiso Bluetooth es necesario para leer el estado del AUT212")
        } else {
            // Inicia la monitorización de inmediato al conceder permiso para leer batería/estado.
            if (!uiMonitorStarted[0]) {
                uiMonitorStarted[0] = monitor.start()
            }
            if (shouldContinue) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    pendingAfterNotification = true
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    startTrackingNow()
                }
            }
        }
    }

    val onToggleTracking: () -> Unit = {
        if (tracking.running || tracking.desired) {
            BatteryTrackingService.stop(context)
        } else if (!hasBluetoothPermission) {
            pendingAfterBluetooth = true
            bluetoothPermissionLauncher.launch(bluetoothConnectPermission())
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            pendingAfterNotification = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startTrackingNow()
        }
    }

    DisposableEffect(lifecycleOwner, monitor, hasBluetoothPermission) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (hasBluetoothPermission && !uiMonitorStarted[0]) {
                    uiMonitorStarted[0] = monitor.start()
                }
                Lifecycle.Event.ON_STOP -> if (uiMonitorStarted[0]) {
                    monitor.stop()
                    uiMonitorStarted[0] = false
                    val changing = activity?.isChangingConfigurations == true
                    if (!monitor.isActive() && !changing) {
                        repository.markInterruption(InterruptionKind.MONITORING_PAUSED)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    hasBluetoothPermission = hasBluetoothConnectPermission(context)
                    hasNotificationPermission = hasNotificationPermission(context)
                    if (hasBluetoothPermission && !uiMonitorStarted[0]) {
                        uiMonitorStarted[0] = monitor.start()
                    }
                    repository.refreshEstimate()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
            hasBluetoothPermission && !uiMonitorStarted[0]
        ) {
            uiMonitorStarted[0] = monitor.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (uiMonitorStarted[0]) {
                monitor.stop()
                uiMonitorStarted[0] = false
                val changing = activity?.isChangingConfigurations == true
                if (!monitor.isActive() && !changing) {
                    repository.markInterruption(InterruptionKind.MONITORING_PAUSED)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackdrop(modifier = Modifier.matchParentSize())
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            ) {
                AppHeader(status = status, isTracking = tracking.running)
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = section,
                        animationSpec = if (reduceMotion) snap() else tween(220),
                        label = "section"
                    ) { current ->
                        when (current) {
                            AppSection.DEVICE -> DeviceScreen(
                                status = status,
                                estimate = estimate,
                                activeSession = sessions.firstOrNull { it.integrity == SessionIntegrity.ACTIVE },
                                tracking = tracking,
                                hasPermission = hasBluetoothPermission,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestPermission = {
                                    pendingAfterBluetooth = false
                                    bluetoothPermissionLauncher.launch(bluetoothConnectPermission())
                                },
                                onRequestNotification = {
                                    pendingAfterNotification = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onToggleTracking = onToggleTracking,
                                onStartSession = { mode ->
                                    when (val result = repository.startSession(mode, status.batteryPercent)) {
                                        is StartSessionResult.Started ->
                                            showToast("Sesión iniciada en modo ${modeLabel(mode)}")
                                        StartSessionResult.AlreadyActive ->
                                            showToast("Ya hay una sesión activa")
                                        StartSessionResult.BatteryUnavailable ->
                                            showToast("Espera una lectura de batería HFP para iniciar")
                                    }
                                },
                                onEndSession = {
                                    val ended = repository.endSession()
                                    when {
                                        ended == null -> showToast("No hay una sesión activa")
                                        ended.integrity == SessionIntegrity.COMPLETE ->
                                            showToast("Sesión guardada y válida para la tendencia")
                                        else -> showToast(
                                            "Sesión guardada como ${integrityLabel(ended.integrity).lowercase()}; no cuenta para la tendencia"
                                        )
                                    }
                                }
                            )
                            AppSection.SOUND -> SoundScreen(
                                state = eqState,
                                onRetry = {
                                    if (equalizer.retry()) {
                                        showToast("Ecualizador local disponible")
                                    } else {
                                        showToast("El ecualizador local sigue sin estar disponible")
                                    }
                                },
                                onToggleEnabled = { enabled ->
                                    if (!equalizer.setEnabled(enabled)) {
                                        showToast("No se pudo cambiar el ecualizador local")
                                    } else {
                                        showToast(if (enabled) "Ecualizador local activado" else "Ecualizador local desactivado")
                                    }
                                },
                                onSelectProfile = { profile ->
                                    if (!equalizer.selectProfile(profile)) {
                                        showToast("No se pudo aplicar el perfil")
                                    }
                                },
                                onSetBand = { index, level ->
                                    if (!equalizer.setBandLevel(index, level)) {
                                        showToast("No se pudo aplicar el ajuste")
                                    }
                                }
                            )
                            AppSection.MIND -> MindAudioScreen(engine = mindAudioEngine)
                            AppSection.HISTORY -> HistoryScreen(sessions = sessions)
                            AppSection.SYSTEM -> SystemScreen(
                                status = status,
                                tracking = tracking,
                                sessionsCount = sessions.size,
                                hasNotificationPermission = hasNotificationPermission,
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                onRequestNotification = {
                                    pendingAfterNotification = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onCopyDiagnostics = {
                                    copyDiagnostics(
                                        context = context,
                                        status = status,
                                        trackingRunning = tracking.running,
                                        sessionsCount = sessions.size
                                    )
                                    showToast("Diagnóstico copiado")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// La constante se referencia en un único punto; los llamadores solo la usan tras comprobar API 31+.
@SuppressLint("InlinedApi")
private fun bluetoothConnectPermission(): String = Manifest.permission.BLUETOOTH_CONNECT

private fun hasBluetoothConnectPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(
            context,
            bluetoothConnectPermission()
        ) == PackageManager.PERMISSION_GRANTED

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

private fun copyDiagnostics(
    context: Context,
    status: Aut212Status,
    trackingRunning: Boolean,
    sessionsCount: Int
) {
    val battery = when (val percent = status.batteryPercent) {
        null -> "No recibida"
        else -> "$percent% (raw ${status.rawBatteryIndicator}/9)"
    }
    val eventTime = status.batteryUpdatedAtMillis?.let {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(it))
    } ?: "Ninguno"
    val report = """
        Diagnóstico de 1Hora Connect
        App: 0.1.0
        Dispositivo: ${status.deviceName ?: "1HORA-AUT212"}
        Conectado: $status.isConnected
        Batería HFP: $battery
        Último evento HFP: $eventTime
        Seguimiento en segundo plano activo: $trackingRunning
        Sesiones guardadas: $sessionsCount
        Evidencia: capturas HCI del Samsung Galaxy S24 FE
        Privacidad: direcciones Bluetooth excluidas
    """.trimIndent()

    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("1Hora Connect diagnostic", report))
}
