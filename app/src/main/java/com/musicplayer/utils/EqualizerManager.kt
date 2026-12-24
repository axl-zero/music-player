package com.musicplayer.utils

import android.media.audiofx.Equalizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ecualizador lazy / on-demand para Koda.
 * No inicializa hardware de audio innecesario hasta enlazarse a la sesión real
 * (ExoPlayer.audioSessionId) o ser activado por el usuario.
 */
class EqualizerManager(
    private val priority: Int = 0,
    audioSessionId: Int = 0
) {
    private var equalizer: Equalizer? = null

    var numberOfBands: Short = 0
        private set

    var bandLevelRange: ShortArray = shortArrayOf(-1500, 1500)
        private set

    private val _bandLevels = MutableStateFlow<Map<Short, Short>>(emptyMap())
    val bandLevels: StateFlow<Map<Short, Short>> = _bandLevels.asStateFlow()

    private val _isAvailable = MutableStateFlow(false)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        if (audioSessionId > 0) {
            attachToSession(audioSessionId)
        }
    }

    /** Enlaza el ecualizador al audioSessionId real de ExoPlayer de forma segura. */
    fun attachToSession(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) {
            _isAvailable.value = false
            _errorMessage.value = "Reproduce una canción para enlazar el ecualizador a la sesión de audio."
            return
        }
        try {
            val eq = Equalizer(priority, audioSessionId).apply { enabled = true }
            equalizer = eq
            numberOfBands = eq.numberOfBands
            bandLevelRange = eq.bandLevelRange
            _isAvailable.value = true
            _errorMessage.value = null
            loadCurrentLevels()
        } catch (e: Exception) {
            Log.w(TAG, "Ecualizador no disponible en este dispositivo", e)
            equalizer = null
            _isAvailable.value = false
            _errorMessage.value = "Ecualizador no disponible en este dispositivo."
        }
    }

    private fun loadCurrentLevels() {
        val levels = mutableMapOf<Short, Short>()
        equalizer?.let { eq ->
            for (i in 0 until numberOfBands) {
                levels[i.toShort()] = eq.getBandLevel(i.toShort())
            }
        }
        _bandLevels.value = levels
    }

    fun setBandLevel(band: Short, level: Short) {
        val eq = equalizer ?: return
        try {
            val clamped = level.toInt().coerceIn(bandLevelRange[0].toInt(), bandLevelRange[1].toInt()).toShort()
            eq.setBandLevel(band, clamped)
            val newLevels = _bandLevels.value.toMutableMap()
            newLevels[band] = clamped
            _bandLevels.value = newLevels
        } catch (e: Exception) {
            Log.w(TAG, "Error ajustando banda $band", e)
        }
    }

    fun getCenterFreq(band: Short): Int {
        return try {
            (equalizer?.getCenterFreq(band) ?: 0) / 1000
        } catch (_: Exception) {
            0
        }
    }

    fun applyPreset(presetName: String) {
        when (presetName) {
            "Flat" -> applyFlatPreset()
            "Rock" -> applyRockPreset()
            "Pop" -> applyPopPreset()
            "Jazz" -> applyJazzPreset()
            "Classical" -> applyClassicalPreset()
            "Bass Boost" -> applyBassBoostPreset()
        }
    }

    private fun applyFlatPreset() {
        for (i in 0 until numberOfBands) {
            setBandLevel(i.toShort(), 0)
        }
    }

    private fun applyRockPreset() {
        if (numberOfBands >= 5) {
            val max = bandLevelRange[1]
            val min = bandLevelRange[0]
            setBandLevel(0, (max * 0.6).toInt().toShort())
            setBandLevel(1, (max * 0.4).toInt().toShort())
            setBandLevel(2, (min * 0.2).toInt().toShort())
            setBandLevel(3, (max * 0.4).toInt().toShort())
            setBandLevel(4, (max * 0.6).toInt().toShort())
        }
    }

    private fun applyPopPreset() {
        if (numberOfBands >= 5) {
            val max = bandLevelRange[1]
            setBandLevel(0, (max * 0.2).toInt().toShort())
            setBandLevel(1, (max * 0.5).toInt().toShort())
            setBandLevel(2, (max * 0.6).toInt().toShort())
            setBandLevel(3, (max * 0.5).toInt().toShort())
            setBandLevel(4, (max * 0.2).toInt().toShort())
        }
    }

    private fun applyJazzPreset() {
        if (numberOfBands >= 5) {
            val max = bandLevelRange[1]
            setBandLevel(0, (max * 0.4).toInt().toShort())
            setBandLevel(1, (max * 0.3).toInt().toShort())
            setBandLevel(2, 0)
            setBandLevel(3, (max * 0.3).toInt().toShort())
            setBandLevel(4, (max * 0.4).toInt().toShort())
        }
    }

    private fun applyClassicalPreset() {
        if (numberOfBands >= 5) {
            val max = bandLevelRange[1]
            setBandLevel(0, (max * 0.5).toInt().toShort())
            setBandLevel(1, (max * 0.4).toInt().toShort())
            setBandLevel(2, (max * 0.3).toInt().toShort())
            setBandLevel(3, (max * 0.4).toInt().toShort())
            setBandLevel(4, (max * 0.5).toInt().toShort())
        }
    }

    private fun applyBassBoostPreset() {
        if (numberOfBands >= 5) {
            val max = bandLevelRange[1]
            setBandLevel(0, max)
            setBandLevel(1, (max * 0.8).toInt().toShort())
            setBandLevel(2, 0)
            setBandLevel(3, 0)
            setBandLevel(4, 0)
        }
    }

    fun release() {
        equalizer?.release()
        equalizer = null
        _isAvailable.value = false
    }

    private companion object {
        const val TAG = "KodaEqualizer"
    }
}
