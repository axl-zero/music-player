package com.musicplayer.data.model

import android.net.Uri

/**
 * Modelo de datos que representa una canción
 * 
 * @param id Identificador único de la canción
 * @param title Título de la canción
 * @param artist Nombre del artista
 * @param album Nombre del álbum
 * @param duration Duración en milisegundos
 * @param uri URI del archivo de audio
 * @param albumArtUri URI de la portada del álbum (puede ser null)
 * @param path Ruta completa del archivo en el dispositivo
 * @param folderPath Ruta de la carpeta que contiene el archivo
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val albumArtUri: Uri? = null,
    val path: String,
    val folderPath: String
) {
    /**
     * Formatea la duración de milisegundos a formato MM:SS
     */
    fun getFormattedDuration(): String {
        val minutes = (duration / 1000) / 60
        val seconds = (duration / 1000) % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}
