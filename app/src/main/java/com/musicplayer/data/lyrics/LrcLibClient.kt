package com.musicplayer.data.lyrics

import com.musicplayer.utils.LyricLine
import com.musicplayer.utils.LyricsParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class LyricsFetchResult(
    val lines: List<LyricLine>,
    val source: String
)

/**
 * Cliente HTTP ultraligero (sin Retrofit/OkHttp, 0 bytes extra en APK) para LRCLIB.
 * Solo se invoca bajo demanda cuando el usuario abre Letras y hay conexión Wi-Fi/datos.
 */
object LrcLibClient {
    private const val BASE_URL = "https://lrclib.net/api/get"

    suspend fun fetchSyncedLyrics(
        title: String,
        artist: String,
        durationMs: Long
    ): LyricsFetchResult? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanTitle = URLEncoder.encode(title.trim(), "UTF-8")
            val cleanArtist = URLEncoder.encode(artist.trim(), "UTF-8")
            val durationSec = (durationMs / 1000L).coerceAtLeast(0L)
            val url = URL("$BASE_URL?track_name=$cleanTitle&artist_name=$cleanArtist&duration=$durationSec")

            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("User-Agent", "KodaMusicPlayer/2.0 (Android)")
            }

            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val synced = json.optString("syncedLyrics", "")
            if (synced.isNotBlank()) {
                val parsed = LyricsParser.parseLrcContent(synced)
                if (parsed.isNotEmpty()) {
                    return@withContext LyricsFetchResult(parsed, "LRCLIB (sincronizada)")
                }
            }

            val plain = json.optString("plainLyrics", "")
            if (plain.isNotBlank()) {
                val plainLines = plain.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { idx, text -> LyricLine(timeMs = idx * 4_000L, text = text) }
                    .toList()
                return@withContext LyricsFetchResult(plainLines, "LRCLIB (texto)")
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
