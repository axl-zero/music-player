package com.musicplayer.utils

import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modelo de una línea de letra sincronizada (.lrc)
 */
data class LyricLine(
    val timeMs: Long,
    val text: String
)

/**
 * Parser de letras .lrc compatible con archivos locales, streams SAF y respuestas LRCLIB.
 */
class LyricsParser {

    companion object {
        private val LRC_LINE_REGEX = """\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?\](.*)""".toRegex()

        /** Parsea contenido LRC puro (testeable en JVM sin dependencias Android). */
        fun parseLrcContent(content: String): List<LyricLine> {
            val lines = mutableListOf<LyricLine>()
            content.lineSequence().forEach { rawLine ->
                val match = LRC_LINE_REGEX.find(rawLine) ?: return@forEach
                val (minutes, seconds, fraction, text) = match.destructured
                val cleanText = text.trim()
                if (cleanText.isEmpty()) return@forEach

                val millisFraction = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.take(3).toLong()
                }

                val timeMs = (minutes.toLong() * 60_000L) + (seconds.toLong() * 1_000L) + millisFraction
                lines.add(LyricLine(timeMs, cleanText))
            }
            return lines.sortedBy { it.timeMs }
        }
    }

    suspend fun parseLrcStream(inputStream: InputStream): List<LyricLine> = withContext(Dispatchers.IO) {
        try {
            inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                parseLrcContent(reader.readText())
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun parseLrcFile(file: File): List<LyricLine> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        try {
            parseLrcContent(file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun findLrcFile(songPath: String): File? = withContext(Dispatchers.IO) {
        try {
            val audioFile = File(songPath)
            val parentDir = audioFile.parentFile ?: return@withContext null
            val nameWithoutExt = audioFile.nameWithoutExtension

            val lrcFile = File(parentDir, "$nameWithoutExt.lrc")
            if (lrcFile.exists()) return@withContext lrcFile

            parentDir.listFiles()?.find {
                it.nameWithoutExtension.equals(nameWithoutExt, ignoreCase = true) &&
                    it.extension.equals("lrc", ignoreCase = true)
            }
        } catch (_: Exception) {
            null
        }
    }
}
