package com.musicplayer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.musicplayer.MainActivity
import com.musicplayer.R
import com.musicplayer.service.MusicService

/**
 * Widget ligero de pantalla de inicio para Koda (P04).
 * - En Android 8–14 (API 26–34) usa PendingIntent.getForegroundService() directo a MusicService
 *   para evitar bloqueos de BroadcastQueue en OEMs (ej. EMUI "targets O+, restricted") y obtener
 *   exención oficial de Foreground Service desde el tap del AppWidget.
 * - En Android 7 (API 24–25) y como respaldo en onReceive() enruta vía BroadcastReceiver ->
 *   ContextCompat.startForegroundService() con fallback seguro a MainActivity.
 */
class KodaWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (isSupportedWidgetAction(action)) {
            dispatchServiceAction(context, action!!)
        }
    }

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

    private fun dispatchServiceAction(context: Context, action: String) {
        val serviceIntent = Intent(context, MusicService::class.java).apply {
            this.action = action
        }

        if (MusicService.isRunning) {
            try {
                context.startService(serviceIntent)
                return
            } catch (e: IllegalStateException) {
                Log.w(TAG, "startService rechazado en segundo plano; promoviendo a FGS", e)
            }
        }

        serviceIntent.putExtra(EXTRA_STARTED_AS_FOREGROUND, true)
        startForegroundWithFallback(context, serviceIntent)
    }

    private fun startForegroundWithFallback(context: Context, serviceIntent: Intent) {
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: IllegalStateException) {
            // Cubre ForegroundServiceStartNotAllowedException (API 31+) y restricciones OEM agresivas
            Log.w(TAG, "No se pudo iniciar MusicService como FGS desde el widget; abriendo Koda", e)
            runCatching {
                context.startActivity(
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
            }
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.musicplayer.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.musicplayer.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.musicplayer.widget.ACTION_PREV"
        const val EXTRA_STARTED_AS_FOREGROUND = "com.musicplayer.widget.EXTRA_STARTED_AS_FOREGROUND"

        private val WIDGET_ACTIONS = setOf(ACTION_PLAY_PAUSE, ACTION_NEXT, ACTION_PREV)

        private const val TAG = "KodaWidgetProvider"
        private const val PREFS_NAME = "koda_widget_state"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_IS_PLAYING = "is_playing"

        internal fun isSupportedWidgetAction(action: String?): Boolean =
            action != null && action in WIDGET_ACTIONS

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
                    buildActionPendingIntent(context, ACTION_PREV, 1)
                )
                setOnClickPendingIntent(
                    R.id.widget_play_pause,
                    buildActionPendingIntent(context, ACTION_PLAY_PAUSE, 2)
                )
                setOnClickPendingIntent(
                    R.id.widget_next,
                    buildActionPendingIntent(context, ACTION_NEXT, 3)
                )
            }
        }

        internal fun buildActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val serviceIntent = Intent(context, MusicService::class.java).apply {
                    this.action = action
                    putExtra(EXTRA_STARTED_AS_FOREGROUND, true)
                }
                PendingIntent.getForegroundService(context, requestCode, serviceIntent, flags)
            } else {
                val broadcastIntent = Intent(context, KodaWidgetProvider::class.java).apply {
                    this.action = action
                    addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                }
                PendingIntent.getBroadcast(context, requestCode, broadcastIntent, flags)
            }
        }
    }
}
