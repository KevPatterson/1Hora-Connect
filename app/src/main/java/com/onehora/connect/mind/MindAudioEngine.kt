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
    val durationMinutes: Int = 25,
    val remainingMillis: Long? = null,
    val intensity: Float = 0.08f,
    val volume: Float = 0.35f,
    val error: String? = null
)

/** Original procedural ambient audio generated locally; not a clinical treatment or validated neurostimulation. */
class MindAudioEngine private constructor(context: Context) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableState = MutableStateFlow(MindPlaybackState())
    val state: StateFlow<MindPlaybackState> = mutableState.asStateFlow()

    private var track: AudioTrack? = null
    @Volatile private var rendering = false
    @Volatile private var paused = false
    private var renderThread: Thread? = null
    private var timerJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    @Synchronized fun selectMode(mode: MindMode) {
        if (rendering) stopInternal()
        val activity = MindActivity.values().first { it.mode == mode }
        mutableState.value = mutableState.value.copy(mode = mode, activity = activity, isPlaying = false, isPaused = false, remainingMillis = null)
    }

    @Synchronized fun selectActivity(activity: MindActivity) {
        if (rendering) stopInternal()
        mutableState.value = mutableState.value.copy(mode = activity.mode, activity = activity, isPlaying = false, isPaused = false, remainingMillis = null)
    }

    @Synchronized fun setDuration(minutes: Int) {
        if (rendering) return
        mutableState.value = mutableState.value.copy(durationMinutes = minutes.coerceIn(0, 240))
    }

    @Synchronized fun setIntensity(value: Float) {
        if (rendering) return
        mutableState.value = mutableState.value.copy(intensity = value.coerceIn(0f, 0.18f))
    }

    @Synchronized fun start(activity: MindActivity, durationMinutes: Int, intensity: Float, volume: Float): Boolean {
        stopInternal()
        val mode = activity.mode
        val safeIntensity = intensity.coerceIn(0f, 0.18f)
        val safeVolume = volume.coerceIn(0.05f, 0.7f)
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
            val minBytes = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            require(minBytes > 0) { "Android no pudo preparar la salida de audio." }
            val created = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBytes * 2, 16_384))
                .build()
            require(created.state == AudioTrack.STATE_INITIALIZED) { "Android no pudo inicializar el reproductor." }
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
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> runCatching { track?.setVolume(safeVolume * 0.35f) }
                    }
                }.build()
            if (audioManager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                created.release()
                return false
            }
            focusRequest = focus
            created.play()
            track = created
            rendering = true
            paused = false
            mutableState.value = mutableState.value.copy(
                isPlaying = true, isPaused = false, mode = mode, activity = activity,
                durationMinutes = durationMinutes,
                remainingMillis = if (durationMinutes <= 0) null else durationMinutes * 60_000L,
                intensity = safeIntensity, volume = safeVolume, error = null
            )
            renderThread = Thread({ renderLoop(created, mode, safeIntensity) }, "1Hora-MindAudio")
                .apply { priority = Thread.NORM_PRIORITY; start() }
            timerJob = if (durationMinutes > 0) scope.launch {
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
            mutableState.value = mutableState.value.copy(isPlaying = false, isPaused = false, error = error.message ?: "No se pudo iniciar el audio.")
            false
        }
    }

    @Synchronized fun pause() {
        if (!rendering || paused) return
        paused = true
        runCatching { track?.pause() }
        mutableState.value = mutableState.value.copy(isPlaying = false, isPaused = true)
    }

    @Synchronized fun resume() {
        if (!rendering || !paused) return
        if (runCatching { track?.play() }.isSuccess) {
            paused = false
            mutableState.value = mutableState.value.copy(isPlaying = true, isPaused = false)
        }
    }

    @Synchronized fun setVolume(value: Float) {
        val safe = value.coerceIn(0.05f, 0.7f)
        runCatching { track?.setVolume(safe) }
        mutableState.value = mutableState.value.copy(volume = safe)
    }

    @Synchronized fun stop() {
        stopInternal()
        mutableState.value = mutableState.value.copy(isPlaying = false, isPaused = false, remainingMillis = null)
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

    private fun renderLoop(output: AudioTrack, mode: MindMode, intensity: Float) {
        val frames = 1_024
        val buffer = ShortArray(frames * 2)
        var frame = 0L
        var pink = 0.0
        var brown = 0.0
        var randomState = 0x13579BDF
        while (rendering && !Thread.currentThread().isInterrupted) {
            if (paused) {
                try { Thread.sleep(40) } catch (_: InterruptedException) { break }
                continue
            }
            for (i in 0 until frames) {
                val t = frame.toDouble() / SAMPLE_RATE
                randomState = randomState * 1_664_525 + 1_013_904_223
                val white = (((randomState ushr 8) and 0x00FFFFFF) / 8_388_607.5 - 1.0)
                pink = pink * 0.985 + white * 0.015
                brown = (brown + white * 0.0025).coerceIn(-0.8, 0.8)
                val root = when ((t / 12.0).toInt() % 4) {
                    0 -> 110.0; 1 -> 98.0; 2 -> 130.81; else -> 87.31
                }
                val pad = sin(2.0 * PI * root * t) * 0.42 +
                    sin(2.0 * PI * root * 1.25 * t) * 0.22 +
                    sin(2.0 * PI * root * 1.5 * t) * 0.18 +
                    sin(2.0 * PI * root * 2.0 * t) * 0.08
                val slowBreath = 0.78 + 0.22 * sin(2.0 * PI * 0.085 * t)
                val texture = when (mode) {
                    MindMode.SLEEP -> brown * 0.20
                    MindMode.RELAX -> pink * 0.10
                    MindMode.MEDITATE -> pink * 0.025
                    else -> pink * 0.035
                }
                val padLevel = when (mode) {
                    MindMode.SLEEP -> 0.10; MindMode.RELAX -> 0.13
                    MindMode.MEDITATE -> 0.12; else -> 0.16
                }
                val modulation = if (mode == MindMode.ADHD_FOCUS) {
                    1.0 - intensity * (0.5 - 0.5 * sin(2.0 * PI * 16.0 * t))
                } else slowBreath
                val sample = (pad * padLevel * modulation + texture).coerceIn(-0.85, 0.85)
                val pcm = (sample * 24_000.0).toInt().coerceIn(-32_000, 32_000).toShort()
                buffer[i * 2] = pcm
                buffer[i * 2 + 1] = pcm
                frame++
            }
            if (output.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING) < 0) break
        }
    }

    companion object {
        private const val SAMPLE_RATE = 48_000
        @Volatile private var instance: MindAudioEngine? = null
        fun get(context: Context): MindAudioEngine = instance ?: synchronized(this) {
            instance ?: MindAudioEngine(context).also { instance = it }
        }
    }
}
