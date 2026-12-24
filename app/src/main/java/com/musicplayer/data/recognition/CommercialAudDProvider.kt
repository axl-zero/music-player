package com.musicplayer.data.recognition

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Proveedor HTTPS opcional compatible con AudD (https://api.audd.io/).
 * Usa únicamente `HttpURLConnection` (cero dependencias pesadas extra).
 */
class CommercialAudDProvider : RecognitionProvider {
    override val backend: RecognitionBackend = RecognitionBackend.COMMERCIAL_AUDD
    override val displayName: String = "AudD (HTTPS)"

    override suspend fun identify(sample: AudioSample, apiKey: String): RecognitionResult =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext RecognitionResult.NeedsConfiguration(
                    providerName = displayName,
                    message = "Audio capturado (${sample.durationMs / 1000.0}s). Agrega tu API key de AudD en Ajustes → Radar Musical para consultar coincidencias en línea."
                )
            }
            if (sample.pcm16.isEmpty()) {
                return@withContext RecognitionResult.Error("No se capturó audio válido.")
            }

            val wavBytes = sample.toWavBytes()
            val boundary = "----KodaRadar${UUID.randomUUID()}"
            val url = URL("https://api.audd.io/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            try {
                DataOutputStream(conn.outputStream).use { out ->
                    // api_token
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"api_token\"\r\n\r\n")
                    out.writeBytes("${apiKey.trim()}\r\n")

                    // file WAV
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"sample.wav\"\r\n")
                    out.writeBytes("Content-Type: audio/wav\r\n\r\n")
                    out.write(wavBytes)
                    out.writeBytes("\r\n--$boundary--\r\n")
                    out.flush()
                }

                val code = conn.responseCode
                val body = if (code in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }

                if (code !in 200..299) {
                    return@withContext RecognitionResult.Error("Error HTTP $code al consultar AudD.")
                }

                parseAudDResponse(body)
            } catch (e: Exception) {
                RecognitionResult.Error(e.localizedMessage ?: "No se pudo conectar con AudD.")
            } finally {
                conn.disconnect()
            }
        }

    internal fun parseAudDResponse(jsonText: String): RecognitionResult {
        val root = JSONObject(jsonText)
        val status = root.optString("status")
        if (status != "success") {
            val errObj = root.optJSONObject("error")
            val msg = errObj?.optString("error_message").orEmpty().ifBlank { "Respuesta inválida de AudD." }
            return RecognitionResult.Error(msg)
        }
        val resultObj = root.optJSONObject("result")
            ?: return RecognitionResult.NoMatch(displayName)
        val title = resultObj.optString("title")
        val artist = resultObj.optString("artist")
        if (title.isBlank()) {
            return RecognitionResult.NoMatch(displayName)
        }
        val album = resultObj.optString("album").takeIf { it.isNotBlank() }
        return RecognitionResult.Match(
            title = title,
            artist = artist.ifBlank { "Artista desconocido" },
            album = album,
            source = displayName
        )
    }
}
