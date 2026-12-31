package com.onehora.connect

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.onehora.connect.battery.BatteryRepository
import com.onehora.connect.battery.InterruptionKind
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor
import com.onehora.connect.bluetooth.Aut212Event
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Recolector único de eventos Bluetooth del proceso; evita collectors duplicados en UI y servicio. */
class OneHoraApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createLowBatteryChannel()
        val repository = BatteryRepository.get(this)
        val monitor = Aut212BluetoothMonitor.shared(this)
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        appScope.launch {
            monitor.events.collect { event ->
                when (event) {
                    is Aut212Event.BatteryReading -> {
                        repository.recordBattery(event.percent, event.timestampMillis)
                        maybeNotifyLowBattery(event.percent, prefs)
                    }
                    Aut212Event.DeviceDisconnected ->
                        repository.onDeviceDisconnected(System.currentTimeMillis())
                }
            }
        }
    }

    private fun maybeNotifyLowBattery(percent: Int, prefs: android.content.SharedPreferences) {
        val threshold = when {
            percent <= 10 -> 10
            percent <= 20 -> 20
            else -> null
        }
        val lastBucket = prefs.getInt(KEY_LAST_LOW_BUCKET, -1)
        if (threshold == null) {
            // Batería recuperada por encima del umbral: permite avisar en una futura bajada.
            if (lastBucket != -1) prefs.edit().putInt(KEY_LAST_LOW_BUCKET, -1).apply()
            return
        }
        if (lastBucket == threshold) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val title = if (threshold <= 10) "Batería muy baja" else "Batería baja"
        val text = "Los AUT212 reportaron $percent% de batería."
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, LOW_BATTERY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        NotificationManagerCompat.from(this).notify(LOW_BATTERY_NOTIFICATION_ID, notification)
        prefs.edit().putInt(KEY_LAST_LOW_BUCKET, threshold).apply()
    }

    private fun createLowBatteryChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            LOW_BATTERY_CHANNEL_ID,
            "Batería baja",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos cuando la batería reportada por los AUT212 es baja."
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val LOW_BATTERY_CHANNEL_ID = "aut212_low_battery"
        const val LOW_BATTERY_NOTIFICATION_ID = 2001
        const val PREFS = "battery_alerts_v1"
        const val KEY_LAST_LOW_BUCKET = "last_low_bucket"
    }
}
