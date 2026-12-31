package com.onehora.connect.mind

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.AudioManager
import android.media.AudioFocusRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class MindMode(val title: String, val subtitle: String) {
    FOCUS("Concentración", "Trabajo profundo, lectura y estudio"),
    ADHD_FOCUS("TDAH · Estímulo", "Prueba una textura rítmica más presente"),
    SLEEP("Dormir", "Paisajes sonoros suaves y continuos"),
    RELAX("Relajarse", "Bajar el ritmo sin quedarse dormido"),
    MEDITATE("Meditar", "Un fondo tranquilo para tu práctica")
}

enum class MindActivity(val title: String, val mode: MindMode) {
    DEEP_WORK("Trabajo profundo", MindMode.FOCUS),
    STUDY("Estudiar", MindMode.FOCUS),
    READING("Lectura", MindMode.FOCUS),
    CREATIVE("Creatividad", MindMode.FOCUS),
    ADHD_STEADY("Estímulo moderado", MindMode.ADHD_FOCUS),
    ADHD_STRONG("Estímulo intenso", MindMode.ADHD_FOCUS),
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
    val intensity: Float = 0.08f,
    val volume: Float = 0.35f,
    val error: String? = null
)

/**
 * Streams deterministic, locally generated colored-noise signals to Android AudioTrack.
 * It does not claim clinical treatment, EEG entrainment or a calibrated sound-pressure level.
 */
class MindAudioEngine private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val prefs = appContext.getSharedPreferences("mind_audio_preferences", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val initialNoise = runCatching {
        NoiseColor.valueOf(prefs.getString(KEY_NOISE_COLOR, NoiseColor.PINK.name) ?: NoiseColor.PINK.name)
    }.getOrDefault(NoiseColor.PINK)
    private val mutableState = MutableStateFlow(MindPlaybackState(noiseColor = initialNoise))
    val state: StateFlow<MindPlaybackState> = mutableState.asStateFlow()

    private var track: AudioTrack? = null
    @Volatile private var rendering = false
    @Volatile private var paused = false
    private var renderThread: Thread? = null
    private var timerJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    @Synchronized
    fun selectMode(mode: MindMode) {
        if (rendering) stop()
        val activity = MindActivity.values().first { it.mode == mode }
        mutableState.value = mutableState.value.copy(
            mode = mode, activity = activity, isPlaying = false, isPaused = false, remainingMillis = null
        )
    }

    @Synchronized
    fun selectActivity(activity: MindActivity) {
        if (rendering) stop()
        mutableState.value = mutableState.value.copy(
            mode = activity.mode, activity = activity, isPlaying = false, isPaused = false, remainingMillis = null
        )
    }

    @Synchronized
    fun selectNoiseColor(color: NoiseColor) {
        if (mutableState.value.noiseColor == color) return
        if (rendering) stop()
        prefs.edit().putString(KEY_NOISE_COLOR, color.name).apply()
        mutableState.value = mutableState.value.copy(
            noiseColor = color, isPlaying = false, isPaused = false, remainingMillis = null
        )
    }

    @Synchronized
    fun setDuration(minutes: Int) {
        if (rendering) return
        mutableState.value = mutableState.value.copy(durationMinutes = minutes.coerceIn(0, 240))
    }

    @Synchronized
    fun setIntensity(value: Float) {
        if (rendering) return
        mutableState.value = mutableState.value.copy(intensity = value.coerceIn(0f, 0.18f))
    }

    @Synchronized
    fun start(
        activity: MindActivity,
        noiseColor: NoiseColor,
        durationMinutes: Int,
        intensity: Float,
        volume: Float
    ): Boolean {
        stopInternal()
        val safeIntensity = intensity.coerceIn(0f, 0.18f)
        val safeVolume = volume.coerceIn(0.05f, 0.7f)
        val safeDuration = durationMinutes.coerceIn(0, 240)
        return try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()
            val minBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
            )
            require(minBytes > 0) { "Android no pudo preparar la salida de audio." }
            val created = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBytes * 2, 16_384))
                .build()
            require(created.state == AudioTrack.STATE_INITIALIZED) {
                "Android no pudo inicializar el reproductor."
            }
            created.setVolume(safeVolume)
            val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS -> stop()
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
                        AudioManager.AUDIOFOCUS_GAIN -> {
                            runCatching { track?.setVolume(safeVolume) }
                            resume()
                        }
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                            runCatching { track?.setVolume(safeVolume * 0.35f) }
                    }
                }.build()
            if (audioManager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                created.release()
                mutableState.value = mutableState.value.copy(
                    isPlaying = false, isPaused = false, error = "Otra aplicación está usando el audio."
                )
                return false
            }

            focusRequest = focus
            track = created
            created.play()
            rendering = true
            paused = false
            mutableState.value = mutableState.value.copy(
                isPlaying = true,
                isPaused = false,
                mode = activity.mode,
                activity = activity,
                noiseColor = noiseColor,
                durationMinutes = safeDuration,
                remainingMillis = if (safeDuration <= 0) null else safeDuration * 60_000L,
                intensity = safeIntensity,
                volume = safeVolume,
                error = null
            )
            renderThread = Thread({
                renderLoop(created, activity.mode, noiseColor, safeIntensity)
            }, "1Hora-ColoredNoise").apply {
                priority = Thread.NORM_PRIORITY
                start()
            }
            timerJob = if (safeDuration > 0) scope.launch {
                while (rendering && mutableState.value.remainingMillis != null) {
                    delay(1_000)
                    if (!paused && rendering) {
                        val left = (mutableState.value.remainingMillis ?: 0L) - 1_000L
                        mutableState.value = mutableState.value.copy(remainingMillis = left.coerceAtLeast(0L))
                        if (left <= 0L) stop()
                    }
                }
            } else null
            true
        } catch (error: Exception) {
            stopInternal()
            mutableState.value = mutableState.value.copy(
                isPlaying = false,
                isPaused = false,
                error = error.message ?: "No se pudo iniciar el audio."
            )
            false
        }
    }

    @Synchronized
    fun pause() {
        if (!rendering || paused) return
        paused = true
        runCatching { track?.pause() }
        mutableState.value = mutableState.value.copy(isPlaying = false, isPaused = true)
    }

    @Synchronized
    fun resume() {
        if (!rendering || !paused) return
        if (runCatching { track?.play() }.isSuccess) {
            paused = false
            mutableState.value = mutableState.value.copy(isPlaying = true, isPaused = false)
        }
    }

    @Synchronized
    fun setVolume(value: Float) {
        val safe = value.coerceIn(0.05f, 0.7f)
        runCatching { track?.setVolume(safe) }
        mutableState.value = mutableState.value.copy(volume = safe)
    }

    @Synchronized
    fun stop() {
        stopInternal()
        mutableState.value = mutableState.value.copy(
            isPlaying = false, isPaused = false, remainingMillis = null
        )
    }

    private fun stopInternal() {
        rendering = false
        paused = false
        timerJob?.cancel()
        timerJob = null
        runCatching { track?.pause() }
        runCatching { track?.flush() }
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
        renderThread?.interrupt()
        renderThread = null
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun renderLoop(output: AudioTrack, mode: MindMode, color: NoiseColor, intensity: Float) {
        val frames = 1_024
        val buffer = ShortArray(frames * CHANNELS)
        val generator = ColoredNoiseGenerator(color, SAMPLE_RATE, System.nanoTime().toInt())
        var frame = 0L
        while (rendering && !Thread.currentThread().isInterrupted) {
            if (paused) {
                try {
                    Thread.sleep(40)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }
            for (i in 0 until frames) {
                val t = frame.toDouble() / SAMPLE_RATE
                val modulation = if (mode == MindMode.ADHD_FOCUS) {
                    1.0 - intensity * (0.5 - 0.5 * sin(2.0 * PI * 16.0 * t))
                } else 1.0
                val sample = (generator.nextSample().toDouble() * modulation).coerceIn(-0.90, 0.90)
                val pcm = (sample * 26_000.0).toInt().coerceIn(-29_000, 29_000).toShort()
                buffer[i * CHANNELS] = pcm
                buffer[i * CHANNELS + 1] = pcm
                frame++
            }
            if (output.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING) < 0) {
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
        private const val KEY_NOISE_COLOR = "selected_noise_color"

        @Volatile
        private var instance: MindAudioEngine? = null

        fun get(context: Context): MindAudioEngine = instance ?: synchronized(this) {
            instance ?: MindAudioEngine(context).also { instance = it }
        }
    }
}
