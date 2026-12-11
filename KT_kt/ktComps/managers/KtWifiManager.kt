
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.net.wifi.WifiManager

/**
 * KtWifiManager
 *
 * Wrapper around Android WifiManager.
 */
class KtWifiManager internal constructor(
    context: Context
) {

    private val manager =
    context.applicationContext.getSystemService(
        Context.WIFI_SERVICE
    ) as? WifiManager

    /**
     * Native WifiManager instance.
     */
    val wifiManager: WifiManager?
    get() = manager

    /**
     * Check whether Wi-Fi is supported.
     */
    val isSupported: Boolean
    get() = manager != null

    /**
     * Get Wi-Fi state.
     */
    val state: Int
    get() = manager?.wifiState
    ?: WifiManager.WIFI_STATE_UNKNOWN

    /**
     * Check whether Wi-Fi is enabled.
     */
    val isEnabled: Boolean
    get() = state == WifiManager.WIFI_STATE_ENABLED

    /**
     * Check whether Wi-Fi is disabled.
     */
    val isDisabled: Boolean
    get() = state == WifiManager.WIFI_STATE_DISABLED

    /**
     * Check whether Wi-Fi is enabling.
     */
    val isEnabling: Boolean
    get() = state == WifiManager.WIFI_STATE_ENABLING

    /**
     * Check whether Wi-Fi is disabling.
     */
    val isDisabling: Boolean
    get() = state == WifiManager.WIFI_STATE_DISABLING
}

/**
 * Create KtWifiManager.
 */
fun Context.ktWifiManager(): KtWifiManager {
    return KtWifiManager(this)
}
