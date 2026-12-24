package com.musicplayer.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkStatus(
    val isConnected: Boolean = false,
    val isWifi: Boolean = false,
    val isMetered: Boolean = false
)

/**
 * Monitor ligero de conectividad (Wi-Fi / datos móviles).
 * Permite habilitar funciones online (LRCLIB / Radar Musical) automáticamente
 * cuando hay red, sin bloquear jamás la biblioteca local offline.
 */
class NetworkMonitor(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow(readCurrentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onLost(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _status.value = NetworkStatus(
                isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            )
        }
    }

    private var registered = false

    fun start() {
        if (registered || connectivityManager == null) return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, callback)
            registered = true
        } catch (_: SecurityException) {
            _status.value = NetworkStatus(isConnected = false)
        }
    }

    fun stop() {
        if (!registered || connectivityManager == null) return
        try {
            connectivityManager.unregisterNetworkCallback(callback)
        } catch (_: IllegalArgumentException) {
            // Ya estaba desregistrado
        } finally {
            registered = false
        }
    }

    private fun readCurrentStatus(): NetworkStatus {
        val cm = connectivityManager ?: return NetworkStatus()
        val network = cm.activeNetwork ?: return NetworkStatus()
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkStatus()
        return NetworkStatus(
            isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        )
    }
}
