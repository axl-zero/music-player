package com.musicplayer.utils

import com.musicplayer.data.model.Song

enum class Mood {
    CHILL, ACTIVE, INTENSE
}

/**
 * Generador heurístico ligero de mixes (por tiempo y estado de ánimo).
 * No usa modelos ML en memoria: opera instantáneamente sobre los metadatos locales.
 */
object SmartPlaylistHelper {

    fun generateTimeBasedPlaylist(allSongs: List<Song>, targetMinutes: Int): List<Song> {
        if (allSongs.isEmpty() || targetMinutes <= 0) return emptyList()
        val targetMillis = targetMinutes * 60_000L
        val marginMillis = 30_000L

        val playlist = mutableListOf<Song>()
        var currentDuration = 0L

        for (song in allSongs.shuffled()) {
            if (currentDuration + song.duration <= targetMillis + marginMillis) {
                playlist.add(song)
                currentDuration += song.duration
            }
            if (currentDuration >= targetMillis - 60_000L) {
                break
            }
        }
        return playlist
    }

    /**
     * Filtra por palabras clave asociadas al ánimo.
     * Solo añade canciones de relleno si las coincidencias son menores a [minSize].
     */
    fun generateMoodPlaylist(allSongs: List<Song>, mood: Mood, minSize: Int = 8): List<Song> {
        if (allSongs.isEmpty()) return emptyList()

        val keywords = when (mood) {
            Mood.CHILL -> listOf("acoustic", "piano", "live", "unplugged", "love", "slow", "easy", "ambient", "lofi", "chill")
            Mood.ACTIVE -> listOf("pop", "dance", "remix", "club", "mix", "feat", "dj", "upbeat", "summer", "hit")
            Mood.INTENSE -> listOf("rock", "metal", "hard", "punk", "bass", "trap", "power", "war", "fire", "thunder")
        }

        val matches = allSongs.filter { song ->
            keywords.any { k ->
                song.title.contains(k, ignoreCase = true) ||
                    song.artist.contains(k, ignoreCase = true) ||
                    song.album.contains(k, ignoreCase = true)
            }
        }

        val result = matches.toMutableList()
        if (result.size < minSize) {
            val needed = (minSize - result.size).coerceAtLeast(0)
            val remaining = allSongs.minus(matches.toSet()).shuffled()
            result.addAll(remaining.take(needed))
        }
        return result.shuffled()
    }
}
