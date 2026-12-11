
@file:Suppress("ALL")

package com.KT_kt

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager

/**
 * KtBluetoothAdapter
 *
 * Wrapper around Android BluetoothAdapter.
 */
class KtBluetoothAdapter internal constructor(
    context: Context
) {

    private val manager =
    context.applicationContext.getSystemService(
        Context.BLUETOOTH_SERVICE
    ) as BluetoothManager

    /**
     * Native BluetoothAdapter instance.
     */
    val adapter: BluetoothAdapter?
    get() = manager.adapter

    /**
     * Check whether Bluetooth is supported.
     */
    val isSupported: Boolean
    get() = adapter != null

    /**
     * Check whether Bluetooth is enabled.
     */
    @get:SuppressLint("MissingPermission")
    val isEnabled: Boolean
    get() = adapter?.isEnabled == true

    /**
     * Get the Bluetooth adapter name.
     */
    @get:SuppressLint("MissingPermission")
    val name: String?
    get() = adapter?.name

    /**
     * Check whether Bluetooth is currently discovering.
     */
    @get:SuppressLint("MissingPermission")
    val isDiscovering: Boolean
    get() = adapter?.isDiscovering == true

    /**
     * Get already paired devices.
     */
    @get:SuppressLint("MissingPermission")
    val bondedDevices
    get() = adapter?.bondedDevices ?: emptySet()

    /**
     * Cancel Bluetooth discovery.
     */
    @SuppressLint("MissingPermission")
    fun cancelDiscovery(): Boolean {
        return adapter?.cancelDiscovery() ?: false
    }

    /**
     * Start Bluetooth discovery.
     */
    @SuppressLint("MissingPermission")
    fun startDiscovery(): Boolean {
        return adapter?.startDiscovery() ?: false
    }

    /**
     * Get a remote Bluetooth device using its MAC address.
     */
    fun getRemoteDevice(address: String) =
    adapter?.getRemoteDevice(address)

}

/**
 * Create KtBluetoothAdapter.
 */
fun Context.ktBluetoothAdapter(): KtBluetoothAdapter {
    return KtBluetoothAdapter(this)
}
