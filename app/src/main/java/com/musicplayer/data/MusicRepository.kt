package com.musicplayer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.musicplayer.data.model.MusicFolder
import com.musicplayer.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repositorio que maneja el acceso a la música local del dispositivo
 * Escanea y obtiene todas las canciones usando MediaStore
 */
class MusicRepository(private val context: Context) {

    /**
     * Escanea y obtiene todas las canciones del dispositivo
     * Usa MediaStore API para acceder a los archivos de audio
     */
    suspend fun getAllSongs(minDurationMs: Long = 45_000L): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        
        // Definir las columnas que queremos obtener
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID
        )
        
        // Filtro configurable desde Ajustes (evita notas de voz cortas si > 0)
        val safeMin = minDurationMs.coerceAtLeast(0L)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= $safeMin"
        
        // Ordenar por título
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        
        // En Android < 10, MediaProvider intenta generar miniaturas en albumthumbs y lanza
        // SecurityException sin WRITE_EXTERNAL_STORAGE. Consultamos solo rutas ya existentes.
        val legacyAlbumArtMap = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            loadLegacyAlbumArtMap()
        } else {
            emptyMap()
        }

        // Consultar MediaStore
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            // Obtener índices de las columnas
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            
            // Iterar sobre todos los resultados
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn) ?: "Unknown"
                val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                val album = cursor.getString(albumColumn) ?: "Unknown Album"
                val duration = cursor.getLong(durationColumn)
                val path = cursor.getString(dataColumn)
                val albumId = cursor.getLong(albumIdColumn)
                
                // Construir URI del archivo de audio
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                
                // Construir URI segura de la portada del álbum
                val albumArtUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    )
                } else {
                    legacyAlbumArtMap[albumId]
                }
                
                // Obtener la carpeta del archivo
                val file = File(path)
                val folderPath = file.parent ?: ""
                
                // Crear objeto Song y agregarlo a la lista
                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        uri = contentUri,
                        albumArtUri = albumArtUri,
                        path = path,
                        folderPath = folderPath
                    )
                )
            }
        }
        
        songs
    }

    @Suppress("DEPRECATION")
    private fun loadLegacyAlbumArtMap(): Map<Long, Uri> {
        val result = mutableMapOf<Long, Uri>()
        val projection = arrayOf(
            MediaStore.Audio.Albums._ID,
            MediaStore.Audio.Albums.ALBUM_ART
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums._ID)
                val artCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums.ALBUM_ART)
                while (cursor.moveToNext()) {
                    val artPath = cursor.getString(artCol)
                    if (!artPath.isNullOrBlank()) {
                        val file = File(artPath)
                        if (file.exists() && file.canRead()) {
                            result[cursor.getLong(idCol)] = Uri.fromFile(file)
                        }
                    }
                }
            }
        }
        return result
    }
    
    /**
     * Obtiene todas las carpetas que contienen música
     */
    /**
     * Obtiene todas las carpetas que contienen música
     * @param existingSongs Lista de canciones ya cargada (opcional) para evitar re-escanear
     */
    suspend fun getMusicFolders(existingSongs: List<Song>? = null): List<MusicFolder> = withContext(Dispatchers.IO) {
        // Usar las canciones pasadas o escanear si es nulo
        val songs = existingSongs ?: getAllSongs()
        val folderMap = mutableMapOf<String, MutableList<Song>>()
        
        // Agrupar canciones por carpeta
        songs.forEach { song ->
            val folderPath = song.folderPath
            if (!folderMap.containsKey(folderPath)) {
                folderMap[folderPath] = mutableListOf()
            }
            folderMap[folderPath]?.add(song)
        }
        
        // Convertir a lista de MusicFolder
        folderMap.map { (path, songs) ->
            val folderName = File(path).name
            MusicFolder(
                path = path,
                name = folderName,
                songCount = songs.size,
                songs = songs
            )
        }.sortedBy { it.name }
    }
    
    /**
     * Busca canciones por título, artista o álbum
     */
    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        val allSongs = getAllSongs()
        allSongs.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.artist.contains(query, ignoreCase = true) ||
            it.album.contains(query, ignoreCase = true)
        }
    }
}
