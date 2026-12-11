package com.KT_kt

import android.content.Context
import android.hardware.camera2.CameraManager

class KtTorch internal constructor(context: Context) {

    private val manager = context.applicationContext
    .getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val torchCameraId: String?
    get() = manager.cameraIdList.firstOrNull { id ->
        manager.getCameraCharacteristics(id).get(
            android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE
        ) == true
    }

    val isAvailable: Boolean
    get() = torchCameraId != null

    private var torchState = false

    val isOn: Boolean
    get() = torchState

    fun turnOn(): Boolean {
        val id = torchCameraId ?: return false

        return try {
            manager.setTorchMode(id, true)
            torchState = true
            true
        } catch (_: Exception) {
            false
        }
    }

    fun turnOff(): Boolean {
        val id = torchCameraId ?: return false

        return try {
            manager.setTorchMode(id, false)
            torchState = false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggle(): Boolean {
        return if (isOn) turnOff() else turnOn()
    }
}

fun Context.ktTorch(): KtTorch = KtTorch(this)
