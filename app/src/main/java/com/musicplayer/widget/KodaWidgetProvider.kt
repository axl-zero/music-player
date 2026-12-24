package com.musicplayer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.musicplayer.MainActivity
import com.musicplayer.R
import com.musicplayer.service.MusicService

/**
 * Widget ligero de pantalla de inicio para Koda (P04).
 * Muestra título, artista y controles directos enlazados a MusicService.
 */
class KodaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, "Koda") ?: "Koda"
        val artist = prefs.getString(KEY_ARTIST, "Toca para abrir Koda") ?: "Toca para abrir Koda"
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)

        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(
                widgetId,
                buildRemoteViews(context, title, artist, isPlaying)
            )
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.musicplayer.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.musicplayer.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.musicplayer.widget.ACTION_PREV"

        private const val PREFS_NAME = "koda_widget_state"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_IS_PLAYING = "is_playing"

        fun updateState(context: Context, title: String, artist: String, isPlaying: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TITLE, title)
                .putString(KEY_ARTIST, artist)
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, KodaWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val views = buildRemoteViews(context, title, artist, isPlaying)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildRemoteViews(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean
        ): RemoteViews {
            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            return RemoteViews(context.packageName, R.layout.widget_koda_mini).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_artist, artist)
                setImageViewResource(
                    R.id.widget_play_pause,
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
                setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                setOnClickPendingIntent(
                    R.id.widget_prev,
                    serviceActionIntent(context, ACTION_PREV, 1)
                )
                setOnClickPendingIntent(
                    R.id.widget_play_pause,
                    serviceActionIntent(context, ACTION_PLAY_PAUSE, 2)
                )
                setOnClickPendingIntent(
                    R.id.widget_next,
                    serviceActionIntent(context, ACTION_NEXT, 3)
                )
            }
        }

        private fun serviceActionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, MusicService::class.java).apply { this.action = action }
            return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
