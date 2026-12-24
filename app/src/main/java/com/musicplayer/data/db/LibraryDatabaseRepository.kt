package com.musicplayer.data.db

import android.content.Context
import android.net.Uri
import com.musicplayer.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Fachada sobre Room DB para caché instantánea, playlists editables/reordenables,
 * historial de reproducción y estadísticas locales.
 */
class LibraryDatabaseRepository(context: Context) {

    private val dao: KodaDao = KodaDatabase.getInstance(context).kodaDao()

    val playlistSummaries: Flow<List<PlaylistSummary>> = dao.observePlaylistSummaries()
    val recentHistory: Flow<List<PlayHistoryEntity>> = dao.observeRecentHistory(limit = 40)

    val listeningStats: Flow<ListeningStats> = combine(
        dao.observeTotalPlays(),
        dao.observeTotalDurationMs(),
        dao.observePlaysSince(System.currentTimeMillis() - THIRTY_DAYS_MS),
        dao.observeTopArtists(limit = 5)
    ) { plays, duration, last30, top ->
        ListeningStats(
            totalPlays = plays,
            totalDurationMs = duration,
            playsLast30Days = last30,
            topArtists = top
        )
    }

    suspend fun getCachedSongs(): List<Song> = withContext(Dispatchers.IO) {
        dao.getVisibleSongsOnce().map { it.toSong() }
    }

    suspend fun syncSongs(songs: List<Song>) = withContext(Dispatchers.IO) {
        dao.syncLibrary(songs.map { it.toEntity() })
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long =
        withContext(Dispatchers.IO) {
            dao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim(),
                    description = description.trim()
                )
            )
        }

    suspend fun updatePlaylist(playlistId: Long, name: String, description: String) =
        withContext(Dispatchers.IO) {
            dao.updatePlaylist(playlistId, name.trim(), description.trim())
        }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.removePlaylistAndRefs(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long): Boolean =
        withContext(Dispatchers.IO) {
            val nextPos = dao.getMaxPosition(playlistId) + 1
            val inserted = dao.insertPlaylistSong(
                PlaylistSongCrossRef(
                    playlistId = playlistId,
                    songId = songId,
                    position = nextPos
                )
            )
            inserted != -1L
        }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        withContext(Dispatchers.IO) {
            dao.removeSongFromPlaylist(playlistId, songId)
        }

    fun observePlaylistSongIds(playlistId: Long): Flow<List<Long>> =
        dao.observePlaylistRefs(playlistId).map { refs -> refs.map { it.songId } }

    suspend fun moveSongInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) =
        withContext(Dispatchers.IO) {
            val ids = dao.getPlaylistRefsOnce(playlistId).map { it.songId }.toMutableList()
            if (fromIndex !in ids.indices || toIndex !in ids.indices || fromIndex == toIndex) {
                return@withContext
            }
            val item = ids.removeAt(fromIndex)
            ids.add(toIndex, item)
            dao.savePlaylistOrder(playlistId, ids)
        }

    suspend fun recordPlay(song: Song) = withContext(Dispatchers.IO) {
        dao.insertPlayHistory(
            PlayHistoryEntity(
                songId = song.id,
                title = song.title,
                artist = song.artist,
                durationMs = song.duration
            )
        )
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearPlayHistory()
    }

    private fun Song.toEntity(): CachedSongEntity = CachedSongEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = duration,
        uriString = uri.toString(),
        albumArtUriString = albumArtUri?.toString(),
        path = path,
        folderPath = folderPath
    )

    private fun CachedSongEntity.toSong(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = duration,
        uri = Uri.parse(uriString),
        albumArtUri = albumArtUriString?.let { Uri.parse(it) },
        path = path,
        folderPath = folderPath
    )

    private companion object {
        const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
