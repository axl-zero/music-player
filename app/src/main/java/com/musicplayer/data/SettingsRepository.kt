package com.musicplayer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Política de red para búsqueda automática de letras en LRCLIB.
 */
enum class LyricsNetworkPolicy(val label: String, val description: String) {
    WIFI_ONLY("Solo Wi-Fi", "Ahorra datos móviles y solo busca con Wi-Fi"),
    WIFI_AND_MOBILE("Wi-Fi y datos", "Busca letras en cualquier red disponible"),
    OFFLINE_ONLY("Solo local", "Desactiva búsquedas en línea (usa solo .lrc)")
}

/**
 * Repositorio persistente para preferencias reales de Koda.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, true))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_COLOR, false))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _minDurationSeconds = MutableStateFlow(prefs.getInt(KEY_MIN_DURATION_SEC, 45))
    val minDurationSeconds: StateFlow<Int> = _minDurationSeconds.asStateFlow()

    private val _lyricsNetworkPolicy = MutableStateFlow(
        LyricsNetworkPolicy.entries.firstOrNull {
            it.name == prefs.getString(KEY_LYRICS_POLICY, LyricsNetworkPolicy.WIFI_ONLY.name)
        } ?: LyricsNetworkPolicy.WIFI_ONLY
    )
    val lyricsNetworkPolicy: StateFlow<LyricsNetworkPolicy> = _lyricsNetworkPolicy.asStateFlow()

    fun toggleTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
    }

    fun toggleDynamicColor() {
        val next = !_dynamicColor.value
        _dynamicColor.value = next
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, next).apply()
    }

    fun setMinDurationSeconds(seconds: Int) {
        val safe = seconds.coerceIn(0, 180)
        _minDurationSeconds.value = safe
        prefs.edit().putInt(KEY_MIN_DURATION_SEC, safe).apply()
    }

    fun setLyricsNetworkPolicy(policy: LyricsNetworkPolicy) {
        _lyricsNetworkPolicy.value = policy
        prefs.edit().putString(KEY_LYRICS_POLICY, policy.name).apply()
    }

    fun getLastSongId(): Long = prefs.getLong(KEY_LAST_SONG_ID, -1L)

    fun getLastPositionMs(): Long = prefs.getLong(KEY_LAST_POSITION_MS, 0L)

    fun saveLastPlayback(songId: Long, positionMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SONG_ID, songId)
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    private companion object {
        const val KEY_DARK_THEME = "is_dark_theme"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_MIN_DURATION_SEC = "min_duration_seconds"
        const val KEY_LYRICS_POLICY = "lyrics_network_policy"
        const val KEY_LAST_SONG_ID = "last_song_id"
        const val KEY_LAST_POSITION_MS = "last_position_ms"
    }
}
