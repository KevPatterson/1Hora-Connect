package com.onehora.connect.battery

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TrackingStatus(
    val desired: Boolean = false,
    val running: Boolean = false
)

/**
 * Único punto de escritura de lecturas de batería del proceso. Lo alimenta el recolector
 * de la Application; la UI y el servicio solo leen estado y ejecutan acciones de sesión.
 */
class BatteryRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val tracker = BatteryAutonomyTracker(appContext)
    private val ledger = SessionLedger(SharedPreferencesSessionPersistence(appContext))
    private val prefs = appContext.getSharedPreferences(TRACKING_PREFS, Context.MODE_PRIVATE)
    private val _tracking = MutableStateFlow(
        TrackingStatus(desired = prefs.getBoolean(KEY_ENABLED, false), running = false)
    )
    private val _estimation = MutableStateFlow(tracker.estimate(System.currentTimeMillis()))

    val sessions: StateFlow<List<BatterySession>> get() = ledger.sessions
    val tracking: StateFlow<TrackingStatus> = _tracking.asStateFlow()
    val estimation: StateFlow<AutonomyEstimate> = _estimation.asStateFlow()

    init {
        // Una sesión que seguía ACTIVE en disco pertenece a un proceso anterior que murió.
        val now = System.currentTimeMillis()
        ledger.recoverActiveSessions(now)
        // No extrapolar una descarga a través del intervalo en que el proceso no observó HFP.
        tracker.startNewObservationWindow(now)
        _estimation.value = tracker.estimate(now)
    }

    @Synchronized
    fun recordBattery(percent: Int, timestampMillis: Long) {
        tracker.record(percent, timestampMillis)
        ledger.recordReading(percent, timestampMillis)
        _estimation.value = tracker.estimate(System.currentTimeMillis())
    }

    /** Recalcula la estimación con la hora actual al volver al primer plano. */
    @Synchronized
    fun refreshEstimate(nowMillis: Long = System.currentTimeMillis()) {
        _estimation.value = tracker.estimate(nowMillis)
    }

    fun startSession(
        mode: EarbudMode,
        startPercent: Int?,
        nowMillis: Long = System.currentTimeMillis()
    ): StartSessionResult = ledger.startSession(mode, startPercent, nowMillis)

    fun endSession(nowMillis: Long = System.currentTimeMillis()): BatterySession? =
        ledger.endActiveSession(nowMillis)

    fun clearHistory(): Boolean = ledger.clearHistory()

    @Synchronized
    fun markInterruption(kind: InterruptionKind, nowMillis: Long = System.currentTimeMillis()) {
        ledger.markInterruption(kind, nowMillis)
        if (
            kind == InterruptionKind.DEVICE_DISCONNECTED ||
            kind == InterruptionKind.MONITORING_PAUSED ||
            kind == InterruptionKind.SERVICE_STOPPED ||
            kind == InterruptionKind.PROCESS_RESTART
        ) {
            tracker.startNewObservationWindow(nowMillis)
            _estimation.value = tracker.estimate(nowMillis)
        }
    }

    @Synchronized
    fun onDeviceDisconnected(nowMillis: Long = System.currentTimeMillis()) {
        markInterruption(InterruptionKind.DEVICE_DISCONNECTED, nowMillis)
    }

    fun setTrackingRunning(running: Boolean) {
        _tracking.value = _tracking.value.copy(running = running)
    }

    fun setTrackingDesired(desired: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, desired).apply()
        _tracking.value = _tracking.value.copy(desired = desired)
    }

    companion object {
        const val TRACKING_PREFS = "battery_tracking_service"
        const val KEY_ENABLED = "enabled"

        @Volatile
        private var instance: BatteryRepository? = null

        fun get(context: Context): BatteryRepository =
            instance ?: synchronized(this) {
                instance ?: BatteryRepository(context).also { instance = it }
            }
    }
}
