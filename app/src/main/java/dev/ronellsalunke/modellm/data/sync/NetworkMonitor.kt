package dev.ronellsalunke.modellm.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class NetworkMonitor(private val context: Context) {
    private val connectivityManager: ConnectivityManager?
        get() = context.getSystemService(ConnectivityManager::class.java)

    val isOnline: Flow<Boolean> =
        callbackFlow {
            val manager = connectivityManager
            if (manager == null) {
                trySend(true)
                close()
                return@callbackFlow
            }

            val callback =
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        trySend(manager.isCurrentlyOnline())
                    }

                    override fun onLost(network: Network) {
                        trySend(manager.isCurrentlyOnline())
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities,
                    ) {
                        trySend(networkCapabilities.hasValidatedInternet())
                    }

                    override fun onUnavailable() {
                        trySend(false)
                    }
                }

            val registered =
                try {
                    manager.registerDefaultNetworkCallback(callback)
                    trySend(manager.isCurrentlyOnline())
                    true
                } catch (_: SecurityException) {
                    trySend(true)
                    false
                }

            awaitClose {
                if (registered) {
                    runCatching { manager.unregisterNetworkCallback(callback) }
                }
            }
        }.distinctUntilChanged()

    fun isCurrentlyOnline(): Boolean = connectivityManager?.isCurrentlyOnline() ?: true

    private fun ConnectivityManager.isCurrentlyOnline(): Boolean =
        getNetworkCapabilities(activeNetwork)?.hasValidatedInternet() == true

    private fun NetworkCapabilities.hasValidatedInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
