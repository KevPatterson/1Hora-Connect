package com.onehora.connect.battery

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.onehora.connect.MainActivity
import com.onehora.connect.R
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor

/**
 * Seguimiento opcional en segundo plano con notificación persistente. Solo mantiene vivo el
 * monitor HFP compartido; la grabación de lecturas la realiza el recolector único de la app.
 */
class BatteryTrackingService : Service() {
    private lateinit var monitor: Aut212BluetoothMonitor
    private lateinit var repository: BatteryRepository
    private var holdsMonitorClient = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        monitor = Aut212BluetoothMonitor.shared(applicationContext)
        repository = BatteryRepository.get(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            repository.setTrackingDesired(false)
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }
        if (!hasBluetoothConnectPermission()) {
            repository.setTrackingRunning(false)
            repository.setTrackingDesired(false)
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }
        val notification = buildNotification()
        val foregroundStarted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        if (!foregroundStarted) {
            repository.setTrackingRunning(false)
            repository.setTrackingDesired(false)
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }
        repository.setTrackingRunning(true)
        repository.setTrackingDesired(true)
        if (!holdsMonitorClient) {
            holdsMonitorClient = monitor.start()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (holdsMonitorClient) {
            monitor.stop()
            holdsMonitorClient = false
        }
        repository.setTrackingRunning(false)
        repository.setTrackingDesired(false)
        if (!monitor.isActive()) {
            repository.markInterruption(InterruptionKind.SERVICE_STOPPED, System.currentTimeMillis())
        }
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun stopForegroundAndSelf() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun hasBluetoothConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    private fun createNotificationChannel() {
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

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, BatteryTrackingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle("Seguimiento de batería activo")
            .setContentText("Registrando lecturas HFP reales de tus AUT212.")
            .setContentIntent(openIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(R.drawable.ic_stat_tracking, "Detener", stopIntent)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.onehora.connect.action.STOP_BATTERY_TRACKING"
        private const val CHANNEL_ID = "aut212_battery_tracking"
        private const val NOTIFICATION_ID = 212
        private const val REQUEST_OPEN = 210
        private const val REQUEST_STOP = 211

        /** Inicia el servicio solo desde un contexto permitido y revierte el estado lógico si falla. */
        fun start(context: Context): Boolean {
            val repository = BatteryRepository.get(context)
            return try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, BatteryTrackingService::class.java)
                )
                repository.setTrackingDesired(true)
                true
            } catch (error: RuntimeException) {
                repository.setTrackingDesired(false)
                false
            }
        }

        /** Pide al servicio en ejecución que se detenga limpiamente mediante su acción explícita. */
        fun stop(context: Context) {
            val repository = BatteryRepository.get(context)
            val requested = runCatching {
                context.startService(
                    Intent(context, BatteryTrackingService::class.java).setAction(ACTION_STOP)
                )
            }.isSuccess
            if (!requested) {
                repository.setTrackingDesired(false)
                repository.setTrackingRunning(false)
            }
        }
    }
}
