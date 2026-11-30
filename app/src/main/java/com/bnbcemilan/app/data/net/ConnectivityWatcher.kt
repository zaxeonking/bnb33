package com.bnbcemilan.app.data.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Sinyal \"koneksi tersedia/pulih\". Memakai registerNetworkCallback (API 21+, aman di Android 6).
 * Callback pertama datang segera bila sudah ada jaringan; penerima meredamnya sendiri.
 */
class ConnectivityWatcher(context: Context) {
    private val manager: ConnectivityManager? =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun availability(): Flow<Unit> = callbackFlow<Unit> {
        val cm = manager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(Unit)
            }
        }
        var registered = false
        if (cm != null) {
            try {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
                registered = true
            } catch (e: Exception) {
                // Perangkat tertentu menolak (batas callback / izin): polling 30 dtk tetap berjalan.
            }
        }
        awaitClose {
            if (registered && cm != null) {
                try {
                    cm.unregisterNetworkCallback(callback)
                } catch (e: Exception) {
                    // sudah terlepas
                }
            }
        }
    }.conflate()
}
