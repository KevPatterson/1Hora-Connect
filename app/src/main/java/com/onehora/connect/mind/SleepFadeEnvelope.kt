package com.onehora.connect.mind

/** Pure envelope for a gentle end-of-session fade. It does not imply a sleep benefit. */
internal object SleepFadeEnvelope {
    const val DEFAULT_FADE_DURATION_MS = 60_000L

    fun multiplier(
        mode: MindMode,
        remainingMillis: Long,
        fadeDurationMillis: Long = DEFAULT_FADE_DURATION_MS
    ): Float {
        if (mode != MindMode.SLEEP || fadeDurationMillis <= 0L || remainingMillis > fadeDurationMillis) {
            return 1f
        }
        return (remainingMillis.toFloat() / fadeDurationMillis).coerceIn(0f, 1f)
    }
}
