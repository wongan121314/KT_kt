package com.ktcamera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureFailure
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.MeteringRectangle
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.hardware.camera2.params.StreamConfigurationMap
import android.hardware.display.DisplayManager
import android.media.ExifInterface
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Factory helper for creating a [KtCamera] instance inside any [Context] (e.g. Activity, Service).
 *
 * Example:
 * ```kotlin
 * val camera = ktCamera()
 * ```
 */
fun Context.ktCamera(): KtCamera = KtCamera(this)

/**
* Factory helper for creating a [KtCamera] instance with an explicit [Context].
*/
//fun ktCamera(context: Context): KtCamera = KtCamera(context)

/**
 * Lightweight, fluent Android Camera2 helper class covering preview, photo capture,
 * video recording, hardware controls, and lifecycle callbacks.
 *
 * Minimum supported Android SDK: API 24 (Android 7.0).
 * Required permission: `android.permission.CAMERA` (and optional `android.permission.RECORD_AUDIO` for video audio).
 */
class KtCamera(context: Context) {

    private val appContext: Context = context.applicationContext
    private val cameraManager: CameraManager =
    appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())

    // =========================================================================
    // 1. Public State Properties
    // =========================================================================

    @Volatile
    var isOpen: Boolean = false
    private set

    @Volatile
    var isRecording: Boolean = false
    private set

    @Volatile
    var isPreviewing: Boolean = false
    private set

    var cameraId: String = resolveDefaultCameraId()
    private set

    var cameraDevice: CameraDevice? = null
    private set

    var previewView: View? = null
    private set

    // =========================================================================
    // Internal Camera2 & Threading State
    // =========================================================================

    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private val backgroundExecutor = Executor { command ->
        val handler = backgroundHandler
        if (handler != null) {
            handler.post(command)
        } else {
            command.run()
        }
    }

    private var captureSession: CameraCaptureSession? = null
    private var previewRequestBuilder: CaptureRequest.Builder? = null
    private var imageReader: ImageReader? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentVideoFile: File? = null

    private var textureView: TextureView? = null
    private var surfaceView: SurfaceView? = null
    private var surfaceReady: Boolean = false
    private var pendingPreview: Boolean = false
    private var isOpening: Boolean = false

    private var previewSize: Size = Size(1920, 1080)
    private var photoSize: Size = Size(1920, 1080)
    private var videoSize: Size = Size(1920, 1080)

    // Control state
    private var flashEnabled: Boolean = false
    private var torchEnabled: Boolean = false
    private var zoomLevel: Float = 1f
    private var exposureCompensation: Int = 0
    private var activeMeteringRect: MeteringRectangle? = null

    // Video configuration
    private var videoQualityHeight: Int = 1080
    private var videoFrameRate: Int = 30
    private var videoBitrate: Int = 8_000_000

    // Pending photo capture request
    private data class PendingPhotoRequest(
        val targetFile: File? = null,
        val onBitmap: ((Bitmap) -> Unit)? = null,
        val onFileSaved: ((Boolean) -> Unit)? = null
    )

    private val captureInProgress = AtomicBoolean(false)
    @Volatile
    private var pendingPhotoRequest: PendingPhotoRequest? = null

    // Listeners
    private var openedListener: (() -> Unit)? = null
    private var closedListener: (() -> Unit)? = null
    private var errorListener: ((String) -> Unit)? = null
    private var pictureTakenListener: ((Bitmap) -> Unit)? = null
    private var recordingStartedListener: (() -> Unit)? = null
    private var recordingStoppedListener: (() -> Unit)? = null

    // =========================================================================
    // 1. Creation and Configuration
    // =========================================================================

    /**
     * Selects the camera ID (e.g. `"0"` for primary back camera, `"1"` for front camera).
     * If the camera is already open, it automatically reopens with the new ID.
     */
    fun setCamera(cameraId: String): KtCamera {
        if (this.cameraId == cameraId) return this
        this.cameraId = cameraId
        if (isOpen) {
            val shouldResumePreview = isPreviewing || pendingPreview
            closeInternal(notifyClosed = false)
            pendingPreview = shouldResumePreview
            open()
        }
        return this
    }

    /**
     * Binds a [TextureView] as the live preview target.
     */
    fun setPreview(textureView: TextureView): KtCamera {
        detachPreviewCallbacks()
        this.surfaceView = null
        this.textureView = textureView
        this.previewView = textureView
        this.surfaceReady = textureView.isAvailable

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                surfaceReady = true
                configureTextureTransform(textureView, width, height)
                if (pendingPreview && isOpen && !isPreviewing) {
                    startPreview()
                }
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                configureTextureTransform(textureView, width, height)
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                surfaceReady = false
                isPreviewing = false
                return true
            }

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }

        if (surfaceReady && pendingPreview && isOpen && !isPreviewing) {
            startPreview()
        }
        return this
    }

    /**
     * Binds a [SurfaceView] as the live preview target.
     */
    fun setPreview(surfaceView: SurfaceView): KtCamera {
        detachPreviewCallbacks()
        this.textureView = null
        this.surfaceView = surfaceView
        this.previewView = surfaceView
        this.surfaceReady = surfaceView.holder.surface?.isValid == true

        surfaceView.holder.addCallback(surfaceHolderCallback)

        if (surfaceReady && pendingPreview && isOpen && !isPreviewing) {
            startPreview()
        }
        return this
    }

    private val surfaceHolderCallback = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
            surfaceReady = true
            if (pendingPreview && isOpen && !isPreviewing) {
                startPreview()
            }
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

        override fun surfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            isPreviewing = false
        }
    }

    // =========================================================================
    // 2. Camera Operations
    // =========================================================================

    /**
     * Opens the selected [cameraId] asynchronously using Camera2 [CameraManager].
     * If [startPreview] was requested, preview begins automatically once opened and surface is ready.
     */
    @SuppressLint("MissingPermission")
    fun open(): KtCamera {
        if (isOpen || isOpening) return this
        if (!hasPermission(Manifest.permission.CAMERA)) {
            dispatchError("CAMERA permission not granted.")
            return this
        }

        ensureBackgroundThread()
        isOpening = true

        try {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            selectStreamSizes(characteristics)

            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        isOpening = false
                        cameraDevice = camera
                        isOpen = true
                        dispatchMain { openedListener?.invoke() }

                        if (pendingPreview && surfaceReady) {
                            startPreview()
                        }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        isOpening = false
                        camera.close()
                        cameraDevice = null
                        isOpen = false
                        isPreviewing = false
                        isRecording = false
                        dispatchMain { closedListener?.invoke() }
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        isOpening = false
                        camera.close()
                        cameraDevice = null
                        isOpen = false
                        isPreviewing = false
                        isRecording = false
                        dispatchError("CameraDevice error code: $error")
                    }
                },
                backgroundHandler
            )
        } catch (e: CameraAccessException) {
            isOpening = false
            dispatchError("Failed to access camera $cameraId: ${e.message}")
        } catch (e: SecurityException) {
            isOpening = false
            dispatchError("SecurityException opening camera: ${e.message}")
        } catch (e: IllegalArgumentException) {
            isOpening = false
            dispatchError("Invalid camera ID '$cameraId': ${e.message}")
        }

        return this
    }

    /**
     * Stops preview/recording if active, closes the [CameraDevice], and releases resources.
     */
    fun close() {
        pendingPreview = false
        closeInternal(notifyClosed = true)
        stopBackgroundThread()
    }

    /**
     * Switches between front and rear cameras (or cycles through available cameras)
     * and preserves open/previewing state.
     */
    fun switchCamera(): KtCamera {
        val nextId = findNextCameraId() ?: run {
            dispatchError("No alternate camera available on this device.")
            return this
        }
        return setCamera(nextId)
    }

    /**
     * Starts the live camera preview feed on the attached [TextureView] or [SurfaceView].
     * If the camera or surface is not yet ready, preview will start automatically once both are ready.
     */
    fun startPreview(): KtCamera {
        pendingPreview = true
        val device = cameraDevice
        if (!isOpen || device == null) {
            return this
        }
        if (!surfaceReady) {
            return this
        }
        if (isRecording) {
            return this
        }

        val previewSurface = obtainPreviewSurface() ?: return this
        ensureBackgroundThread()

        try {
            closeSessionOnly()
            setupImageReader()

            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                applyControls(this, forStillCapture = false)
            }
            previewRequestBuilder = builder

            val outputs = listOfNotNull(previewSurface, imageReader?.surface)
            createSessionCompat(
                device = device,
                surfaces = outputs,
                callback = object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (cameraDevice == null) return
                        captureSession = session
                        isPreviewing = true
                        updateRepeatingPreview()
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        isPreviewing = false
                        dispatchError("Failed to configure preview capture session.")
                    }
                }
            )
        } catch (e: CameraAccessException) {
            dispatchError("Failed to start preview: ${e.message}")
        }

        return this
    }

    /**
     * Stops the active camera preview session without closing the [CameraDevice].
     */
    fun stopPreview() {
        pendingPreview = false
        isPreviewing = false
        try {
            captureSession?.stopRepeating()
        } catch (_: Exception) {
        }
        closeSessionOnly()
    }

    // =========================================================================
    // 3. Photo Capture
    // =========================================================================

    /**
     * Captures a still JPEG photo and returns a properly oriented [Bitmap] on the main thread.
     */
    fun takePicture(onBitmap: (Bitmap) -> Unit) {
        executeStillCapture(PendingPhotoRequest(onBitmap = onBitmap))
    }

    /**
     * Captures a still JPEG photo and saves it directly to [file], reporting success on the main thread.
     */
    fun takePicture(file: File, onSaved: (Boolean) -> Unit) {
        executeStillCapture(PendingPhotoRequest(targetFile = file, onFileSaved = onSaved))
    }

    private fun executeStillCapture(request: PendingPhotoRequest) {
        val device = cameraDevice
        val session = captureSession
        val readerSurface = imageReader?.surface

        if (!isOpen || device == null || session == null || readerSurface == null) {
            dispatchError("Cannot take picture: camera preview session is not active.")
            request.onFileSaved?.let { cb -> dispatchMain { cb(false) } }
            return
        }

        if (!captureInProgress.compareAndSet(false, true)) {
            dispatchError("A photo capture is already in progress.")
            request.onFileSaved?.let { cb -> dispatchMain { cb(false) } }
            return
        }

        pendingPhotoRequest = request

        try {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val stillBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(readerSurface)
                set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation(characteristics))
                applyControls(this, forStillCapture = true)
            }

            session.capture(
                stillBuilder.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) {
                        if (!isRecording && isPreviewing) {
                            updateRepeatingPreview()
                        }
                    }

                    override fun onCaptureFailed(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        failure: CaptureFailure
                    ) {
                        captureInProgress.set(false)
                        val failedReq = pendingPhotoRequest
                        pendingPhotoRequest = null
                        failedReq?.onFileSaved?.let { cb -> dispatchMain { cb(false) } }
                        dispatchError("Photo capture failed (reason=${failure.reason}).")
                    }
                },
                backgroundHandler
            )
        } catch (e: CameraAccessException) {
            captureInProgress.set(false)
            pendingPhotoRequest = null
            request.onFileSaved?.let { cb -> dispatchMain { cb(false) } }
            dispatchError("Photo capture error: ${e.message}")
        }
    }

    // =========================================================================
    // 4. Video Recording
    // =========================================================================

    /**
     * Sets target video resolution height in pixels (e.g. `480`, `720`, `1080`, `2160`).
     */
    fun setVideoQuality(height: Int): KtCamera {
        videoQualityHeight = height.coerceAtLeast(240)
        return this
    }

    /**
     * Sets target video recording frame rate (e.g. `30`, `60`).
     */
    fun setVideoFrameRate(fps: Int): KtCamera {
        videoFrameRate = fps.coerceIn(15, 120)
        return this
    }

    /**
     * Sets target video encoding bitrate in bits per second (e.g. `8_000_000` for 8 Mbps).
     */
    fun setVideoBitrate(bitrate: Int): KtCamera {
        videoBitrate = bitrate.coerceAtLeast(500_000)
        return this
    }

    /**
     * Begins MP4 video recording using [MediaRecorder] paired with the active preview surface.
     */
    fun startVideo(): KtCamera {
        if (isRecording) return this
        val device = cameraDevice
        if (!isOpen || device == null) {
            dispatchError("Cannot start video: camera is not open.")
            return this
        }
        val previewSurface = obtainPreviewSurface()
        if (previewSurface == null || !surfaceReady) {
            dispatchError("Cannot start video: preview surface is not ready.")
            return this
        }

        ensureBackgroundThread()

        try {
            closeSessionOnly()

            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            if (map != null) {
                videoSize = chooseVideoSize(map, videoQualityHeight)
            }

            val outputFile = createDefaultVideoFile()
            currentVideoFile = outputFile

            val recorder = createMediaRecorder().apply {
                val hasAudio = hasPermission(Manifest.permission.RECORD_AUDIO)
                if (hasAudio) {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                }
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(outputFile.absolutePath)
                setVideoEncodingBitRate(videoBitrate)
                setVideoFrameRate(videoFrameRate)
                setVideoSize(videoSize.width, videoSize.height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (hasAudio) {
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(128_000)
                    setAudioSamplingRate(44_100)
                }
                setOrientationHint(computeJpegOrientation(characteristics))
                prepare()
            }
            mediaRecorder = recorder

            val recorderSurface = recorder.surface
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                addTarget(previewSurface)
                addTarget(recorderSurface)
                applyControls(this, forStillCapture = false)
            }
            previewRequestBuilder = builder

            createSessionCompat(
                device = device,
                surfaces = listOf(previewSurface, recorderSurface),
                callback = object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (cameraDevice == null) {
                            releaseMediaRecorder()
                            return
                        }
                        captureSession = session
                        isPreviewing = true
                        updateRepeatingPreview()

                        try {
                            recorder.start()
                            isRecording = true
                            dispatchMain { recordingStartedListener?.invoke() }
                        } catch (e: RuntimeException) {
                            isRecording = false
                            releaseMediaRecorder()
                            dispatchError("Failed to start MediaRecorder: ${e.message}")
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        isRecording = false
                        releaseMediaRecorder()
                        dispatchError("Failed to configure video recording session.")
                    }
                }
            )
        } catch (e: Exception) {
            isRecording = false
            releaseMediaRecorder()
            dispatchError("Video recording setup failed: ${e.message}")
        }

        return this
    }

    /**
     * Stops active video recording, finalizes the MP4 file, restores normal preview if active,
     * and delivers the saved [File] to [onSaved].
     */
    fun stopVideo(onSaved: ((File) -> Unit)? = null) {
        if (!isRecording) return

        val savedFile = currentVideoFile
        isRecording = false

        try {
            captureSession?.stopRepeating()
            captureSession?.abortCaptures()
        } catch (_: Exception) {
        }

        var stopSucceeded = false
        try {
            mediaRecorder?.stop()
            stopSucceeded = true
        } catch (e: RuntimeException) {
            savedFile?.delete()
            dispatchError("Video stop failed (recording may be too short): ${e.message}")
        } finally {
            releaseMediaRecorder()
            closeSessionOnly()
        }

        if (isOpen && pendingPreview && surfaceReady) {
            startPreview()
        }

        dispatchMain {
            recordingStoppedListener?.invoke()
            if (stopSucceeded && savedFile != null && savedFile.exists()) {
                onSaved?.invoke(savedFile)
            }
        }
    }

    // =========================================================================
    // 5. Camera Controls
    // =========================================================================

    /**
     * Enables or disables automatic/always flash for still photo capture.
     */
    fun setFlash(enabled: Boolean): KtCamera {
        flashEnabled = enabled
        if (isOpen && isPreviewing) {
            updateRepeatingPreview()
        }
        return this
    }

    /**
     * Enables or disables continuous torch (flashlight) illumination during preview and recording.
     */
    fun setTorch(enabled: Boolean): KtCamera {
        torchEnabled = enabled
        if (isOpen && isPreviewing) {
            updateRepeatingPreview()
        }
        return this
    }

    /**
     * Applies digital/optical zoom ratio (clamped to the hardware's supported range, minimum `1f`).
     */
    fun setZoom(zoom: Float): KtCamera {
        zoomLevel = max(1f, zoom)
        if (isOpen && isPreviewing) {
            updateRepeatingPreview()
        }
        return this
    }

    /**
     * Triggers tap-to-focus at `(x, y)`.
     * Coordinates can be normalized (`0f..1f`) or raw pixel coordinates relative to [previewView].
     */
    fun setFocus(x: Float, y: Float): KtCamera {
        val device = cameraDevice
        val session = captureSession
        val builder = previewRequestBuilder

        if (!isOpen || device == null || session == null || builder == null) {
            return this
        }

        try {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val sensorRect = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            ?: return this

            val view = previewView
            val normX = if (x > 1f && view != null && view.width > 0) {
                (x / view.width.toFloat()).coerceIn(0f, 1f)
            } else {
                x.coerceIn(0f, 1f)
            }
            val normY = if (y > 1f && view != null && view.height > 0) {
                (y / view.height.toFloat()).coerceIn(0f, 1f)
            } else {
                y.coerceIn(0f, 1f)
            }

            val focusRect = computeMeteringRect(sensorRect, normX, normY, characteristics)
            activeMeteringRect = focusRect

            builder.set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(focusRect))
            builder.set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(focusRect))
            builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)

            session.capture(
                builder.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult
                    ) {
                        builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
                        updateRepeatingPreview()
                    }
                },
                backgroundHandler
            )
        } catch (e: CameraAccessException) {
            dispatchError("Failed to set focus: ${e.message}")
        }

        return this
    }

    /**
     * Adjusts exposure compensation index (clamped to `CONTROL_AE_COMPENSATION_RANGE`).
     */
    fun setExposure(ev: Int): KtCamera {
        exposureCompensation = ev
        if (isOpen && isPreviewing) {
            updateRepeatingPreview()
        }
        return this
    }

    // =========================================================================
    // 6. Listeners
    // =========================================================================

    fun onOpened(listener: () -> Unit): KtCamera {
        openedListener = listener
        return this
    }

    fun onClosed(listener: () -> Unit): KtCamera {
        closedListener = listener
        return this
    }

    fun onError(listener: (String) -> Unit): KtCamera {
        errorListener = listener
        return this
    }

    fun onPictureTaken(listener: (Bitmap) -> Unit): KtCamera {
        pictureTakenListener = listener
        return this
    }

    fun onRecordingStarted(listener: () -> Unit): KtCamera {
        recordingStartedListener = listener
        return this
    }

    fun onRecordingStopped(listener: () -> Unit): KtCamera {
        recordingStoppedListener = listener
        return this
    }

    // =========================================================================
    // Internal Helpers
    // =========================================================================

    private fun applyControls(builder: CaptureRequest.Builder, forStillCapture: Boolean) {
        val characteristics = try {
            cameraManager.getCameraCharacteristics(cameraId)
        } catch (_: Exception) {
            return
        }

        val afModes = characteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
        if (afModes != null) {
            val preferredAf = if (isRecording) {
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
            } else {
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            }
            when {
                afModes.contains(preferredAf) -> builder.set(CaptureRequest.CONTROL_AF_MODE, preferredAf)
                afModes.contains(CaptureRequest.CONTROL_AF_MODE_AUTO) ->
                builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
            }
        }

        activeMeteringRect?.let { rect ->
            val maxAfRegions = characteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
            if (maxAfRegions > 0) {
                builder.set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(rect))
            }
            val maxAeRegions = characteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0
            if (maxAeRegions > 0) {
                builder.set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(rect))
            }
        }

        val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        if (hasFlash) {
            when {
                torchEnabled -> {
                    builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                    builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
                }
                flashEnabled && forStillCapture -> {
                    builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH)
                    builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_SINGLE)
                }
                flashEnabled -> {
                    builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH)
                    builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                }
                else -> {
                    builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                    builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                }
            }
        } else {
            builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        }

        val evRange = characteristics.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
        if (evRange != null) {
            val clampedEv = exposureCompensation.coerceIn(evRange.lower, evRange.upper)
            builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, clampedEv)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val zoomRange = characteristics.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
            if (zoomRange != null) {
                val clampedZoom = zoomLevel.coerceIn(zoomRange.lower, zoomRange.upper)
                builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, clampedZoom)
            }
        } else {
            val sensorRect = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            val maxZoom = characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
            if (sensorRect != null && maxZoom > 1f) {
                val clampedZoom = zoomLevel.coerceIn(1f, maxZoom)
                val cropW = (sensorRect.width() / clampedZoom).roundToInt()
                val cropH = (sensorRect.height() / clampedZoom).roundToInt()
                val left = (sensorRect.width() - cropW) / 2
                val top = (sensorRect.height() - cropH) / 2
                builder.set(
                    CaptureRequest.SCALER_CROP_REGION,
                    Rect(left, top, left + cropW, top + cropH)
                )
            }
        }
    }

    private fun updateRepeatingPreview() {
        val session = captureSession ?: return
        val builder = previewRequestBuilder ?: return
        try {
            applyControls(builder, forStillCapture = false)
            session.setRepeatingRequest(builder.build(), null, backgroundHandler)
        } catch (e: CameraAccessException) {
            dispatchError("Failed to update preview request: ${e.message}")
        } catch (_: IllegalStateException) {
        }
    }

    private fun setupImageReader() {
        imageReader?.close()
        imageReader = ImageReader.newInstance(photoSize.width, photoSize.height, ImageFormat.JPEG, 2).apply {
            setOnImageAvailableListener({ reader ->
                    val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    val bytes = try {
                        val buffer = image.planes[0].buffer
                        ByteArray(buffer.remaining()).also { buffer.get(it) }
                    } finally {
                        image.close()
                        captureInProgress.set(false)
                    }

                    val request = pendingPhotoRequest
                    pendingPhotoRequest = null

                    var savedOk = false
                    if (request?.targetFile != null) {
                        savedOk = try {
                            request.targetFile.parentFile?.mkdirs()
                            FileOutputStream(request.targetFile).use { fos ->
                                fos.write(bytes)
                                fos.flush()
                            }
                            true
                        } catch (e: Exception) {
                            dispatchError("Failed to save photo: ${e.message}")
                            false
                        }
                    }

                    val needsBitmap = request?.onBitmap != null || pictureTakenListener != null
                    val bitmap = if (needsBitmap) decodeUprightBitmap(bytes) else null

                    dispatchMain {
                        if (request?.onFileSaved != null) {
                            request.onFileSaved.invoke(savedOk)
                        }
                        if (bitmap != null) {
                            request?.onBitmap?.invoke(bitmap)
                            pictureTakenListener?.invoke(bitmap)
                        }
                    }
                }, backgroundHandler)
        }
    }

    private fun decodeUprightBitmap(jpegBytes: ByteArray): Bitmap? {
        val raw = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) ?: return null
        val rotationDegrees = try {
            val exif = ExifInterface(ByteArrayInputStream(jpegBytes))
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
        if (rotationDegrees == 0f) return raw

        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }

    private fun obtainPreviewSurface(): Surface? {
        textureView?.let { tv ->
            val st = tv.surfaceTexture ?: return null
            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            return Surface(st)
        }
        surfaceView?.let { sv ->
            val holder = sv.holder
            return if (holder.surface?.isValid == true) holder.surface else null
        }
        return null
    }

    private fun configureTextureTransform(view: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth == 0 || viewHeight == 0) return
        val rotation = getDisplayRotation()
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = RectF(0f, 0f, previewSize.height.toFloat(), previewSize.width.toFloat())
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val scale = max(
                viewHeight.toFloat() / previewSize.height,
                viewWidth.toFloat() / previewSize.width
            )
            matrix.postScale(scale, scale, centerX, centerY)
            matrix.postRotate((90 * (rotation - 2)).toFloat(), centerX, centerY)
        } else if (rotation == Surface.ROTATION_180) {
            matrix.postRotate(180f, centerX, centerY)
        }

        dispatchMain {
            view.setTransform(matrix)
        }
    }

    private fun computeMeteringRect(
        sensorRect: Rect,
        normX: Float,
        normY: Float,
        characteristics: CameraCharacteristics
    ): MeteringRectangle {
        val sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        val lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING)

        var sx = normX
        var sy = normY
        when (sensorOrientation) {
            90 -> {
                sx = normY
                sy = 1f - normX
            }
            270 -> {
                sx = 1f - normY
                sy = normX
            }
            180 -> {
                sx = 1f - normX
                sy = 1f - normY
            }
        }
        if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            sy = 1f - sy
        }

        val halfSize = min(sensorRect.width(), sensorRect.height()) / 10
        val centerX = (sensorRect.left + sx * sensorRect.width()).roundToInt()
        val centerY = (sensorRect.top + sy * sensorRect.height()).roundToInt()

        val left = (centerX - halfSize).coerceIn(sensorRect.left, sensorRect.right - 1)
        val top = (centerY - halfSize).coerceIn(sensorRect.top, sensorRect.bottom - 1)
        val right = (centerX + halfSize).coerceIn(left + 1, sensorRect.right)
        val bottom = (centerY + halfSize).coerceIn(top + 1, sensorRect.bottom)

        return MeteringRectangle(
            left,
            top,
            right - left,
            bottom - top,
            MeteringRectangle.METERING_WEIGHT_MAX
        )
    }

    private fun computeJpegOrientation(characteristics: CameraCharacteristics): Int {
        val sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0
        val lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING)
        val deviceDegrees = when (getDisplayRotation()) {
            Surface.ROTATION_0 -> 0
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + deviceDegrees) % 360
        } else {
            (sensorOrientation - deviceDegrees + 360) % 360
        }
    }

    private fun getDisplayRotation(): Int {
        val displayManager = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    private fun selectStreamSizes(characteristics: CameraCharacteristics) {
        val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return

        val jpegSizes = map.getOutputSizes(ImageFormat.JPEG)
        if (!jpegSizes.isNullOrEmpty()) {
            photoSize = jpegSizes.maxByOrNull { it.width * it.height } ?: photoSize
        }

        val previewSizes = map.getOutputSizes(SurfaceTexture::class.java)
        if (!previewSizes.isNullOrEmpty()) {
            previewSize = chooseBestSize(previewSizes, 1920, 1080)
        }

        videoSize = chooseVideoSize(map, videoQualityHeight)
    }

    private fun chooseVideoSize(map: StreamConfigurationMap, targetHeight: Int): Size {
        val sizes = map.getOutputSizes(MediaRecorder::class.java) ?: return Size(1920, 1080)
        val candidates = sizes.filter { it.height <= targetHeight && it.width <= targetHeight * 2 }
        return candidates.maxByOrNull { it.width * it.height }
        ?: sizes.minByOrNull { abs(it.height - targetHeight) }
        ?: Size(1920, 1080)
    }

    private fun chooseBestSize(sizes: Array<Size>, targetW: Int, targetH: Int): Size {
        val targetArea = targetW * targetH
        return sizes
        .filter { it.width <= 1920 && it.height <= 1080 }
        .minByOrNull { abs(it.width * it.height - targetArea) }
        ?: sizes.first()
    }

    private fun resolveDefaultCameraId(): String {
        return try {
            val ids = cameraManager.cameraIdList
            ids.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: ids.firstOrNull() ?: "0"
        } catch (_: Exception) {
            "0"
        }
    }

    private fun findNextCameraId(): String? {
        return try {
            val ids = cameraManager.cameraIdList
            if (ids.size <= 1) return null
            val currentFacing = cameraManager.getCameraCharacteristics(cameraId)
            .get(CameraCharacteristics.LENS_FACING)
            val targetFacing = if (currentFacing == CameraCharacteristics.LENS_FACING_BACK) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }
            ids.firstOrNull { id ->
                id != cameraId &&
                cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.LENS_FACING) == targetFacing
            } ?: ids[(ids.indexOf(cameraId) + 1) % ids.size]
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun createSessionCompat(
        device: CameraDevice,
        surfaces: List<Surface>,
        callback: CameraCaptureSession.StateCallback
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val configs = surfaces.map { OutputConfiguration(it) }
            val sessionConfig = SessionConfiguration(
                SessionConfiguration.SESSION_REGULAR,
                configs,
                backgroundExecutor,
                callback
            )
            device.createCaptureSession(sessionConfig)
        } else {
            device.createCaptureSession(surfaces, callback, backgroundHandler)
        }
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            MediaRecorder()
        }
    }

    private fun createDefaultVideoFile(): File {
        val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: appContext.cacheDir
        if (!dir.exists()) dir.mkdirs()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(dir, "VID_$timestamp.mp4")
    }

    private fun closeInternal(notifyClosed: Boolean) {
        if (isRecording) {
            try {
                mediaRecorder?.stop()
            } catch (_: Exception) {
            }
            isRecording = false
        }
        releaseMediaRecorder()
        closeSessionOnly()

        imageReader?.close()
        imageReader = null

        val wasOpen = isOpen
        cameraDevice?.close()
        cameraDevice = null
        isOpen = false
        isOpening = false
        isPreviewing = false
        captureInProgress.set(false)
        pendingPhotoRequest = null

        if (notifyClosed && wasOpen) {
            dispatchMain { closedListener?.invoke() }
        }
    }

    private fun closeSessionOnly() {
        try {
            captureSession?.close()
        } catch (_: Exception) {
        }
        captureSession = null
        previewRequestBuilder = null
    }

    private fun releaseMediaRecorder() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
    }

    private fun detachPreviewCallbacks() {
        textureView?.surfaceTextureListener = null
        surfaceView?.holder?.removeCallback(surfaceHolderCallback)
    }

    private fun ensureBackgroundThread() {
        if (backgroundThread == null) {
            backgroundThread = HandlerThread("KtCameraBackground").apply { start() }
            backgroundHandler = Handler(backgroundThread!!.looper)
        }
    }

    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join(500)
        } catch (_: InterruptedException) {
        }
        backgroundThread = null
        backgroundHandler = null
    }

    private fun hasPermission(permission: String): Boolean {
        return appContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun dispatchMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun dispatchError(message: String) {
        dispatchMain { errorListener?.invoke(message) }
    }
}
