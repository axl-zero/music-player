package com.musicplayer.utils

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modelo de una línea de letra sincronizada
 */
data class LyricLine(
    val timeMs: Long,
    val text: String
)

/**
 * Utilidad para buscar y parsear archivos de letras (.lrc)
 */
class LyricsParser {
    
    /**
     * Lee un archivo .lrc y retorna las líneas con tiempos
     */
    suspend fun parseLrcFile(file: File): List<LyricLine> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        
        val lines = mutableListOf<LyricLine>()
        
        try {
            file.readLines().forEach { line ->
                // Formato típico: [mm:ss.xx]Texto o [mm:ss]Texto
                val regex = """\[(\d{2}):(\d{2})(\.(\d{2,3}))?\](.*)""".toRegex()
                val match = regex.find(line)
                
                if (match != null) {
                    val (minutes, seconds, _, centiseconds, text) = match.destructured
                    
                    // Manejar centisegundos vacíos o nulos
                    val cs = if (centiseconds.isNotEmpty()) centiseconds.take(2).toLong() else 0L
                    
                    val timeMs = (minutes.toLong() * 60 * 1000) +
                                (seconds.toLong() * 1000) +
                                (cs * 10)
                    
                    if (text.trim().isNotEmpty()) {
                        lines.add(LyricLine(timeMs, text.trim()))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        lines.sortedBy { it.timeMs }
    }
    
    /**
     * Busca archivo .lrc para una canción
     * Debe estar en la misma carpeta con el mismo nombre
     * Ejemplo: cancion.mp3 -> cancion.lrc
     */
    suspend fun findLrcFile(songPath: String): File? = withContext(Dispatchers.IO) {
        try {
            val audioFile = File(songPath)
            val parentDir = audioFile.parentFile
            val nameWithoutExt = audioFile.nameWithoutExtension
            
            // Buscar archivo con extensión .lrc
            val lrcFile = File(parentDir, "$nameWithoutExt.lrc")
            if (lrcFile.exists()) return@withContext lrcFile
            
            // Intentar también en minúsculas/mayúsculas si no se encuentra exacto
            parentDir?.listFiles()?.find { 
                it.nameWithoutExtension.equals(nameWithoutExt, ignoreCase = true) && 
                it.extension.equals("lrc", ignoreCase = true)
            }
        } catch (e: Exception) {
            null
        }
    }
}
