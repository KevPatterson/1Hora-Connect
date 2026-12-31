package com.onehora.connect.audio

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reproduce un tono corto por la salida de audio activa del tel?fono.
 * Si los AUT212 est?n conectados como salida, el tono se oir? en ellos.
 * No env?a comandos propietarios al auricular.
 */
class EarbudFinder {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile
    private var toneGenerator: ToneGenerator? = null
    private val lock = Any()

    @Synchronized
    fun start(): Boolean {
        if (_isPlaying.value) return true
        val generator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        }.getOrNull() ?: return false
        val started = runCatching {
            // Tono intermitente; el usuario puede detenerlo manualmente.
            generator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 120000)
        }.getOrDefault(false)
        if (!started) {
            runCatching { generator.release() }
            return false
        }
        synchronized(lock) {
            toneGenerator = generator
            _isPlaying.value = true
        }
        return true
    }

    @Synchronized
    fun stop() {
        val generator = synchronized(lock) {
            val current = toneGenerator
            toneGenerator = null
            _isPlaying.value = false
            current
        }
        if (generator != null) {
            runCatching { generator.stopTone() }
            runCatching { generator.release() }
        }
    }
}
