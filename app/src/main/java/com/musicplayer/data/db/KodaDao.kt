package com.musicplayer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KodaDao {

    // === Caché de biblioteca ===
    @Query("SELECT * FROM cached_songs WHERE isHidden = 0 ORDER BY title COLLATE NOCASE ASC")
    fun observeVisibleSongs(): Flow<List<CachedSongEntity>>

    @Query("SELECT * FROM cached_songs WHERE isHidden = 0 ORDER BY title COLLATE NOCASE ASC")
    suspend fun getVisibleSongsOnce(): List<CachedSongEntity>

    @Query("SELECT id FROM cached_songs WHERE isHidden = 1")
    suspend fun getHiddenSongIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<CachedSongEntity>)

    @Query("DELETE FROM cached_songs WHERE id NOT IN (:validIds)")
    suspend fun deleteMissingSongs(validIds: List<Long>)

    @Query("DELETE FROM cached_songs")
    suspend fun clearAllCachedSongs()

    @Query("UPDATE cached_songs SET isHidden = :hidden WHERE id = :songId")
    suspend fun setSongHidden(songId: Long, hidden: Boolean)

    @Transaction
    suspend fun syncLibrary(songs: List<CachedSongEntity>) {
        if (songs.isEmpty()) {
            clearAllCachedSongs()
            return
        }
        val hiddenIds = getHiddenSongIds().toSet()
        val merged = songs.map { it.copy(isHidden = hiddenIds.contains(it.id)) }
        upsertSongs(merged)
        deleteMissingSongs(songs.map { it.id })
    }

    // === Playlists ===
    @Query(
        """
        SELECT p.id, p.name, p.description, p.createdAt,
               COUNT(ps.songId) AS songCount
        FROM playlists p
        LEFT JOIN playlist_songs ps ON p.id = ps.playlistId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylistSummaries(): Flow<List<PlaylistSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :playlistId")
    suspend fun updatePlaylist(playlistId: Long, name: String, description: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun deletePlaylistRefs(playlistId: Long)

    @Transaction
    suspend fun removePlaylistAndRefs(playlistId: Long) {
        deletePlaylistRefs(playlistId)
        deletePlaylist(playlistId)
    }

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef): Long

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistRefs(playlistId: Long): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistRefsOnce(playlistId: Long): List<PlaylistSongCrossRef>

    @Query("UPDATE playlist_songs SET position = :position WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun updateSongPosition(playlistId: Long, songId: Long, position: Int)

    @Transaction
    suspend fun savePlaylistOrder(playlistId: Long, orderedSongIds: List<Long>) {
        orderedSongIds.forEachIndexed { index, songId ->
            updateSongPosition(playlistId, songId, index)
        }
    }

    // === Historial y estadísticas ===
    @Insert
    suspend fun insertPlayHistory(entry: PlayHistoryEntity)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int = 40): Flow<List<PlayHistoryEntity>>

    @Query("SELECT COUNT(*) FROM play_history")
    fun observeTotalPlays(): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationMs), 0) FROM play_history")
    fun observeTotalDurationMs(): Flow<Long>

    @Query("SELECT COUNT(*) FROM play_history WHERE playedAt >= :sinceMs")
    fun observePlaysSince(sinceMs: Long): Flow<Int>

    @Query(
        """
        SELECT artist, COUNT(*) AS plays, COALESCE(SUM(durationMs), 0) AS totalDurationMs
        FROM play_history
        GROUP BY artist
        ORDER BY plays DESC, totalDurationMs DESC
        LIMIT :limit
        """
    )
    fun observeTopArtists(limit: Int = 5): Flow<List<TopArtistStat>>

    @Query("DELETE FROM play_history")
    suspend fun clearPlayHistory()
}
