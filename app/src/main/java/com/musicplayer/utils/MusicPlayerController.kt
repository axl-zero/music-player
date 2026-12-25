package com.musicplayer.utils

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musicplayer.data.model.Song
import com.musicplayer.service.MusicService
import com.musicplayer.widget.KodaWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Controlador del reproductor Koda.
 * Corrige la carrera de inicialización del MediaController (M-02),
 * añade shuffle/repeat reales en Media3 y protege duraciones C.TIME_UNSET (M-11).
 */
class MusicPlayerController(private val context: Context) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingRequest: Pair<List<Song>, Int>? = null
    private var pendingRestore: Pair<Song, Long>? = null
    private var lastRecordedSongId: Long? = null

    /** Callback opcional para registrar historial real en Room DB. */
    var onSongPlayed: ((Song) -> Unit)? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _playlist = MutableStateFlow<List<Song>>(emptyList())
    val playlist: StateFlow<List<Song>> = _playlist.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var fadeJob: Job? = null
    private var crossfadeSeconds: Int = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun initialize() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicService::class.java)
        )

        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                _connectionError.value = null
                _isReady.value = true
                _isPlaying.value = controller.isPlaying
                _shuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = controller.repeatMode
                setupPlayerListener(controller)

                // Aplicar cola pendiente o restaurar última pista pausada
                pendingRequest?.let { (songs, index) ->
                    pendingRequest = null
                    pendingRestore = null
                    applyPlaylist(controller, songs, index)
                } ?: pendingRestore?.let { (song, posMs) ->
                    pendingRestore = null
                    applyRestoredTrack(controller, song, posMs)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error conectando MediaController", e)
                _connectionError.value = e.localizedMessage ?: "No se pudo conectar el reproductor"
                _isReady.value = false
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                syncWidgetState()
                if (isPlaying) {
                    notifySongPlayedIfNeeded(_currentSong.value)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateCurrentSong()
                if (_isPlaying.value) {
                    notifySongPlayedIfNeeded(_currentSong.value)
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleEnabled.value = shuffleModeEnabled
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = repeatMode
            }
        })
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(songs.indices)
        _playlist.value = songs
        _currentIndex.value = safeIndex
        _currentSong.value = songs[safeIndex]
        lastRecordedSongId = null

        val controller = mediaController
        if (controller == null) {
            // Guardar para reproducir automáticamente al terminar de conectar
            pendingRequest = songs to safeIndex
            pendingRestore = null
            return
        }
        applyPlaylist(controller, songs, safeIndex)
    }

    /**
     * Restaura la última canción reproducida (O07) en pausa para que el usuario
     * reanude exactamente donde se quedó al pulsar Play.
     */
    fun restoreLastTrack(song: Song, positionMs: Long) {
        if (_currentSong.value != null) return
        _playlist.value = listOf(song)
        _currentIndex.value = 0
        _currentSong.value = song
        _currentPosition.value = positionMs.coerceAtLeast(0L)

        val controller = mediaController
        if (controller == null) {
            pendingRestore = song to positionMs.coerceAtLeast(0L)
            return
        }
        applyRestoredTrack(controller, song, positionMs.coerceAtLeast(0L))
    }

    private fun applyRestoredTrack(controller: MediaController, song: Song, positionMs: Long) {
        // No interrumpir si MusicService ya está reproduciendo (p. ej. iniciado en frío desde el widget)
        if (controller.mediaItemCount > 0) {
            _isPlaying.value = controller.isPlaying
            return
        }
        val item = song.toMediaItem()
        controller.setMediaItems(listOf(item), 0, positionMs.coerceAtLeast(0L))
        controller.playWhenReady = false
        controller.prepare()
        syncWidgetState()
    }

    /** M08: Inserta una canción para sonar justo después de la actual. */
    fun playNext(song: Song) {
        val currentList = _playlist.value.toMutableList()
        if (currentList.isEmpty()) {
            setPlaylist(listOf(song), 0)
            return
        }
        val insertIndex = (_currentIndex.value + 1).coerceIn(0, currentList.size)
        currentList.add(insertIndex, song)
        _playlist.value = currentList

        val item = MediaItem.Builder()
            .setUri(song.uri)
            .setMediaId(song.id.toString())
            .build()
        mediaController?.addMediaItem(insertIndex, item)
    }

    /** M08: Añade una canción al final de la cola actual. */
    fun addToQueue(song: Song) {
        val currentList = _playlist.value.toMutableList()
        if (currentList.isEmpty()) {
            setPlaylist(listOf(song), 0)
            return
        }
        currentList.add(song)
        _playlist.value = currentList

        val item = MediaItem.Builder()
            .setUri(song.uri)
            .setMediaId(song.id.toString())
            .build()
        mediaController?.addMediaItem(item)
    }

    private fun notifySongPlayedIfNeeded(song: Song?) {
        if (song == null) return
        if (lastRecordedSongId != song.id) {
            lastRecordedSongId = song.id
            onSongPlayed?.invoke(song)
        }
    }

    private fun applyPlaylist(controller: MediaController, songs: List<Song>, startIndex: Int) {
        val mediaItems = songs.map { song ->
            song.toMediaItem()
        }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        updateCurrentSong()
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setUri(uri)
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()

    private fun syncWidgetState() {
        val song = _currentSong.value ?: return
        KodaWidgetProvider.updateState(
            context = context,
            title = song.title,
            artist = song.artist,
            isPlaying = _isPlaying.value
        )
    }

    fun playPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun playSong(index: Int) {
        if (index in _playlist.value.indices) {
            _currentIndex.value = index
            _currentSong.value = _playlist.value[index]
            mediaController?.seekToDefaultPosition(index)
            mediaController?.play()
        }
    }

    fun toggleShuffle() {
        val next = !_shuffleEnabled.value
        _shuffleEnabled.value = next
        mediaController?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = next
        mediaController?.repeatMode = next
    }

    fun skipToNext() {
        mediaController?.seekToNext()
        updateCurrentSong()
    }

    fun skipToPrevious() {
        mediaController?.seekToPrevious()
        updateCurrentSong()
    }

    fun seekTo(position: Long) {
        val safePos = position.coerceAtLeast(0L)
        mediaController?.seekTo(safePos)
        _currentPosition.value = safePos
    }

    fun getCurrentPosition(): Long {
        val pos = mediaController?.currentPosition ?: 0L
        return if (pos < 0L) 0L else pos
    }

    fun getDuration(): Long {
        val duration = mediaController?.duration ?: C.TIME_UNSET
        return if (duration == C.TIME_UNSET || duration <= 0L) 0L else duration
    }

    private fun updateCurrentSong() {
        val index = mediaController?.currentMediaItemIndex ?: _currentIndex.value
        if (index in _playlist.value.indices) {
            _currentIndex.value = index
            _currentSong.value = _playlist.value[index]
            syncWidgetState()
        }
    }

    fun setSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes > 0) {
            sleepTimerJob = scope.launch {
                delay(minutes * 60 * 1000L)
                mediaController?.pause()
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    /** Configura transición suave de volumen (M10) sin duplicar ExoPlayer en RAM. */
    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 12)
        if (crossfadeSeconds == 0) {
            fadeJob?.cancel()
            mediaController?.volume = 1f
        } else {
            restartCrossfadeMonitor()
        }
    }

    private fun restartCrossfadeMonitor() {
        fadeJob?.cancel()
        if (crossfadeSeconds <= 0) {
            mediaController?.volume = 1f
            return
        }
        fadeJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller == null || !controller.isPlaying) {
                    delay(400L)
                    continue
                }
                val dur = controller.duration
                val pos = controller.currentPosition
                val fadeMs = crossfadeSeconds * 1000L
                val targetVol = when {
                    dur == C.TIME_UNSET || dur <= fadeMs * 2 -> 1f
                    pos < fadeMs -> (pos.toFloat() / fadeMs).coerceIn(0.15f, 1f)
                    dur - pos < fadeMs -> ((dur - pos).toFloat() / fadeMs).coerceIn(0.15f, 1f)
                    else -> 1f
                }
                if (kotlin.math.abs(controller.volume - targetVol) > 0.02f) {
                    controller.volume = targetVol
                }
                delay(120L)
            }
        }
    }

    fun release() {
        fadeJob?.cancel()
        fadeJob = null
        cancelSleepTimer()
        scope.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        _isReady.value = false
    }

    private companion object {
        const val TAG = "KodaPlayerController"
    }
}
