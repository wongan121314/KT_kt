
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class KtSensorManager internal constructor(context: Context) {

    private val manager =
    context.applicationContext.getSystemService(
        Context.SENSOR_SERVICE
    ) as SensorManager

    // Native manager
    val sensorManager: SensorManager
    get() = manager

    // -------------------------
    // Sensor properties
    // -------------------------

    val sensors: List<Sensor>
    get() = manager.getSensorList(Sensor.TYPE_ALL)

    val sensorCount: Int
    get() = sensors.size

    val hasAccelerometer: Boolean
    get() = hasSensor(Sensor.TYPE_ACCELEROMETER)

    val hasGyroscope: Boolean
    get() = hasSensor(Sensor.TYPE_GYROSCOPE)

    val hasProximity: Boolean
    get() = hasSensor(Sensor.TYPE_PROXIMITY)

    val hasLightSensor: Boolean
    get() = hasSensor(Sensor.TYPE_LIGHT)

    val hasMagneticField: Boolean
    get() = hasSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val hasPressure: Boolean
    get() = hasSensor(Sensor.TYPE_PRESSURE)

    val hasGravity: Boolean
    get() = hasSensor(Sensor.TYPE_GRAVITY)

    val hasRotationVector: Boolean
    get() = hasSensor(Sensor.TYPE_ROTATION_VECTOR)

    val hasStepCounter: Boolean
    get() = hasSensor(Sensor.TYPE_STEP_COUNTER)

    val hasStepDetector: Boolean
    get() = hasSensor(Sensor.TYPE_STEP_DETECTOR)

    // -------------------------
    // Sensor retrieval
    // -------------------------

    fun getSensor(type: Int): Sensor? {
        return manager.getDefaultSensor(type)
    }

    fun getSensors(type: Int): List<Sensor> {
        return manager.getSensorList(type)
    }

    fun hasSensor(type: Int): Boolean {
        return getSensor(type) != null
    }

    // -------------------------
    // Listener registration
    // -------------------------

    fun registerListener(
        listener: SensorEventListener,
        sensor: Sensor,
        delay: Int = SensorManager.SENSOR_DELAY_NORMAL
    ): Boolean {
        return manager.registerListener(
            listener,
            sensor,
            delay
        )
    }

    fun registerListener(
        listener: SensorEventListener,
        sensorType: Int,
        delay: Int = SensorManager.SENSOR_DELAY_NORMAL
    ): Boolean {
        val sensor = getSensor(sensorType) ?: return false

        return registerListener(listener, sensor, delay)
    }

    // -------------------------
    // Listener removal
    // -------------------------

    fun unregisterListener(listener: SensorEventListener) {
        manager.unregisterListener(listener)
    }

    fun unregisterListener(
        listener: SensorEventListener,
        sensor: Sensor
    ) {
        manager.unregisterListener(listener, sensor)
    }
    fun unregisterAllListeners() {
        manager.unregisterListener(null as SensorEventListener?)
    }

    // -------------------------
    // Sensor constants
    // -------------------------

    companion object {
        const val TYPE_ALL = Sensor.TYPE_ALL

        const val ACCELEROMETER = Sensor.TYPE_ACCELEROMETER
        const val GYROSCOPE = Sensor.TYPE_GYROSCOPE
        const val PROXIMITY = Sensor.TYPE_PROXIMITY
        const val LIGHT = Sensor.TYPE_LIGHT
        const val MAGNETIC_FIELD = Sensor.TYPE_MAGNETIC_FIELD
        const val PRESSURE = Sensor.TYPE_PRESSURE
        const val GRAVITY = Sensor.TYPE_GRAVITY
        const val LINEAR_ACCELERATION = Sensor.TYPE_LINEAR_ACCELERATION
        const val ROTATION_VECTOR = Sensor.TYPE_ROTATION_VECTOR
        const val STEP_COUNTER = Sensor.TYPE_STEP_COUNTER
        const val STEP_DETECTOR = Sensor.TYPE_STEP_DETECTOR

        const val DELAY_FASTEST = SensorManager.SENSOR_DELAY_FASTEST
        const val DELAY_GAME = SensorManager.SENSOR_DELAY_GAME
        const val DELAY_UI = SensorManager.SENSOR_DELAY_UI
        const val DELAY_NORMAL = SensorManager.SENSOR_DELAY_NORMAL
    }
}

fun Context.ktSensorManager(): KtSensorManager =
KtSensorManager(this)
