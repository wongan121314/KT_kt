
@file:Suppress("ALL")

package com.KT_kt

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.HandlerThread

class KtCameraManager internal constructor(context: Context) {

    private val appContext = context.applicationContext

    private val manager =
    appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    // -------------------------
    // Properties
    // -------------------------

    val cameraManager: CameraManager
    get() = manager

    val cameraIds: Array<String>
    get() = try {
        manager.cameraIdList
    } catch (_: Exception) {
        emptyArray()
    }

    val cameraCount: Int
    get() = cameraIds.size

    val hasCamera: Boolean
    get() = cameraCount > 0

    val frontCameraIds: List<String>
    get() = cameraIds.filter {
        getCameraInfo(it)?.get(CameraCharacteristics.LENS_FACING) ==
        CameraCharacteristics.LENS_FACING_FRONT
    }

    val backCameraIds: List<String>
    get() = cameraIds.filter {
        getCameraInfo(it)?.get(CameraCharacteristics.LENS_FACING) ==
        CameraCharacteristics.LENS_FACING_BACK
    }

    // -------------------------
    // Camera information
    // -------------------------

    fun getCameraInfo(id: String): CameraCharacteristics? {
        return try {
            manager.getCameraCharacteristics(id)
        } catch (_: Exception) {
            null
        }
    }

    fun getCameraCharacteristics(id: String): CameraCharacteristics? =
    getCameraInfo(id)

    // -------------------------
    // Camera availability
    // -------------------------

    fun isCameraAvailable(id: String): Boolean {
        return try {
            id in manager.cameraIdList
        } catch (_: Exception) {
            false
        }
    }

    // -------------------------
    // Open camera
    // -------------------------

    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null

    private fun getCameraHandler(): Handler {
        if (cameraThread == null) {
            cameraThread = HandlerThread("KtCameraManager").apply {
                start()
            }
            cameraHandler = Handler(cameraThread!!.looper)
        }

        return cameraHandler!!
    }

    @SuppressLint("MissingPermission")
    fun openCamera(
        id: String,
        callback: (CameraDevice) -> Unit,
        onError: (Int) -> Unit = {}
    ) {
        try {
            manager.openCamera(
                id,
                object : CameraDevice.StateCallback() {

                    override fun onOpened(camera: CameraDevice) {
                        callback(camera)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        onError(error)
                    }
                },
                getCameraHandler()
            )
        } catch (_: SecurityException) {
            throw SecurityException(
                "Camera permission has not been granted."
            )
        } catch (e: Exception) {
            throw e
        }
    }

    // -------------------------
    // Availability listener
    // -------------------------

    private var availabilityCallback:
    CameraManager.AvailabilityCallback? = null

    private var availabilityThread: HandlerThread? = null
    private var availabilityHandler: Handler? = null

    fun addAvailabilityListener(
        onAvailable: (String) -> Unit = {},
        onUnavailable: (String) -> Unit = {}
    ) {
        removeAvailabilityListener()

        availabilityThread = HandlerThread(
            "KtCameraAvailability"
        ).apply {
            start()
        }

        availabilityHandler = Handler(availabilityThread!!.looper)

        availabilityCallback =
        object : CameraManager.AvailabilityCallback() {

            override fun onCameraAvailable(cameraId: String) {
                onAvailable(cameraId)
            }

            override fun onCameraUnavailable(cameraId: String) {
                onUnavailable(cameraId)
            }
        }

        manager.registerAvailabilityCallback(
            availabilityCallback!!,
            availabilityHandler
        )
    }

    fun removeAvailabilityListener() {
        availabilityCallback?.let {
            manager.unregisterAvailabilityCallback(it)
        }

        availabilityCallback = null

        availabilityThread?.quitSafely()
        availabilityThread = null
        availabilityHandler = null
    }

    // -------------------------
    // Cleanup
    // -------------------------

    fun release() {
        removeAvailabilityListener()

        cameraThread?.quitSafely()
        cameraThread = null
        cameraHandler = null
    }

    companion object {
        const val FRONT =
        CameraCharacteristics.LENS_FACING_FRONT

        const val BACK =
        CameraCharacteristics.LENS_FACING_BACK

        const val EXTERNAL =
        CameraCharacteristics.LENS_FACING_EXTERNAL
    }
}

// -------------------------
// Factory
// -------------------------

fun Context.ktCameraManager(): KtCameraManager =
KtCameraManager(this)
