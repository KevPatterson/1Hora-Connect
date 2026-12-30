package com.onehora.connect.battery

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.onehora.connect.R
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * User-enabled, visible foreground monitoring. Android requires an ongoing notification
 * because Bluetooth telemetry is collected while the app is not visible.
 */
class BatteryTrackingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var monitor: Aut212BluetoothMonitor
    private lateinit var tracker: BatteryAutonomyTracker
    private var monitoringStarted = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        monitor = Aut212BluetoothMonitor(applicationContext)
        tracker = BatteryAutonomyTracker(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            } else {
                0
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!monitoringStarted) {
            monitoringStarted = true
            monitor.start()
            serviceScope.launch {
                monitor.status.collect { status ->
                    val percent = status.batteryPercent ?: return@collect
                    val timestamp = status.batteryUpdatedAtMillis ?: return@collect
                    tracker.record(percent, timestamp)
                }
            }
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, true).apply()
        return START_STICKY
    }

    override fun onDestroy() {
        monitor.stop()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, false).apply()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Seguimiento de batería",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene la lectura de batería HFP de los AUT212 durante el seguimiento."
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("1Hora Connect · seguimiento activo")
            .setContentText("Registrando lecturas reales de batería de tus AUT212.")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    companion object {
        const val ACTION_STOP = "com.onehora.connect.action.STOP_BATTERY_TRACKING"
        const val PREFS = "battery_tracking_service"
        const val KEY_ENABLED = "enabled"
        private const val CHANNEL_ID = "aut212_battery_tracking"
        private const val NOTIFICATION_ID = 212
    }
}
