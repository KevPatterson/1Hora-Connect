package com.onehora.connect.audio

/**
 * Preset de ecualización creado por el usuario. Los niveles y frecuencias describen la
 * implementación Equalizer que el teléfono expuso al guardarlo; no son una calibración AUT212.
 */
data class EqSavedPreset(
    val id: String,
    val name: String,
    val centerFrequenciesHz: List<Int>,
    val levelsMb: List<Int>,
    val createdAtMillis: Long
)
