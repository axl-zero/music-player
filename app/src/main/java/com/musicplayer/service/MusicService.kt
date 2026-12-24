package com.musicplayer.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musicplayer.MainActivity
import com.musicplayer.widget.KodaWidgetProvider

/**
 * Servicio Media3 (ExoPlayer) para reproducción gapless en segundo plano.
 * Publica el audioSessionId real para enlazar el ecualizador sin afectar al mix global.
 */
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    override fun onCreate() {
        super.onCreate()
        initializePlayer()
        initializeMediaSession()
    }

    @OptIn(UnstableApi::class)
    private fun initializePlayer() {
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        AudioSessionHolder.update(player.audioSessionId)

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioSessionHolder.update(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val title = player.mediaMetadata.title?.toString()
                val artist = player.mediaMetadata.artist?.toString()
                if (!title.isNullOrBlank()) {
                    KodaWidgetProvider.updateState(
                        context = this@MusicService,
                        title = title,
                        artist = artist.orEmpty().ifBlank { "Koda" },
                        isPlaying = isPlaying
                    )
                }
            }
        })
    }

    private fun initializeMediaSession() {
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            KodaWidgetProvider.ACTION_PLAY_PAUSE -> {
                if (::player.isInitialized) {
                    if (player.isPlaying) player.pause() else player.play()
                }
            }
            KodaWidgetProvider.ACTION_NEXT -> {
                if (::player.isInitialized) player.seekToNext()
            }
            KodaWidgetProvider.ACTION_PREV -> {
                if (::player.isInitialized) player.seekToPrevious()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioSessionHolder.update(0)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
