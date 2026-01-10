package com.musicplayer.service

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musicplayer.MainActivity

/**
 * Servicio que maneja la reproducción de música en segundo plano
 * Permite que la música siga sonando cuando la app está minimizada
 * 
 * Este servicio usa Media3 (ExoPlayer) que es la librería moderna de Android
 * para reproducción de medios
 */
class MusicService : MediaSessionService() {
    
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    /**
     * Se llama cuando el servicio es creado
     * Aquí inicializamos el reproductor y la sesión de medios
     */
    override fun onCreate() {
        super.onCreate()
        initializePlayer()
        initializeMediaSession()
    }

    /**
     * Inicializa el reproductor ExoPlayer con configuración optimizada para música
     */
    private fun initializePlayer() {
        // Configurar atributos de audio para música
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        // Crear el reproductor
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true) // true = maneja el foco de audio automáticamente
            .setHandleAudioBecomingNoisy(true) // Pausa si se desconectan auriculares
            .build()
    }

    /**
     * Inicializa la sesión de medios
     * La sesión permite controlar la reproducción desde notificaciones,
     * Bluetooth, Android Auto, etc.
     */
    private fun initializeMediaSession() {
        // Intent para abrir la app cuando se toca la notificación
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Crear la sesión de medios
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    /**
     * Retorna la sesión de medios para que el sistema pueda controlarla
     */
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    /**
     * Se llama cuando el servicio es destruido
     * Liberamos recursos para evitar fugas de memoria
     */
    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
