package com.musicplayer.data.recognition

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Proveedores soportados por el Radar Musical de Koda (estilo Shazam).
 * Ambos permanecen inactivos (lazy) hasta que el usuario pulsa "Identificar".
 */
enum class RecognitionBackend(val label: String, val description: String) {
    ACOUSTID_OPEN(
        label = "AcoustID (abierto)",
        description = "Requiere módulo nativo Chromaprint/fpcalc (próximo paso NDK)"
    ),
    COMMERCIAL_AUDD(
        label = "AudD (HTTPS)",
        description = "Envía muestra WAV corta (6 s) usando tu propia API key"
    )
}

/**
 * Muestra PCM mono de 16 bits lista para análisis local o envío al proveedor activo.
 */
data class AudioSample(
    val pcm16: ShortArray,
    val sampleRateHz: Int = 16_000,
    val durationMs: Long = (pcm16.size * 1000L) / sampleRateHz.coerceAtLeast(1)
) {
    /** Energía RMS normalizada (0f..1f) para indicador visual y detección de silencio. */
    fun rmsNormalized(): Float {
        if (pcm16.isEmpty()) return 0f
        var sumSq = 0.0
        for (sample in pcm16) {
            val v = sample / 32768.0
            sumSq += v * v
        }
        val rms = sqrt(sumSq / pcm16.size)
        return (rms * 3.5).toFloat().coerceIn(0f, 1f)
    }

    /** Codifica la muestra como WAV PCM estándar (cabecera RIFF de 44 bytes). */
    fun toWavBytes(): ByteArray {
        val dataBytes = pcm16.size * 2
        val byteRate = sampleRateHz * 2
        val out = ByteArrayOutputStream(44 + dataBytes)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // Subchunk1Size PCM
            putShort(1) // AudioFormat PCM
            putShort(1) // Channels mono
            putInt(sampleRateHz)
            putInt(byteRate)
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }
        out.write(header.array())
        val pcmBuffer = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm16) {
            pcmBuffer.putShort(s)
        }
        out.write(pcmBuffer.array())
        return out.toByteArray()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioSample) return false
        return sampleRateHz == other.sampleRateHz &&
            durationMs == other.durationMs &&
            pcm16.contentEquals(other.pcm16)
    }

    override fun hashCode(): Int {
        var result = pcm16.contentHashCode()
        result = 31 * result + sampleRateHz
        result = 31 * result + durationMs.hashCode()
        return result
    }
}

sealed class RecognitionResult {
    data class Match(
        val title: String,
        val artist: String,
        val album: String? = null,
        val source: String
    ) : RecognitionResult()

    data class NoMatch(val source: String) : RecognitionResult()

    data class NeedsConfiguration(
        val providerName: String,
        val message: String
    ) : RecognitionResult()

    data class Error(val message: String) : RecognitionResult()
}

interface RecognitionProvider {
    val backend: RecognitionBackend
    val displayName: String
    suspend fun identify(sample: AudioSample, apiKey: String): RecognitionResult
}
