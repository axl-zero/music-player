package com.musicplayer.data.recognition

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Capturador ligero de micrófono (mono PCM 16 kHz) con liberación segura en `finally`.
 * Solo se invoca cuando el usuario presiona "Identificar".
 */
object AudioCaptureHelper {

    const val SAMPLE_RATE_HZ = 16_000
    const val DEFAULT_DURATION_MS = 6_000L

    @SuppressLint("MissingPermission")
    suspend fun capture(
        durationMs: Long = DEFAULT_DURATION_MS,
        onAmplitude: (Float) -> Unit
    ): AudioSample = withContext(Dispatchers.IO) {
        val targetSamples = ((SAMPLE_RATE_HZ * durationMs) / 1000L).toInt()
        val minBufBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE_HZ / 2)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBufBytes * 2
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("No se pudo inicializar el micrófono.")
        }

        val collected = ShortArray(targetSamples)
        var totalRead = 0
        val chunk = ShortArray(1024)

        try {
            recorder.startRecording()
            while (totalRead < targetSamples && currentCoroutineContext().isActive) {
                val read = recorder.read(chunk, 0, chunk.size.coerceAtMost(targetSamples - totalRead))
                if (read > 0) {
                    System.arraycopy(chunk, 0, collected, totalRead, read)
                    totalRead += read

                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val v = chunk[i] / 32768.0
                        sumSq += v * v
                    }
                    val rms = (sqrt(sumSq / read) * 4.0).toFloat().coerceIn(0f, 1f)
                    onAmplitude(rms)
                } else if (read < 0) {
                    break
                }
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
            onAmplitude(0f)
        }

        val trimmed = if (totalRead == collected.size) collected else collected.copyOf(totalRead)
        AudioSample(
            pcm16 = trimmed,
            sampleRateHz = SAMPLE_RATE_HZ,
            durationMs = (trimmed.size * 1000L) / SAMPLE_RATE_HZ
        )
    }
}
