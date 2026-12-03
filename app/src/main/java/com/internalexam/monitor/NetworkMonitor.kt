package com.internalexam.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.mutableStateOf

object NetworkMonitor {
    val isOnline = mutableStateOf(true)
    private var initialized = false
    private var lastOnlineState: Boolean? = null

    fun initialize(context: Context) {
        if (initialized) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                updateOnlineState(true)
            }

            override fun onLost(network: Network) {
                updateOnlineState(false)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                updateOnlineState(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        cm.registerDefaultNetworkCallback(callback)
        val active = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(active)
        val initial = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        isOnline.value = initial
        lastOnlineState = initial
        initialized = true
    }

    private fun updateOnlineState(online: Boolean) {
        val previous = lastOnlineState
        lastOnlineState = online
        isOnline.value = online
        if (AppLifecycleMonitor.isActiveExamSession() && previous != null && previous != online) {
            if (online) {
                ProctoringEventBuffer.push(SecurityEventType.CONNECTION_RESTORED)
                ProctoringEventBuffer.flush()
            } else {
                ProctoringEventBuffer.push(SecurityEventType.CONNECTION_LOST)
            }
        }
    }
}
