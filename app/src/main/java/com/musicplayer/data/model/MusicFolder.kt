package com.musicplayer.data.model

/**
 * Modelo que representa una carpeta con música
 * 
 * @param path Ruta completa de la carpeta
 * @param name Nombre de la carpeta
 * @param songCount Número de canciones en la carpeta
 * @param songs Lista de canciones en la carpeta
 */
data class MusicFolder(
    val path: String,
    val name: String,
    val songCount: Int,
    val songs: List<Song> = emptyList()
)
