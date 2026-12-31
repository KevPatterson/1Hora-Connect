package com.onehora.connect.mind

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.onehora.connect.MainActivity
import com.onehora.connect.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MindAudioService : Service() {
    private lateinit var engine: MindAudioEngine
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var finishWatcher: Job? = null

    override fun onCreate() {
        super.onCreate()
        engine = MindAudioEngine.get(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startPlayback(intent)
            ACTION_PAUSE -> {
                engine.pause()
                updateNotification()
            }
            ACTION_RESUME -> {
                engine.resume()
                updateNotification()
            }
            ACTION_STOP -> {
                engine.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startPlayback(intent: Intent) {
        val activity = runCatching {
            MindActivity.valueOf(intent.getStringExtra(EXTRA_ACTIVITY) ?: MindActivity.DEEP_WORK.name)
        }.getOrDefault(MindActivity.DEEP_WORK)
        val noiseColor = runCatching {
            NoiseColor.valueOf(intent.getStringExtra(EXTRA_NOISE_COLOR) ?: NoiseColor.PINK.name)
        }.getOrDefault(NoiseColor.PINK)
        val duration = intent.getIntExtra(EXTRA_DURATION, 25).coerceIn(0, 240)
        val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.35f).coerceIn(0.05f, 0.7f)

        // Android exige promover el servicio inmediatamente al tipo mediaPlayback.
        startForeground(NOTIFICATION_ID, buildNotification("Preparando audio…"))
        if (!engine.start(activity, noiseColor, duration, volume)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        updateNotification()
        finishWatcher?.cancel()
        finishWatcher = serviceScope.launch {
            engine.state.drop(1)
                .distinctUntilChangedBy { Triple(it.isPlaying, it.isPaused, it.noiseColor) }
                .collect { state ->
                    if (!state.isPlaying && !state.isPaused) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        cancel()
                    } else {
                        updateNotification()
                    }
                }
        }
    }

    private fun updateNotification() {
        val state = engine.state.value
        val label = if (state.isPaused) "En pausa · ${state.noiseColor.title}" else "Reproduciendo · ${state.noiseColor.title}"
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(label))
    }

    private fun buildNotification(message: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle("1Hora Mind Audio")
            .setContentText(message)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(
                0,
                if (engine.state.value.isPlaying) "Pausar" else "Continuar",
                servicePendingIntent(if (engine.state.value.isPlaying) ACTION_PAUSE else ACTION_RESUME)
            )
            .addAction(0, "Detener", servicePendingIntent(ACTION_STOP))
            .build()

    private fun servicePendingIntent(action: String) = PendingIntent.getService(
        this,
        action.hashCode(),
        Intent(this, MindAudioService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reproducción Mind Audio",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controles de reproducción de 1Hora Mind Audio"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        finishWatcher?.cancel()
        engine.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    companion object {
        private const val CHANNEL_ID = "mind_audio_playback"
        private const val NOTIFICATION_ID = 2120
        private const val ACTION_START = "com.onehora.connect.mind.START"
        private const val ACTION_PAUSE = "com.onehora.connect.mind.PAUSE"
        private const val ACTION_RESUME = "com.onehora.connect.mind.RESUME"
        private const val ACTION_STOP = "com.onehora.connect.mind.STOP"
        private const val EXTRA_ACTIVITY = "activity"
        private const val EXTRA_NOISE_COLOR = "noise_color"
        private const val EXTRA_DURATION = "duration"
        private const val EXTRA_VOLUME = "volume"

        fun start(context: Context, activity: MindActivity, noiseColor: NoiseColor, duration: Int, volume: Float) {
            val intent = Intent(context, MindAudioService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_ACTIVITY, activity.name)
                .putExtra(EXTRA_NOISE_COLOR, noiseColor.name)
                .putExtra(EXTRA_DURATION, duration)
                .putExtra(EXTRA_VOLUME, volume)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun pause(context: Context) = context.startService(Intent(context, MindAudioService::class.java).setAction(ACTION_PAUSE))
        fun resume(context: Context) = context.startService(Intent(context, MindAudioService::class.java).setAction(ACTION_RESUME))
        fun stop(context: Context) = context.startService(Intent(context, MindAudioService::class.java).setAction(ACTION_STOP))
    }
}
