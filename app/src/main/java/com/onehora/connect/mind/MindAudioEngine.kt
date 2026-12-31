package com.onehora.connect.mind

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MindMode(val title: String, val subtitle: String) {
    FOCUS("Concentración", "Trabajo profundo, lectura y estudio"),
    ADHD_FOCUS("Atención · TDAH", "Prueba ruido blanco, rosa u otro perfil que te resulte cómodo"),
    SLEEP("Dormir", "Paisajes sonoros suaves y sesiones con desvanecimiento"),
    RELAX("Relajarse", "Bajar el ritmo sin quedarse dormido"),
    MEDITATE("Meditar", "Un fondo tranquilo para tu práctica")
}

enum class MindActivity(val title: String, val mode: MindMode) {
    DEEP_WORK("Trabajo profundo", MindMode.FOCUS),
    STUDY("Estudiar", MindMode.FOCUS),
    READING("Lectura", MindMode.FOCUS),
    CREATIVE("Creatividad", MindMode.FOCUS),
    ADHD_STEADY("Atención sostenida", MindMode.ADHD_FOCUS),
    ADHD_STRONG("Tareas repetitivas", MindMode.ADHD_FOCUS),
    WIND_DOWN("Desconectar", MindMode.SLEEP),
    DEEP_SLEEP("Noche completa", MindMode.SLEEP),
    POWER_NAP("Siesta", MindMode.SLEEP),
    DESTRESS("Liberar tensión", MindMode.RELAX),
    RECHARGE("Recargar", MindMode.RELAX),
    CHILL("Calma", MindMode.RELAX),
    GUIDED_PREP("Preparar meditación", MindMode.MEDITATE),
    UNGUIDED("Meditación libre", MindMode.MEDITATE)
}

data class MindPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val mode: MindMode = MindMode.FOCUS,
    val activity: MindActivity = MindActivity.DEEP_WORK,
    val noiseColor: NoiseColor = NoiseColor.PINK,
    val durationMinutes: Int = 25,
    val remainingMillis: Long? = null,
    val volume: Float = 0.35f,
    val error: String? = null
)

/**
 * Streams locally generated colored noise through Android AudioTrack.
 * No clinical outcome, EEG entrainment or calibrated dB SPL is claimed.
 */
class MindAudioEngine private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val prefs = appContext.getSharedPreferences("mind_audio_preferences", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val initialMode = MindMode.FOCUS
    private val mutableState = MutableStateFlow(
        MindPlaybackState(noiseColor = preferredNoiseColor(initialMode))
    )
    val state: StateFlow<MindPlaybackState> = mutableState.asStateFlow()

    private var track: AudioTrack? = null
    @Volatile private var rendering = false
    @Volatile private var paused = false
    @Volatile private var focusDuckMultiplier = 1f
    @Volatile private var sleepFadeMultiplier = 1f
    @Volatile private var resumeAfterFocusGain = false
    private var renderThread: Thread? = null
    private var timerJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    private fun noisePreferenceKey(mode: MindMode) = "noise_color_${mode.name.lowercase()}"

    private fun preferredNoiseColor(mode: MindMode): NoiseColor = runCatching {
        NoiseColor.valueOf(prefs.getString(noisePreferenceKey(mode), NoiseColor.PINK.name) ?: NoiseColor.PINK.name)
    }.getOrDefault(NoiseColor.PINK)

    @Synchronized
    fun selectMode(mode: MindMode) {
        if (rendering) stop()
        val activity = MindActivity.values().first { it.mode == mode }
        mutableState.value = mutableState.value.copy(
            mode = mode,
            activity = activity,
            noiseColor = preferredNoiseColor(mode),
            isPlaying = false,
            isPaused = false,
            remainingMillis = null,
            error = null
        )
    }

    @Synchronized
    fun selectActivity(activity: MindActivity) {
        if (rendering) stop()
        mutableState.value = mutableState.value.copy(
            mode = activity.mode,
            activity = activity,
            noiseColor = preferredNoiseColor(activity.mode),
            isPlaying = false,
            isPaused = false,
            remainingMillis = null,
            error = null
        )
    }

    @Synchronized
    fun selectNoiseColor(color: NoiseColor) {
        val mode = mutableState.value.mode
        if (mutableState.value.noiseColor == color) return
        if (rendering) stop()
        prefs.edit().putString(noisePreferenceKey(mode), color.name).apply()
        mutableState.value = mutableState.value.copy(
            noiseColor = color,
            isPlaying = false,
            isPaused = false,
            remainingMillis = null,
            error = null
        )
    }

    @Synchronized
    fun setDuration(minutes: Int) {
        if (rendering) return
        mutableState.value = mutableState.value.copy(durationMinutes = minutes.coerceIn(0, 240))
    }

    @Synchronized
    fun start(
        activity: MindActivity,
        noiseColor: NoiseColor,
        durationMinutes: Int,
        volume: Float
    ): Boolean {
        stopInternal()
        val safeVolume = volume.coerceIn(0f, 0.7f)
        val safeDuration = durationMinutes.coerceIn(0, 240)
        return try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()
            val minBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            require(minBytes > 0) { "Android no pudo preparar la salida de audio." }

            val created = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBytes * 2, MIN_BUFFER_BYTES))
                .build()
            require(created.state == AudioTrack.STATE_INITIALIZED) {
                "Android no pudo inicializar el reproductor."
            }

            track = created
            focusDuckMultiplier = 1f
            sleepFadeMultiplier = 1f

            val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS -> stop()
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseForFocusLoss()
                        AudioManager.AUDIOFOCUS_GAIN -> {
                            focusDuckMultiplier = 1f
                            updateOutputGain()
                            if (resumeAfterFocusGain) resume()\n                        }
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                            focusDuckMultiplier = DUCK_MULTIPLIER
                            updateOutputGain()
                        }
                    }
                }
                .build()

            if (audioManager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                created.release()
                track = null
                mutableState.value = mutableState.value.copy(
                    isPlaying = false,
                    isPaused = false,
                    error = "No se pudo obtener el foco de audio."
                )
                return false
            }

            focusRequest = focus
            mutableState.value = mutableState.value.copy(
                isPlaying = true,
                isPaused = false,
                mode = activity.mode,
                activity = activity,
                noiseColor = noiseColor,
                durationMinutes = safeDuration,
                remainingMillis = if (safeDuration <= 0) null else safeDuration * 60_000L,
                volume = safeVolume,
                error = null
            )
            prefs.edit().putString(noisePreferenceKey(activity.mode), noiseColor.name).apply()
            updateOutputGain()
            created.play()
            rendering = true
            paused = false

            renderThread = Thread({
                renderLoop(created, noiseColor)
            }, "1Hora-ColoredNoise").apply {
                priority = Thread.NORM_PRIORITY
                start()
            }

            timerJob = if (safeDuration > 0) scope.launch {
                while (rendering && mutableState.value.remainingMillis != null) {
                    delay(1_000)
                    if (!paused && rendering) {
                        val left = ((mutableState.value.remainingMillis ?: 0L) - 1_000L).coerceAtLeast(0L)
                        mutableState.value = mutableState.value.copy(remainingMillis = left)
                        sleepFadeMultiplier = if (\n                            activity.mode == MindMode.SLEEP && left <= SLEEP_FADE_OUT_MS\n                        ) {\n                            (left.toFloat() / SLEEP_FADE_OUT_MS).coerceIn(0f, 1f)\n                        } else {\n                            1f\n                        }
                        updateOutputGain()
                        if (left == 0L) stop()
                    }
                }
            } else {
                null
            }
            true
        } catch (error: Exception) {
            stopInternal()
            mutableState.value = mutableState.value.copy(
                isPlaying = false,
                isPaused = false,
                remainingMillis = null,
                error = error.message ?: "No se pudo iniciar el audio."
            )
            false
        }
    }

    @Synchronized\n    fun pause() {\n        resumeAfterFocusGain = false\n        pauseInternal()\n    }\n\n    @Synchronized\n    private fun pauseForFocusLoss() {\n        if (!rendering || paused) return\n        resumeAfterFocusGain = true\n        pauseInternal()\n    }\n\n    private fun pauseInternal() {\n        if (!rendering || paused) return\n        paused = true\n        runCatching { track?.pause() }\n        mutableState.value = mutableState.value.copy(isPlaying = false, isPaused = true)\n    }

    @Synchronized
    fun resume() {\n        resumeAfterFocusGain = false\n        if (!rendering || !paused) return\n        if (runCatching { track?.play() }.isSuccess) {\n            paused = false
            mutableState.value = mutableState.value.copy(isPlaying = true, isPaused = false)
        }
    }

    @Synchronized
    fun setVolume(value: Float) {
        val safe = value.coerceIn(0f, 0.7f)
        mutableState.value = mutableState.value.copy(volume = safe)
        updateOutputGain()
    }

    private fun updateOutputGain() {
        val base = mutableState.value.volume
        val combined = (base * focusDuckMultiplier * sleepFadeMultiplier).coerceIn(0f, 1f)
        runCatching { track?.setVolume(combined) }
    }

    @Synchronized
    fun stop() {
        stopInternal()
        mutableState.value = mutableState.value.copy(
            isPlaying = false,
            isPaused = false,
            remainingMillis = null
        )
    }

    private fun stopInternal() {
        rendering = false
        paused = false
        focusDuckMultiplier = 1f
        sleepFadeMultiplier = 1f
        resumeAfterFocusGain = false
        timerJob?.cancel()
        timerJob = null
        val oldTrack = track
        track = null
        runCatching { oldTrack?.pause() }
        runCatching { oldTrack?.flush() }
        runCatching { oldTrack?.stop() }
        runCatching { oldTrack?.release() }
        renderThread?.interrupt()
        renderThread = null
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun renderLoop(output: AudioTrack, color: NoiseColor) {
        val frames = 1_024
        val buffer = ShortArray(frames * CHANNELS)
        val generator = ColoredNoiseGenerator(color, SAMPLE_RATE, System.nanoTime().toInt())
        while (rendering && !Thread.currentThread().isInterrupted) {
            if (paused) {
                try {
                    Thread.sleep(40)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }

            for (index in 0 until frames) {
                val sample = generator.nextSample().toDouble().coerceIn(-0.90, 0.90)
                val pcm = (sample * PCM_SCALE).toInt().coerceIn(-PCM_LIMIT, PCM_LIMIT).toShort()
                buffer[index * CHANNELS] = pcm
                buffer[index * CHANNELS + 1] = pcm
            }

            val written = output.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
            if (written < 0) {
                if (rendering) {
                    scope.launch {
                        stop()
                        mutableState.value = mutableState.value.copy(
                            error = "La salida de audio se interrumpió. Vuelve a iniciar la sesión."
                        )
                    }
                }
                break
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 48_000
        private const val CHANNELS = 2
        private const val MIN_BUFFER_BYTES = 16_384
        private const val PCM_SCALE = 26_000.0
        private const val PCM_LIMIT = 29_000
        private const val DUCK_MULTIPLIER = 0.35f
        private const val SLEEP_FADE_OUT_MS = 60_000L

        @Volatile
        private var instance: MindAudioEngine? = null

        fun get(context: Context): MindAudioEngine = instance ?: synchronized(this) {
            instance ?: MindAudioEngine(context).also { instance = it }
        }
    }
}
