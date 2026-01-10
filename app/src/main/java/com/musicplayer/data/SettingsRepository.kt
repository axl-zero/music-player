package com.musicplayer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repositorio para guardar configuraciones de la app
 * Como el tema (Oscuro/Claro)
 */
class SettingsRepository(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    
    // Estado del tema oscuro (false por defecto = Claro)
    // Puedes cambiar el valor por defecto a true si prefieres oscuro
    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean("is_dark_theme", true)) 
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme

    /**
     * Alternar entre modo oscuro y claro
     */
    fun toggleTheme() {
        val newSetting = !_isDarkTheme.value
        _isDarkTheme.value = newSetting
        prefs.edit().putBoolean("is_dark_theme", newSetting).apply()
    }
}
