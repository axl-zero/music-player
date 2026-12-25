package com.musicplayer.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musicplayer.MainActivity
import com.musicplayer.R
import com.musicplayer.data.SettingsRepository
import com.musicplayer.data.db.LibraryDatabaseRepository
import com.musicplayer.widget.KodaWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Servicio Media3 (ExoPlayer) para reproducción gapless en segundo plano.
 * Publica el audioSessionId real para enlazar el ecualizador sin afectar al mix global
 * y soporta arranque en frío seguro desde KodaWidgetProvider en Android 8–14.
 */
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var coldStartJob: Job? = null
    private var isBootstrapForegroundActive: Boolean = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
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
                if (isPlaying && isBootstrapForegroundActive) {
                    clearBootstrapNotification()
                }
                syncWidgetFromPlayer()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncWidgetFromPlayer()
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                syncWidgetFromPlayer()
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "Error de reproducción en MusicService", error)
                if (isBootstrapForegroundActive && !player.isPlaying) {
                    releaseBootstrapForeground()
                }
                syncWidgetFromPlayer()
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
        val action = intent?.action
        val startedAsForeground = intent?.getBooleanExtra(
            KodaWidgetProvider.EXTRA_STARTED_AS_FOREGROUND,
            false
        ) == true

        // En Android 8–14, toda invocación con startForegroundService() debe llamar
        // a startForeground() sincrónicamente antes de cualquier trabajo en segundo plano.
        if (startedAsForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            promoteToForegroundBootstrap()
        }

        if (KodaWidgetProvider.isSupportedWidgetAction(action)) {
            handleWidgetAction(action!!, startId, startedAsForeground)
        }

        return super.onStartCommand(intent, flags, startId)
    }

    private fun handleWidgetAction(action: String, startId: Int, startedAsForeground: Boolean) {
        if (!::player.isInitialized) {
            if (startedAsForeground) releaseBootstrapForeground()
            return
        }

        if (player.mediaItemCount > 0) {
            executePlaybackAction(action)
            if (!player.playWhenReady && startedAsForeground) {
                releaseBootstrapForeground()
            }
            syncWidgetFromPlayer()
            return
        }

        // Arranque en frío: la cola en memoria está vacía, restaurar desde caché Room DB
        coldStartJob?.cancel()
        coldStartJob = serviceScope.launch {
            hydrateQueueAndExecute(action, startId, startedAsForeground)
        }
    }

    private fun executePlaybackAction(action: String) {
        when (action) {
            KodaWidgetProvider.ACTION_PLAY_PAUSE -> {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_IDLE) player.prepare()
                    player.play()
                }
            }
            KodaWidgetProvider.ACTION_NEXT -> {
                if (player.hasNextMediaItem()) {
                    player.seekToNext()
                } else if (player.mediaItemCount > 0) {
                    player.seekTo(0, 0L)
                }
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            }
            KodaWidgetProvider.ACTION_PREV -> {
                player.seekToPrevious()
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            }
        }
    }

    private suspend fun hydrateQueueAndExecute(
        action: String,
        startId: Int,
        startedAsForeground: Boolean
    ) {
        val cachedSongs = runCatching {
            LibraryDatabaseRepository(applicationContext).getCachedSongs()
        }.getOrDefault(emptyList())

        if (cachedSongs.isEmpty()) {
            KodaWidgetProvider.updateState(
                context = this,
                title = "Koda",
                artist = "Toca para abrir Koda",
                isPlaying = false
            )
            if (startedAsForeground || isBootstrapForegroundActive) {
                releaseBootstrapForeground()
            }
            stopSelf(startId)
            return
        }

        val settings = SettingsRepository(applicationContext)
        val lastSongId = settings.getLastSongId()
        val lastPositionMs = settings.getLastPositionMs()

        val baseIndex = resolveColdStartIndex(cachedSongs.map { it.id }, lastSongId)
        val targetIndex = resolveWidgetTargetIndex(baseIndex, cachedSongs.size, action)
        val targetPositionMs = if (
            action == KodaWidgetProvider.ACTION_PLAY_PAUSE &&
            cachedSongs[targetIndex].id == lastSongId
        ) {
            lastPositionMs.coerceAtLeast(0L)
        } else {
            0L
        }

        val mediaItems = cachedSongs.map { song ->
            MediaItem.Builder()
                .setUri(song.uri)
                .setMediaId(song.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .build()
                )
                .build()
        }

        player.setMediaItems(mediaItems, targetIndex, targetPositionMs)
        player.prepare()
        player.play()
        syncWidgetFromPlayer()
    }

    private fun promoteToForegroundBootstrap() {
        ensureBootstrapChannel()
        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, WIDGET_BOOTSTRAP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_play)
            .setContentTitle("Koda")
            .setContentText("Preparando reproducción…")
            .setContentIntent(openAppIntent)
            .setSilent(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(
                this,
                WIDGET_BOOTSTRAP_NOTIFICATION_ID,
                notification,
                serviceType
            )
            isBootstrapForegroundActive = true
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo promover MusicService a foreground bootstrap", e)
            isBootstrapForegroundActive = false
        }
    }

    private fun ensureBootstrapChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(WIDGET_BOOTSTRAP_CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            WIDGET_BOOTSTRAP_CHANNEL_ID,
            "Controles rápidos de Koda",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notificación breve al iniciar reproducción desde el widget"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun clearBootstrapNotification() {
        isBootstrapForegroundActive = false
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(WIDGET_BOOTSTRAP_NOTIFICATION_ID)
    }

    private fun releaseBootstrapForeground() {
        isBootstrapForegroundActive = false
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(WIDGET_BOOTSTRAP_NOTIFICATION_ID)
    }

    private fun syncWidgetFromPlayer() {
        if (!::player.isInitialized) return
        val metadata = player.mediaMetadata
        val title = metadata.title?.toString()
            ?: player.currentMediaItem?.mediaMetadata?.title?.toString()
        val artist = metadata.artist?.toString()
            ?: player.currentMediaItem?.mediaMetadata?.artist?.toString()
        if (!title.isNullOrBlank()) {
            KodaWidgetProvider.updateState(
                context = this,
                title = title,
                artist = artist.orEmpty().ifBlank { "Koda" },
                isPlaying = player.isPlaying
            )
        }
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
        isRunning = false
        coldStartJob?.cancel()
        serviceScope.cancel()
        clearBootstrapNotification()
        AudioSessionHolder.update(0)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        private const val TAG = "KodaMusicService"
        private const val WIDGET_BOOTSTRAP_CHANNEL_ID = "koda_widget_bootstrap"
        private const val WIDGET_BOOTSTRAP_NOTIFICATION_ID = 1002

        internal fun resolveColdStartIndex(songIds: List<Long>, lastSongId: Long): Int {
            if (songIds.isEmpty()) return -1
            val match = songIds.indexOf(lastSongId)
            return if (match >= 0) match else 0
        }

        internal fun resolveWidgetTargetIndex(
            baseIndex: Int,
            size: Int,
            action: String
        ): Int {
            if (size <= 0) return -1
            val safeBase = baseIndex.coerceIn(0, size - 1)
            return when (action) {
                KodaWidgetProvider.ACTION_NEXT -> (safeBase + 1) % size
                KodaWidgetProvider.ACTION_PREV -> if (safeBase > 0) safeBase - 1 else size - 1
                else -> safeBase
            }
        }
    }
}
