package com.musicplayer.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Puente reactivo ligero para exponer el audioSessionId real de ExoPlayer
 * al ecualizador (M-03), evitando usar el mix global (0).
 */
object AudioSessionHolder {
    private val _sessionId = MutableStateFlow(0)
    val sessionId: StateFlow<Int> = _sessionId.asStateFlow()

    fun update(id: Int) {
        _sessionId.value = if (id > 0) id else 0
    }
}
