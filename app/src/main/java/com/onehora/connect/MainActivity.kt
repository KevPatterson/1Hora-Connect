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
import androidx.compose.runtime.LaunchedEffect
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
import com.onehora.connect.bluetooth.Aut212GattInspector
import com.onehora.connect.bluetooth.Aut212Status
import com.onehora.connect.bluetooth.GattInspectionState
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
    val gattInspector = remember { Aut212GattInspector(context.applicationContext) }
    val earbudFinder = remember { com.onehora.connect.audio.EarbudFinder() }
    val mindAudioEngine = remember { MindAudioEngine.get(context.applicationContext) }

    val status by monitor.status.collectAsStateWithLifecycle()
    val gattInspection by gattInspector.state.collectAsStateWithLifecycle()
    val sessions by repository.sessions.collectAsStateWithLifecycle()
    val tracking by repository.tracking.collectAsStateWithLifecycle()
    val estimate by repository.estimation.collectAsStateWithLifecycle()
    val eqState by equalizer.state.collectAsStateWithLifecycle()
    val finderPlaying by earbudFinder.isPlaying.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(status.isConnected, gattInspection.isRunning) {
        if (!status.isConnected && gattInspection.isRunning) {
            gattInspector.cancel()
        }
    }
    LaunchedEffect(status.isConnected, finderPlaying) {
        if (!status.isConnected && finderPlaying) {
            earbudFinder.stop()
        }
    }

    DisposableEffect(gattInspector) {
        onDispose { gattInspector.close() }
    }
    DisposableEffect(earbudFinder) {
        onDispose { earbudFinder.stop() }
    }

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
                                onToggleHeadroom = { enabled ->
                                    if (!equalizer.setHeadroomEnabled(enabled)) {
                                        showToast("No se pudo aplicar la compensación de headroom")
                                    } else {
                                        showToast(
                                            if (enabled) "Compensación de headroom activada"
                                            else "Compensación de headroom desactivada"
                                        )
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
                                },
                                onSavePreset = { name ->
                                    equalizer.savePreset(name).also { saved ->
                                        showToast(
                                            if (saved) "Preset guardado en este teléfono"
                                            else "No se pudo guardar el preset"
                                        )
                                    }
                                },
                                onApplySavedPreset = { id ->
                                    equalizer.applySavedPreset(id).also { applied ->
                                        showToast(
                                            if (applied) "Preset aplicado"
                                            else "No coincide con las bandas disponibles en este teléfono"
                                        )
                                    }
                                },
                                onDeleteSavedPreset = { id ->
                                    equalizer.deleteSavedPreset(id).also { deleted ->
                                        showToast(
                                            if (deleted) "Preset eliminado"
                                            else "No se pudo eliminar el preset"
                                        )
                                    }
                                },
                                isFinderPlaying = finderPlaying,
                                onToggleFinder = {
                                    if (finderPlaying) {
                                        earbudFinder.stop()
                                        showToast("B?squeda de auriculares detenida")
                                    } else {
                                        val started = earbudFinder.start()
                                        if (!started) {
                                            showToast("No se pudo iniciar el tono de b?squeda")
                                        }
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
                                gattInspection = gattInspection,
                                onInspectGatt = {
                                    val device = monitor.connectedDeviceForDiagnostics()
                                    if (device == null) {
                                        showToast("Android todavía no identifica un AUT212 conectado por HFP")
                                    } else if (!gattInspector.inspect(device)) {
                                        showToast(gattInspector.state.value.message)
                                    }
                                },
                                onCancelGatt = { gattInspector.cancel() },
                                onCopyDiagnostics = {
                                    copyDiagnostics(
                                        context = context,
                                        status = status,
                                        trackingRunning = tracking.running,
                                        sessionsCount = sessions.size,
                                        gattInspection = gattInspection
                                    )
                                    showToast("Diagn?stico copiado")
                                },
                                onClearHistory = {
                                    val cleared = repository.clearHistory()
                                    if (cleared) {
                                        showToast("Historial local borrado")
                                    } else {
                                        showToast("Finaliza la sesi?n activa antes de borrar el historial")
                                    }
                                }                            )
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
    sessionsCount: Int,
    gattInspection: GattInspectionState
) {
    val battery = when (val percent = status.batteryPercent) {
        null -> "No recibida"
        else -> "$percent% (raw ${status.rawBatteryIndicator}/9)"
    }
    val eventTime = status.batteryUpdatedAtMillis?.let {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(it))
    } ?: "Ninguno"
    @Suppress("DEPRECATION")
    val appVersion = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida"
    }.getOrDefault("desconocida")
    val gattSummary = when (gattInspection.phase) {
        com.onehora.connect.bluetooth.GattInspectionPhase.IDLE -> "No examinado"
        com.onehora.connect.bluetooth.GattInspectionPhase.CONNECTING -> "Conectando"
        com.onehora.connect.bluetooth.GattInspectionPhase.DISCOVERING -> "Descubriendo servicios"
        com.onehora.connect.bluetooth.GattInspectionPhase.READING_BATTERY -> "Leyendo Battery Level est?ndar"
        com.onehora.connect.bluetooth.GattInspectionPhase.READING_DEVICE_INFO -> "Leyendo informaci?n est?ndar del dispositivo"
        com.onehora.connect.bluetooth.GattInspectionPhase.COMPLETE ->
            "Completado: ${gattInspection.services.size} servicios, ${gattInspection.batteryReadings.count { it.percent != null }} lecturas de bater?a v?lidas, ${gattInspection.deviceInfoReadings.count { !it.value.isNullOrBlank() }} campos de informaci?n"
        com.onehora.connect.bluetooth.GattInspectionPhase.ERROR -> "Error: ${gattInspection.message}"
        com.onehora.connect.bluetooth.GattInspectionPhase.CANCELLED -> "Cancelado"
    }
    val batteryGATT = gattInspection.batteryReadings.joinToString(separator = "; ") { reading ->
        "servicio #${reading.serviceNumber}=${reading.percent?.let { "$it%" } ?: "sin valor v?lido"}"
    }.ifBlank { "Sin lecturas Battery Level" }
    val deviceInfoGATT = gattInspection.deviceInfoReadings.joinToString(separator = "; ") { reading ->
        "${reading.name} (${reading.uuid})=${reading.value ?: reading.detail}"
    }.ifBlank { "Sin informaci?n est?ndar del dispositivo" }

    val gattDetails = if (gattInspection.services.isEmpty()) {
        "Sin lista de servicios disponible."
    } else {
        gattInspection.services.joinToString(separator = "\n") { service ->
            val characteristics = service.characteristics.joinToString(separator = "; ") { characteristic ->
                "${characteristic.uuid} [${characteristic.properties.joinToString(", ")}]"
            }
            "${service.uuid} ${service.name}: $characteristics"
        }
    }
    val batteryGATT = gattInspection.batteryReadings.joinToString(separator = "; ") { reading ->
        "servicio #${reading.serviceNumber}=${reading.percent?.let { "$it%" } ?: "sin valor válido"}"
    }.ifBlank { "Sin lecturas Battery Level" }

    val report = """
        Diagnóstico de 1Hora Connect
        App: $appVersion
        Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
        Dispositivo: ${status.deviceName ?: "1HORA-AUT212"}
        Conectado por HFP: ${status.isConnected}
        Batería HFP: $battery
        Último evento HFP: $eventTime
        Seguimiento en segundo plano activo: $trackingRunning
        Sesiones guardadas: $sessionsCount
        Inspección BLE/GATT: $gattSummary
        Battery Level GATT: $batteryGATT
        Informaci?n del dispositivo GATT: $deviceInfoGATT
        Servicios GATT:
        $gattDetails
        Privacidad: sin direcciones MAC, sin identificadores Bluetooth persistidos, sin captura HCI adjunta
    """.trimIndent()

    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("1Hora Connect diagnostic", report))
}
