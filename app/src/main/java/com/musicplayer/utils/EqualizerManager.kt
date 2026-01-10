package com.musicplayer.utils

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Maneja el ecualizador de audio del dispositivo
 */
class EqualizerManager(priority: Int = 0, audioSessionId: Int = 0) {
    
    private var equalizer: Equalizer? = null
    
    // Número de bandas (frecuencias ajustables)
    var numberOfBands: Short = 0
        private set
    
    // Rango de ajuste (en mili-decibeles)
    var bandLevelRange: ShortArray = shortArrayOf(0, 0)
        private set
    
    // Estados de cada banda
    private val _bandLevels = MutableStateFlow<Map<Short, Short>>(emptyMap())
    val bandLevels: StateFlow<Map<Short, Short>> = _bandLevels
    
    init {
        try {
            // Inicializar ecualizador (0 = global mix, útil si no tenemos el session ID específico aún)
            equalizer = Equalizer(priority, audioSessionId).apply {
                enabled = true
            }
            numberOfBands = equalizer?.numberOfBands ?: 0
            bandLevelRange = equalizer?.bandLevelRange ?: shortArrayOf(-1500, 1500)
            
            loadCurrentLevels()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Carga los niveles actuales del ecualizador
     */
    private fun loadCurrentLevels() {
        val levels = mutableMapOf<Short, Short>()
        equalizer?.let { eq ->
            for (i in 0 until numberOfBands) {
                levels[i.toShort()] = eq.getBandLevel(i.toShort())
            }
        }
        _bandLevels.value = levels
    }
    
    /**
     * Ajusta una banda específica
     * @param band Número de banda (0 a numberOfBands-1)
     * @param level Nivel en mili-decibeles
     */
    fun setBandLevel(band: Short, level: Short) {
        try {
            equalizer?.setBandLevel(band, level)
            val newLevels = _bandLevels.value.toMutableMap()
            newLevels[band] = level
            _bandLevels.value = newLevels
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Obtiene la frecuencia central de una banda en Hz
     */
    fun getCenterFreq(band: Short): Int {
        return (equalizer?.getCenterFreq(band) ?: 0) / 1000
    }
    
    /**
     * Aplica un preset predefinido
     */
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
            // Forma de V: Bajos altos, medios bajos, agudos altos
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
            // Enfatizar medios y vocales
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
            // Solo graves al máximo
            setBandLevel(0, max)
            setBandLevel(1, (max * 0.8).toInt().toShort())
            setBandLevel(2, 0)
            setBandLevel(3, 0)
            setBandLevel(4, 0)
        }
    }
    
    /**
     * Libera recursos del ecualizador
     */
    fun release() {
        equalizer?.release()
        equalizer = null
    }
}
