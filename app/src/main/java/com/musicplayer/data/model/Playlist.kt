package com.musicplayer.data.model

/**
 * Modelo que representa una lista de reproducción
 * 
 * @param id Identificador único de la playlist
 * @param name Nombre de la playlist
 * @param songs Lista de canciones en la playlist
 * @param createdAt Timestamp de creación
 */
data class Playlist(
    val id: Long,
    val name: String,
    val songs: List<Song> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Obtiene la duración total de la playlist
     */
    fun getTotalDuration(): Long {
        return songs.sumOf { it.duration }
    }
    
    /**
     * Obtiene el número de canciones
     */
    fun getSongCount(): Int = songs.size
}
