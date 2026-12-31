package com.onehora.connect.audio

import android.content.Context
import android.media.audiofx.Equalizer
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBandState(
    val index: Int,
    val centerHz: Int,
    val levelMb: Int
)

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val profile: EqProfile = EqProfile.FLAT,
    val bands: List<EqBandState> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val headroomEnabled: Boolean = false,
    val headroomReductionMb: Int = 0,
    val savedPresets: List<EqSavedPreset> = emptyList(),
    val reason: String? = null
)

/**
 * Ecualizador local basado en android.media.audiofx.Equalizer sobre la sesión de salida
 * global (sesión 0). Modifica el audio en Android; no escribe la DSP interna de los AUT212.
 * Algunos fabricantes o rutas (por ejemplo audio Bluetooth con offload) pueden ignorarlo.
 */
class LocalEqualizer private constructor(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(EqState(savedPresets = readSavedPresets()))
    val state: StateFlow<EqState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var minLevelMb = -1500
    private var maxLevelMb = 1500
    private var centerFrequencies: List<Int> = emptyList()

    init {
        restore()
    }

    /** Reintenta abrir el efecto si la sesión de audio no estaba disponible al iniciar. */
    @Synchronized
    fun retry(): Boolean {
        if (equalizer != null) return true
        restore()
        return _state.value.available
    }

    @Synchronized
    fun setEnabled(enabled: Boolean): Boolean {
        val effect = equalizer ?: return false
        val applied = runCatching { effect.enabled = enabled }.isSuccess
        if (!applied) return false
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _state.value = _state.value.copy(enabled = enabled)
        return true
    }

    @Synchronized
    fun selectProfile(profile: EqProfile): Boolean {
        val effect = equalizer ?: return false
        val levels = if (profile == EqProfile.MANUAL) {
            _state.value.bands.map { it.levelMb }
        } else {
            centerFrequencies.map { EqCurves.levelMb(profile, it, minLevelMb, maxLevelMb) }
        }
        val headroomEnabled = _state.value.headroomEnabled
        if (!applyLevels(effect, levels, headroomEnabled)) return false
        prefs.edit()
            .putString(KEY_PROFILE, profile.name)
            .remove(KEY_CUSTOM_LEVELS)
            .apply()
        _state.value = _state.value.copy(
            profile = profile,
            bands = centerFrequencies.mapIndexed { index, hz ->
                EqBandState(index, hz, levels[index])
            },
            headroomReductionMb = EqCurves.headroomReductionMb(levels, headroomEnabled)
        )
        return true
    }

    @Synchronized
    fun setBandLevel(index: Int, levelMb: Int): Boolean {
        val effect = equalizer ?: return false
        val current = _state.value.bands
        if (index !in current.indices) return false
        val clamped = levelMb.coerceIn(minLevelMb, maxLevelMb)
        val updated = current.map { band ->
            if (band.index == index) band.copy(levelMb = clamped) else band
        }
        if (!applyLevels(effect, updated.map { it.levelMb }, _state.value.headroomEnabled)) {
            return false
        }
        prefs.edit()
            .putString(KEY_PROFILE, EqProfile.MANUAL.name)
            .putString(KEY_CUSTOM_LEVELS, updated.joinToString(",") { it.levelMb.toString() })
            .apply()
        _state.value = _state.value.copy(
            profile = EqProfile.MANUAL,
            bands = updated,
            headroomReductionMb = EqCurves.headroomReductionMb(
                updated.map { it.levelMb },
                _state.value.headroomEnabled
            )
        )
        return true
    }

    @Synchronized
    fun savePreset(name: String): Boolean {
        val cleanName = name.trim().take(MAX_PRESET_NAME_LENGTH)
        val currentBands = _state.value.bands
        if (cleanName.isBlank() || currentBands.isEmpty()) return false

        val existing = readSavedPresets()
        val matching = existing.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
        val preset = EqSavedPreset(
            id = matching?.id ?: UUID.randomUUID().toString(),
            name = cleanName,
            centerFrequenciesHz = currentBands.map { it.centerHz },
            levelsMb = currentBands.map { it.levelMb },
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = (existing.filterNot { it.id == preset.id } + preset).takeLast(MAX_SAVED_PRESETS)
        if (!persistSavedPresets(updated)) return false
        _state.value = _state.value.copy(savedPresets = updated)
        return true
    }

    @Synchronized
    fun applySavedPreset(id: String): Boolean {
        val effect = equalizer ?: return false
        val preset = _state.value.savedPresets.firstOrNull { it.id == id } ?: return false
        // No adivinamos cómo trasladar un preset entre ecualizadores con bandas diferentes.
        if (preset.centerFrequenciesHz != centerFrequencies || preset.levelsMb.size != centerFrequencies.size) {
            return false
        }
        val levels = preset.levelsMb.map { it.coerceIn(minLevelMb, maxLevelMb) }
        if (!applyLevels(effect, levels, _state.value.headroomEnabled)) return false
        prefs.edit()
            .putString(KEY_PROFILE, EqProfile.MANUAL.name)
            .putString(KEY_CUSTOM_LEVELS, levels.joinToString(","))
            .apply()
        _state.value = _state.value.copy(
            profile = EqProfile.MANUAL,
            bands = centerFrequencies.mapIndexed { index, hz ->
                EqBandState(index, hz, levels[index])
            },
            headroomReductionMb = EqCurves.headroomReductionMb(levels, _state.value.headroomEnabled)
        )
        return true
    }

    @Synchronized
    fun deleteSavedPreset(id: String): Boolean {
        val updated = readSavedPresets().filterNot { it.id == id }
        if (!persistSavedPresets(updated)) return false
        _state.value = _state.value.copy(savedPresets = updated)
        return true
    }

    private fun readSavedPresets(): List<EqSavedPreset> =
        runCatching {
            val json = prefs.getString(KEY_SAVED_PRESETS, null) ?: return emptyList()
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val frequenciesJson = item.optJSONArray("frequenciesHz") ?: continue
                    val levelsJson = item.optJSONArray("levelsMb") ?: continue
                    val frequencies = (0 until frequenciesJson.length()).map { frequenciesJson.optInt(it, -1) }
                    val levels = (0 until levelsJson.length()).map { levelsJson.optInt(it, Int.MIN_VALUE) }
                    val id = item.optString("id").trim()
                    val name = item.optString("name").trim().take(MAX_PRESET_NAME_LENGTH)
                    if (
                        id.isNotBlank() && name.isNotBlank() &&
                        frequencies.isNotEmpty() && frequencies.size == levels.size &&
                        frequencies.all { it > 0 } && levels.none { it == Int.MIN_VALUE }
                    ) {
                        add(
                            EqSavedPreset(
                                id = id,
                                name = name,
                                centerFrequenciesHz = frequencies,
                                levelsMb = levels,
                                createdAtMillis = item.optLong("createdAtMillis", 0L)
                            )
                        )
                    }
                }
            }.takeLast(MAX_SAVED_PRESETS)
        }.getOrDefault(emptyList())

    private fun persistSavedPresets(presets: List<EqSavedPreset>): Boolean =
        runCatching {
            val array = JSONArray()
            presets.takeLast(MAX_SAVED_PRESETS).forEach { preset ->
                val frequencies = JSONArray().apply {
                    preset.centerFrequenciesHz.forEach { put(it) }
                }
                val levels = JSONArray().apply {
                    preset.levelsMb.forEach { put(it) }
                }
                array.put(
                    JSONObject()
                        .put("id", preset.id)
                        .put("name", preset.name.take(MAX_PRESET_NAME_LENGTH))
                        .put("frequenciesHz", frequencies)
                        .put("levelsMb", levels)
                        .put("createdAtMillis", preset.createdAtMillis)
                )
            }
            prefs.edit().putString(KEY_SAVED_PRESETS, array.toString()).commit()
        }.getOrDefault(false)

    @Synchronized
    fun setHeadroomEnabled(enabled: Boolean): Boolean {
        val effect = equalizer ?: return false
        val requestedLevels = _state.value.bands.map { it.levelMb }
        if (!applyLevels(effect, requestedLevels, enabled)) return false
        prefs.edit().putBoolean(KEY_HEADROOM, enabled).apply()
        _state.value = _state.value.copy(
            headroomEnabled = enabled,
            headroomReductionMb = EqCurves.headroomReductionMb(requestedLevels, enabled)
        )
        return true
    }

    private fun restore() {
        val effect = openEffect()
        if (effect == null) {
            _state.value = EqState(
                available = false,
                savedPresets = readSavedPresets(),
                reason = "Android no expuso un ecualizador global en esta sesión de audio."
            )
            return
        }
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val headroomEnabled = prefs.getBoolean(KEY_HEADROOM, false)
        val profile = runCatching {
            EqProfile.valueOf(prefs.getString(KEY_PROFILE, EqProfile.FLAT.name) ?: EqProfile.FLAT.name)
        }.getOrDefault(EqProfile.FLAT)
        val savedCustom = prefs.getString(KEY_CUSTOM_LEVELS, null)
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
        val levels = if (profile == EqProfile.MANUAL && savedCustom?.size == centerFrequencies.size) {
            savedCustom.map { it.coerceIn(minLevelMb, maxLevelMb) }
        } else {
            centerFrequencies.map { EqCurves.levelMb(profile, it, minLevelMb, maxLevelMb) }
        }
        val restored = runCatching {
            effect.enabled = enabled
            applyLevels(effect, levels, headroomEnabled)
        }.getOrDefault(false)
        if (!restored) {
            releaseEffect()
            _state.value = EqState(
                available = false,
                savedPresets = readSavedPresets(),
                reason = "El sistema de audio rechazó los parámetros del ecualizador."
            )
            return
        }
        _state.value = EqState(
            available = true,
            enabled = enabled,
            profile = if (profile == EqProfile.MANUAL && savedCustom?.size != centerFrequencies.size) {
                EqProfile.FLAT
            } else {
                profile
            },
            bands = centerFrequencies.mapIndexed { index, hz ->
                EqBandState(index, hz, levels[index])
            },
            minLevelMb = minLevelMb,
            maxLevelMb = maxLevelMb,
            headroomEnabled = headroomEnabled,
            headroomReductionMb = EqCurves.headroomReductionMb(levels, headroomEnabled),
            savedPresets = readSavedPresets(),
            reason = null
        )
    }

    private fun openEffect(): Equalizer? {
        equalizer?.let { return it }
        return runCatching {
            val effect = Equalizer(0, 0)
            val count = effect.numberOfBands.toInt()
            if (count <= 0) {
                effect.release()
                return null
            }
            val range = effect.bandLevelRange
            minLevelMb = range[0].toInt()
            maxLevelMb = range[1].toInt()
            centerFrequencies = (0 until count).map { index ->
                (effect.getCenterFreq(index.toShort()) / 1000).coerceAtLeast(1)
            }
            equalizer = effect
            effect
        }.getOrNull()
    }

    private fun applyLevels(
        effect: Equalizer,
        levels: List<Int>,
        headroomEnabled: Boolean
    ): Boolean {
        if (levels.size != centerFrequencies.size) return false
        val effectiveLevels = EqCurves.applyHeadroom(
            levels = levels,
            minLevelMb = minLevelMb,
            maxLevelMb = maxLevelMb,
            enabled = headroomEnabled
        )
        return runCatching {
            effectiveLevels.forEachIndexed { index, level ->
                effect.setBandLevel(index.toShort(), level.toShort())
            }
        }.isSuccess
    }

    private fun releaseEffect() {
        equalizer?.let { effect -> runCatching { effect.release() } }
        equalizer = null
    }

    companion object {
        private const val PREFS_NAME = "local_equalizer_v1"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_PROFILE = "profile"
        private const val KEY_CUSTOM_LEVELS = "custom_levels"
        private const val KEY_HEADROOM = "headroom_enabled"
        private const val KEY_SAVED_PRESETS = "saved_presets"
        private const val MAX_SAVED_PRESETS = 20
        private const val MAX_PRESET_NAME_LENGTH = 32

        @Volatile
        private var instance: LocalEqualizer? = null

        fun get(context: Context): LocalEqualizer =
            instance ?: synchronized(this) {
                instance ?: LocalEqualizer(context).also { instance = it }
            }
    }
}
