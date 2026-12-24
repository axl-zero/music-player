package com.musicplayer.data.recognition

/**
 * Conector abierto para AcoustID / Chromaprint.
 *
 * Para no inflar el APK base ni cargar binarios nativos al inicio, el generador de
 * huellas Chromaprint (`libchromaprint` / Rust NDK) vive como módulo opcional futuro.
 * Mientras no esté compilado en el dispositivo, informa honestamente el estado real.
 */
class AcoustIdProvider : RecognitionProvider {
    override val backend: RecognitionBackend = RecognitionBackend.ACOUSTID_OPEN
    override val displayName: String = "AcoustID (Chromaprint)"

    override suspend fun identify(sample: AudioSample, apiKey: String): RecognitionResult {
        if (sample.pcm16.isEmpty()) {
            return RecognitionResult.Error("No se capturó audio válido.")
        }
        val extra = if (apiKey.isBlank()) {
            "Además necesitarás una clave gratuita de AcoustID en Ajustes → Radar Musical."
        } else {
            "Tu clave de AcoustID ya está guardada para enlazar el motor nativo."
        }
        return RecognitionResult.NeedsConfiguration(
            providerName = displayName,
            message = "Audio capturado (${sample.durationMs / 1000.0}s). El backend abierto Chromaprint requiere el módulo nativo fpcalc (NDK/Rust) que se activará como descarga opcional. $extra Puedes cambiar a AudD (HTTPS) para identificar ahora."
        )
    }
}
