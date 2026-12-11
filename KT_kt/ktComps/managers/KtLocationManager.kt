
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper

class KtLocationManager internal constructor(context: Context) {

    private val manager =
    context.applicationContext.getSystemService(
        Context.LOCATION_SERVICE
    ) as LocationManager

    // Native manager
    val locationManager: LocationManager
    get() = manager

    // -------------------------
    // Location providers
    // -------------------------

    val providers: List<String>
    get() = try {
        manager.getProviders(true)
    } catch (_: SecurityException) {
        emptyList()
    }

    val allProviders: List<String>
    get() = manager.allProviders

    val isGpsEnabled: Boolean
    get() = isProviderEnabled(GPS)

    val isNetworkEnabled: Boolean
    get() = isProviderEnabled(NETWORK)

    val isPassiveEnabled: Boolean
    get() = isProviderEnabled(PASSIVE)

    // -------------------------
    // Location retrieval
    // -------------------------

    fun getLastKnownLocation(provider: String): Location? {
        return try {
            manager.getLastKnownLocation(provider)
        } catch (_: SecurityException) {
            null
        }
    }

    fun getLastKnownLocation(): Location? {
        return providers.firstNotNullOfOrNull { provider ->
            getLastKnownLocation(provider)
        }
    }

    val lastLocation: Location?
    get() = getLastKnownLocation()
    // -------------------------
    // Provider operations
    // -------------------------

    fun isProviderEnabled(provider: String): Boolean {
        return try {
            manager.isProviderEnabled(provider)
        } catch (_: Exception) {
            false
        }
    }

    fun getBestProvider(
        criteria: Criteria = Criteria(),
        enabledOnly: Boolean = true
    ): String? {
        return try {
            manager.getBestProvider(criteria, enabledOnly)
        } catch (_: Exception) {
            null
        }
    }

    // -------------------------
    // Location updates
    // -------------------------

    fun requestLocationUpdates(
        provider: String,
        listener: LocationListener,
        minTimeMs: Long = 1000L,
        minDistanceMeters: Float = 0f
    ): Boolean {
        return try {
            manager.requestLocationUpdates(
                provider,
                minTimeMs,
                minDistanceMeters,
                listener,
                Looper.getMainLooper()
            )
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun requestGpsUpdates(
        listener: LocationListener,
        minTimeMs: Long = 1000L,
        minDistanceMeters: Float = 0f
    ): Boolean {
        return requestLocationUpdates(
            GPS,
            listener,
            minTimeMs,
            minDistanceMeters
        )
    }

    fun requestNetworkUpdates(
        listener: LocationListener,
        minTimeMs: Long = 1000L,
        minDistanceMeters: Float = 0f
    ): Boolean {
        return requestLocationUpdates(
            NETWORK,
            listener,
            minTimeMs,
            minDistanceMeters
        )
    }

    // -------------------------
    // Stop location updates
    // -------------------------

    fun removeUpdates(listener: LocationListener) {
        manager.removeUpdates(listener)
    }

    // -------------------------
    // Location information
    // -------------------------

    fun getLatitude(location: Location): Double =
    location.latitude

    fun getLongitude(location: Location): Double =
    location.longitude

    fun getAltitude(location: Location): Double =
    location.altitude

    fun getAccuracy(location: Location): Float =
    location.accuracy

    fun getSpeed(location: Location): Float =
    location.speed

    fun getBearing(location: Location): Float =
    location.bearing

    companion object {
        const val GPS = LocationManager.GPS_PROVIDER
        const val NETWORK = LocationManager.NETWORK_PROVIDER
        const val PASSIVE = LocationManager.PASSIVE_PROVIDER
    }
}

fun Context.ktLocationManager(): KtLocationManager =
KtLocationManager(this)
