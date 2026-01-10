package com.musicplayer.utils

import com.musicplayer.data.model.Song
import kotlin.random.Random

enum class Mood {
    CHILL, ACTIVE, INTENSE
}

/**
 * Cerebro para generar listas de reproducción inteligentes
 */
object SmartPlaylistHelper {

    /**
     * Genera una playlist basada en el tiempo disponible
     * Algoritmo aproximado para llenar el tiempo exacto
     */
    fun generateTimeBasedPlaylist(allSongs: List<Song>, targetMinutes: Int): List<Song> {
        val targetMillis = targetMinutes * 60 * 1000L
        val marginMillis = 30 * 1000L // Margen de error de 30 segundos
        
        val playlist = mutableListOf<Song>()
        var currentDuration = 0L
        
        // Barajamos para que siempre sea diferente
        val pool = allSongs.shuffled()
        
        for (song in pool) {
            // Si la canción cabe en el tiempo restante
            if (currentDuration + song.duration <= targetMillis + marginMillis) {
                playlist.add(song)
                currentDuration += song.duration
            }
            
            // Si ya estamos muy cerca del objetivo (diferencia menor a 1 min), paramos
            if (currentDuration >= targetMillis - (60000)) {
                break
            }
        }
        
        return playlist
    }

    /**
     * Genera una playlist basada en el estado de ánimo (Heurística simple)
     * Analiza títulos y artistas buscando palabras clave
     */
    fun generateMoodPlaylist(allSongs: List<Song>, mood: Mood): List<Song> {
        // En una app real usaríamos análisis de audio (FFT/BPM), pero es muy pesado.
        // Aquí usamos una heurística inteligente basada en metadatos y aleatoriedad.
        
        val keywords = when (mood) {
            Mood.CHILL -> listOf("acoustic", "piano", "live", "unplugged", "love", "slow", "easy", "ambient", "lofi", "chill")
            Mood.ACTIVE -> listOf("pop", "dance", "remix", "club", "mix", "feat", "dj", "upbeat", "summer", "hit")
            Mood.INTENSE -> listOf("rock", "metal", "hard", "punk", "bass", "trap", "power", "war", "fire", "thunder")
        }

        // 1. Buscar coincidencias directas
        val heavyMatches = allSongs.filter { song ->
            keywords.any { k -> 
                song.title.contains(k, ignoreCase = true) || 
                song.artist.contains(k, ignoreCase = true) ||
                song.album.contains(k, ignoreCase = true)
            }
        }

        // 2. Rellenar con canciones aleatorias si no hay suficientes
        // (Para asegurar que la playlist tenga contenido)
        val result = heavyMatches.toMutableList()
        val remaining = allSongs.minus(heavyMatches.toSet()).shuffled()
        
        // Agregar algunas random para descubrir música (simulando "IA")
        result.addAll(remaining.take(10))
        
        return result.shuffled()
    }
}
