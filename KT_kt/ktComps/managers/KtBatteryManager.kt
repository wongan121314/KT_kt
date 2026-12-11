
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

class KtBatteryManager internal constructor(context: Context) {

    private val appContext = context.applicationContext

    private val manager =
    appContext.getSystemService(
        Context.BATTERY_SERVICE
    ) as BatteryManager

    val batteryManager: BatteryManager
    get() = manager

    // -------------------------
    // Internal helpers
    // -------------------------

    private fun batteryInfo(): Intent? {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

        return if (Build.VERSION.SDK_INT >= 33) {
            appContext.registerReceiver(
                null,
                filter,
                Context.RECEIVER_EXPORTED
            )
        } else {
            appContext.registerReceiver(null, filter)
        }
    }

    private fun readIntProperty(property: Int): Int? {
        val value = manager.getIntProperty(property)

        return if (value == Int.MIN_VALUE) null else value
    }

    private fun readStatus(): Int {
        return batteryInfo()?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
    }

    // -------------------------
    // Battery properties
    // -------------------------

    // Battery percentage (0 - 100)
    val level: Int
    get() = readIntProperty(
        BatteryManager.BATTERY_PROPERTY_CAPACITY
    ) ?: batteryInfo()?.let {
        val current = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)

        if (current >= 0 && scale > 0) {
            current * 100 / scale
        } else {
            -1
        }
    } ?: -1

    // Remaining charge in microampere-hours
    val capacity: Int?
    get() = readIntProperty(
        BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER
    )

    // Charging state
    val isCharging: Boolean
    get() = readStatus() == BatteryManager.BATTERY_STATUS_CHARGING

    val isFull: Boolean
    get() = readStatus() == BatteryManager.BATTERY_STATUS_FULL

    // Approximate low-battery indicator
    val isLow: Boolean
    get() = level in 0..15

    // Temperature in degrees Celsius
    val temperature: Float
    get() {
        val value = batteryInfo()?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            -1
        ) ?: -1

        return if (value >= 0) value / 10f else -1f
    }

    // Voltage in volts
    val voltage: Float
    get() {
        val value = batteryInfo()?.getIntExtra(
            BatteryManager.EXTRA_VOLTAGE,
            -1
        ) ?: -1

        return if (value >= 0) value / 1000f else -1f
    }

    // Battery health (Android constant)
    val health: Int
    get() = batteryInfo()?.getIntExtra(
        BatteryManager.EXTRA_HEALTH,
        BatteryManager.BATTERY_HEALTH_UNKNOWN
    ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

    // Battery technology, e.g. Li-ion
    val technology: String?
    get() = batteryInfo()?.getStringExtra(
        BatteryManager.EXTRA_TECHNOLOGY
    )

    // -------------------------
    // Generic operation
    // -------------------------

    fun getProperty(property: Int): Int? {
        return readIntProperty(property)
    }

    // -------------------------
    // Additional methods
    // -------------------------

    fun checkCharging(): Boolean = isCharging

    fun readTemperature(): Float = temperature

    fun readVoltage(): Float = voltage

    companion object {
        const val HEALTH_UNKNOWN = BatteryManager.BATTERY_HEALTH_UNKNOWN
        const val HEALTH_GOOD = BatteryManager.BATTERY_HEALTH_GOOD
        const val HEALTH_OVERHEAT = BatteryManager.BATTERY_HEALTH_OVERHEAT
        const val HEALTH_DEAD = BatteryManager.BATTERY_HEALTH_DEAD
        const val HEALTH_OVER_VOLTAGE = BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE
        const val HEALTH_UNSPECIFIED_FAILURE =
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE
        const val HEALTH_COLD = BatteryManager.BATTERY_HEALTH_COLD

        const val STATUS_UNKNOWN = BatteryManager.BATTERY_STATUS_UNKNOWN
        const val STATUS_CHARGING = BatteryManager.BATTERY_STATUS_CHARGING
        const val STATUS_DISCHARGING = BatteryManager.BATTERY_STATUS_DISCHARGING
        const val STATUS_NOT_CHARGING = BatteryManager.BATTERY_STATUS_NOT_CHARGING
        const val STATUS_FULL = BatteryManager.BATTERY_STATUS_FULL
    }
}

fun Context.ktBatteryManager(): KtBatteryManager =
KtBatteryManager(this)
