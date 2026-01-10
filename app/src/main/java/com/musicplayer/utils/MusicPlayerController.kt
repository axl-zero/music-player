package com.musicplayer.utils

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musicplayer.data.model.Song
import com.musicplayer.service.MusicService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Controlador del reproductor de música
 * Maneja toda la lógica de reproducción, pausa, siguiente, anterior, etc.
 * 
 * Esta clase se comunica con el MusicService para controlar la reproducción
 */
class MusicPlayerController(private val context: Context) {
    
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    
    // Estados observables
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

    /**
     * Inicializa la conexión con el servicio de música
     */
    fun initialize() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicService::class.java)
        )
        
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            mediaController = controllerFuture?.get()
            setupPlayerListener()
        }, MoreExecutors.directExecutor())
    }

    /**
     * Configura el listener para escuchar cambios en el reproductor
     */
    private fun setupPlayerListener() {
        mediaController?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
            
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateCurrentSong()
            }
        })
    }

    /**
     * Establece la lista de reproducción
     */
    fun setPlaylist(songs: List<Song>, startIndex: Int = 0) {
        _playlist.value = songs
        _currentIndex.value = startIndex
        
        val mediaItems = songs.map { song ->
            MediaItem.Builder()
                .setUri(song.uri)
                .setMediaId(song.id.toString())
                .build()
        }
        
        mediaController?.apply {
            setMediaItems(mediaItems, startIndex, 0)
            prepare()
            play()
        }
        
        updateCurrentSong()
    }

    /**
     * Reproduce o pausa la canción actual
     */
    fun playPause() {
        mediaController?.let { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }

    /**
     * Reproduce una canción específica de la playlist
     */
    fun playSong(index: Int) {
        if (index in _playlist.value.indices) {
            _currentIndex.value = index
            mediaController?.seekToDefaultPosition(index)
            mediaController?.play()
            updateCurrentSong()
        }
    }

    /**
     * Siguiente canción
     */
    fun skipToNext() {
        mediaController?.seekToNext()
        updateCurrentSong()
    }

    /**
     * Canción anterior
     */
    fun skipToPrevious() {
        mediaController?.seekToPrevious()
        updateCurrentSong()
    }

    /**
     * Busca a una posición específica (en milisegundos)
     */
    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
    }

    /**
     * Obtiene la posición actual de reproducción
     */
    fun getCurrentPosition(): Long {
        return mediaController?.currentPosition ?: 0L
    }

    /**
     * Obtiene la duración total de la canción actual
     */
    fun getDuration(): Long {
        return mediaController?.duration ?: 0L
    }

    /**
     * Actualiza la canción actual en el estado
     */
    private fun updateCurrentSong() {
        val currentIndex = mediaController?.currentMediaItemIndex ?: 0
        if (currentIndex in _playlist.value.indices) {
            _currentIndex.value = currentIndex
            _currentSong.value = _playlist.value[currentIndex]
        }
    }

    // Temporizador (Sleep Timer)
    private var sleepTimerJob: kotlinx.coroutines.Job? = null
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)

    /**
     * Configura el temporizador de apagado
     * @param minutes Minutos para detener la música
     */
    fun setSleepTimer(minutes: Int) {
        cancelSleepTimer() // Cancelar anterior si existe
        if (minutes > 0) {
            sleepTimerJob = scope.launch {
                kotlinx.coroutines.delay(minutes * 60 * 1000L)
                mediaController?.pause()
            }
        }
    }

    /**
     * Cancela el temporizador activo
     */
    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    /**
     * Libera recursos cuando ya no se necesita
     */
    fun release() {
        cancelSleepTimer()
        MediaController.releaseFuture(controllerFuture ?: return)
        mediaController = null
    }
}
