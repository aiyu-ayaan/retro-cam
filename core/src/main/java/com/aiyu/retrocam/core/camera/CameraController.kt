package com.aiyu.retrocam.core.camera

import android.content.Context
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.os.Build
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.MeteringPoint
import android.graphics.BitmapFactory
import android.location.Location
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.aiyu.retrocam.core.gl.FilmEffect
import com.aiyu.retrocam.core.gl.FilmSurfaceProcessor
import com.aiyu.retrocam.core.gl.OffscreenProcessor
import com.aiyu.retrocam.core.gl.TexMatrix
import com.aiyu.retrocam.filter.Filter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random

/**
 * Binds Preview (filtered live by [FilmEffect]) and a max-quality ImageCapture (docs/04), and runs
 * capture -> film pass -> date stamp -> save. Create once per screen; [release] when the screen goes away.
 */
class CameraController(context: Context, initial: Filter) {
    private val appContext = context.applicationContext
    private val processor = FilmSurfaceProcessor(initial)
    private val offscreen = OffscreenProcessor()
    private var provider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null

    private val _faces = MutableStateFlow<List<FaceBox>>(emptyList())
    /** Faces on the upright preview, from the sensor's own face detector (no extra stream, no ML library). */
    val faces: StateFlow<List<FaceBox>> = _faces

    var filter: Filter
        get() = processor.filter
        set(value) { processor.filter = value }

    var strength: Float
        get() = processor.strength
        set(value) { processor.strength = value }

    /** How the phone is held (Surface.ROTATION_*): captures come out upright in landscape too. */
    var targetRotation: Int = android.view.Surface.ROTATION_0
        set(value) { field = value; imageCapture?.targetRotation = value }

    private var requestedZoom = 1f

    var flashMode: Int = ImageCapture.FLASH_MODE_OFF
        set(value) { field = value; imageCapture?.flashMode = value }

    private val fourThree = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY

    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun bind(owner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider, front: Boolean) {
        val provider = provider ?: ProcessCameraProvider.awaitInstance(appContext).also { provider = it }
        val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        val chars = selector.filter(provider.availableCameraInfos).firstOrNull()?.let(Camera2CameraInfo::from)
        _faces.value = emptyList()
        val previewBuilder = Preview.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(fourThree).build())
        val captureBuilder = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setJpegQuality(100)
            .setFlashMode(flashMode)
            .setTargetRotation(targetRotation)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(fourThree)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    // unlocks the slower high-resolution sensor modes (e.g. 50 MP)
                    .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
                    .build(),
            )
        if (chars != null) faceDetection(chars, front, previewBuilder, captureBuilder)
        val preview = previewBuilder.build().also { it.setSurfaceProvider(surfaceProvider) }
        val capture = captureBuilder.build()
        val group = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(capture)
            .addEffect(FilmEffect(processor))
            .build()
        provider.unbindAll()
        camera = provider.bindToLifecycle(owner, selector, group).also { cam ->
            // The camera reopens at 1x after pause/resume; put the chosen lens back so the UI stays true.
            cam.cameraInfo.cameraState.observe(owner) { state ->
                if (state.type == androidx.camera.core.CameraState.Type.OPEN) cam.cameraControl.setZoomRatio(requestedZoom)
            }
        }
        imageCapture = capture
    }

    /**
     * Turns on the sensor's face detector and, where offered, face-priority 3A (focus and exposure follow faces,
     * like a 2000s digicam's face detection). Faces are mapped to the upright preview for the OSD boxes.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    private fun faceDetection(chars: Camera2CameraInfo, front: Boolean, preview: Preview.Builder, capture: ImageCapture.Builder) {
        val modes = chars.getCameraCharacteristic(CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES) ?: return
        val mode = when {
            CameraMetadata.STATISTICS_FACE_DETECT_MODE_FULL in modes -> CameraMetadata.STATISTICS_FACE_DETECT_MODE_FULL
            CameraMetadata.STATISTICS_FACE_DETECT_MODE_SIMPLE in modes -> CameraMetadata.STATISTICS_FACE_DETECT_MODE_SIMPLE
            else -> return
        }
        val active = chars.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE) ?: return
        val orientation = chars.getCameraCharacteristic(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0
        val facePriority = chars.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
            ?.contains(CameraMetadata.CONTROL_SCENE_MODE_FACE_PRIORITY) == true
        for (ext in listOf(Camera2Interop.Extender(preview), Camera2Interop.Extender(capture))) {
            ext.setCaptureRequestOption(CaptureRequest.STATISTICS_FACE_DETECT_MODE, mode)
            if (facePriority) {
                ext.setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_USE_SCENE_MODE)
                ext.setCaptureRequestOption(CaptureRequest.CONTROL_SCENE_MODE, CameraMetadata.CONTROL_SCENE_MODE_FACE_PRIORITY)
            }
        }
        Camera2Interop.Extender(preview).setSessionCaptureCallback(object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(session: CameraCaptureSession, request: CaptureRequest, result: TotalCaptureResult) {
                val faces = result.get(CaptureResult.STATISTICS_FACES) ?: return
                // API 30+ zoom ratio: faces are in post-zoom coordinates spanning the active array size.
                val zoomed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && result.get(CaptureResult.CONTROL_ZOOM_RATIO) != null
                val fov = if (zoomed) android.graphics.Rect(0, 0, active.width(), active.height())
                else result.get(CaptureResult.SCALER_CROP_REGION) ?: active
                _faces.value = faces.filter { it.score >= 30 }.take(MAX_FACES).map {
                    val b = it.bounds
                    FaceMap.map(b.left, b.top, b.right, b.bottom, fov.left, fov.top, fov.right, fov.bottom, orientation, front)
                }
            }
        })
    }

    /** Zoom stops the bound camera offers: ultra-wide (below 1x) when present, 1x, then 2x and 5x within range. */
    fun zoomStops(): List<Float> {
        val state = camera?.cameraInfo?.zoomState?.value ?: return listOf(1f)
        val stops = listOf(state.minZoomRatio, 1f, 2f, 5f).filter { it in state.minZoomRatio..state.maxZoomRatio }
        return stops.map { (it * 10).toInt() / 10f }.distinct()
    }

    /** Full zoom range of the bound camera, for pinch zoom. */
    fun zoomRange(): ClosedFloatingPointRange<Float> =
        camera?.cameraInfo?.zoomState?.value?.let { it.minZoomRatio..it.maxZoomRatio } ?: 1f..1f

    fun setZoom(ratio: Float) {
        requestedZoom = ratio
        camera?.cameraControl?.setZoomRatio(ratio)
    }

    /**
     * Tap to focus and meter; the point comes from the PreviewView's metering point factory. [lock] keeps focus and
     * exposure there (AE/AF lock) until [unlockFocus]; otherwise the camera returns to continuous 3A after 5 s.
     */
    fun focus(point: MeteringPoint, lock: Boolean = false) {
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .apply { if (lock) disableAutoCancel() }
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    fun unlockFocus() {
        camera?.cameraControl?.cancelFocusAndMetering()
    }

    /** Exposure compensation steps the bound camera offers (e.g. -12..12 at 1/6 EV), or 0..0 when it has none. */
    fun exposureRange(): IntRange {
        val state = camera?.cameraInfo?.exposureState ?: return 0..0
        if (!state.isExposureCompensationSupported) return 0..0
        return state.exposureCompensationRange.lower..state.exposureCompensationRange.upper
    }

    /** EV of one exposure compensation step. */
    fun exposureStep(): Float = camera?.cameraInfo?.exposureState?.exposureCompensationStep?.toFloat() ?: 0f

    fun setExposure(index: Int) {
        val range = exposureRange()
        camera?.cameraControl?.setExposureCompensationIndex(index.coerceIn(range))
    }

    suspend fun hasFrontCamera(): Boolean {
        val provider = provider ?: ProcessCameraProvider.awaitInstance(appContext).also { provider = it }
        return provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
    }

    /** Takes one photo with the current look and saves it. Returns its MediaStore Uri. */
    suspend fun capture(dateStamp: Boolean, aspect: Aspect = Aspect.THREE_FOUR, frame: Boolean = false, watermark: WatermarkSpec? = null, location: Location? = null): Uri {
        val capture = checkNotNull(imageCapture) { "Camera not bound" }
        val look = filter
        val amount = strength
        val (jpeg, rotation) = takeJpeg(capture)
        val max = offscreen.maxSize()
        val bitmap = withContext(Dispatchers.Default) { decode(jpeg, max) }
        val seed = Random.nextFloat() * 64f
        var photo = offscreen.process(bitmap, rotation, look, amount, seed, Random.nextLong())
        return withContext(Dispatchers.IO) {
            try {
                photo = Finish.apply(photo, aspect, dateStamp, frame, watermark)
                PhotoSaver.save(appContext, photo, jpeg, location = location)
            } finally {
                photo.recycle()
            }
        }
    }

    private suspend fun takeJpeg(capture: ImageCapture): Pair<ByteArray, Int> = suspendCancellableCoroutine { cont ->
        capture.takePicture(ContextCompat.getMainExecutor(appContext), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val result = try {
                    val buffer = image.planes[0].buffer
                    ByteArray(buffer.remaining()).also(buffer::get) to image.imageInfo.rotationDegrees
                } finally {
                    image.close()
                }
                cont.resume(result)
            }

            override fun onError(exception: ImageCaptureException) = cont.resumeWithException(exception)
        })
    }

    private fun decode(jpeg: ByteArray, max: Int) = BitmapFactory.Options().run {
        inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, this)
        // Full resolution unless the GPU can't take it (docs/04); then the smallest power-of-two step down.
        inSampleSize = TexMatrix.sampleSizeFor(outWidth, outHeight, max)
        inJustDecodeBounds = false
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        inMutable = false
        checkNotNull(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, this)) { "JPEG decode failed" }
    }

    private companion object {
        const val MAX_FACES = 5
    }

    fun release() {
        provider?.unbindAll()
        processor.release()
        offscreen.close()
    }
}
