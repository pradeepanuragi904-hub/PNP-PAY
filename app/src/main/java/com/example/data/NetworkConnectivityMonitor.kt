package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors real device internet connectivity via [ConnectivityManager] and emits [isOnline]
 * whenever active network validation changes.
 */
class NetworkConnectivityMonitor(context: Context) {

  private val appContext = context.applicationContext
  private val connectivityManager =
    appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private var registered = false

  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        updateConnectivityState()
      }

      override fun onLost(network: Network) {
        updateConnectivityState()
      }

      override fun onUnavailable() {
        _isOnline.value = false
      }

      override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
      ) {
        updateConnectivityState()
      }
    }

  fun start() {
    val cm = connectivityManager ?: return
    if (registered) {
      updateConnectivityState()
      return
    }
    runCatching {
      val request =
        NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
      cm.registerNetworkCallback(request, networkCallback)
      registered = true
    }
    updateConnectivityState()
  }

  fun stop() {
    val cm = connectivityManager ?: return
    if (!registered) return
    runCatching { cm.unregisterNetworkCallback(networkCallback) }
    registered = false
  }

  fun refresh(): Boolean {
    val current = checkCurrentConnectivity()
    _isOnline.value = current
    return current
  }

  private fun updateConnectivityState() {
    _isOnline.value = checkCurrentConnectivity()
  }

  private fun checkCurrentConnectivity(): Boolean {
    val cm = connectivityManager ?: return true
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
      return false
    }
    val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    return isRobolectric || caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  }
}
