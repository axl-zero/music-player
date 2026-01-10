package com.musicplayer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Gestiona las canciones favoritas (Me gusta)
 * Guarda los IDs de las canciones en SharedPreferences para que persistan
 */
class FavoritesRepository(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("favorites_prefs", Context.MODE_PRIVATE)
    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds

    init {
        loadFavorites()
    }

    private fun loadFavorites() {
        // Cargar set de IDs guardados (por defecto vacío)
        val saved = prefs.getStringSet("fav_ids", emptySet()) ?: emptySet()
        _favoriteIds.value = saved
    }

    fun toggleFavorite(songId: Long) {
        val idString = songId.toString()
        val current = _favoriteIds.value.toMutableSet()
        
        if (current.contains(idString)) {
            current.remove(idString) // Quitar de favoritos
        } else {
            current.add(idString)    // Agregar a favoritos
        }
        
        // Guardar en memoria y disco
        _favoriteIds.value = current
        prefs.edit().putStringSet("fav_ids", current).apply()
    }

    fun isFavorite(songId: Long): Boolean {
        return _favoriteIds.value.contains(songId.toString())
    }
}
