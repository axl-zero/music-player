package com.musicplayer.utils

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musicplayer.data.model.Song
import com.musicplayer.service.MusicService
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
                _shuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = controller.repeatMode
                setupPlayerListener(controller)

                // Aplicar cola pendiente si el usuario pulsó antes de conectar
                pendingRequest?.let { (songs, index) ->
                    pendingRequest = null
                    applyPlaylist(controller, songs, index)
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
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateCurrentSong()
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

        val controller = mediaController
        if (controller == null) {
            // Guardar para reproducir automáticamente al terminar de conectar
            pendingRequest = songs to safeIndex
            return
        }
        applyPlaylist(controller, songs, safeIndex)
    }

    private fun applyPlaylist(controller: MediaController, songs: List<Song>, startIndex: Int) {
        val mediaItems = songs.map { song ->
            MediaItem.Builder()
                .setUri(song.uri)
                .setMediaId(song.id.toString())
                .build()
        }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        updateCurrentSong()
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

    fun release() {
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
