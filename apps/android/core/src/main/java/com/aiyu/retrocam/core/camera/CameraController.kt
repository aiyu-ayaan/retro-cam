package com.aiyu.retrocam.core.camera

import android.content.Context
import android.graphics.BitmapFactory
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

    var filter: Filter
        get() = processor.filter
        set(value) { processor.filter = value }

    var strength: Float
        get() = processor.strength
        set(value) { processor.strength = value }

    var flashMode: Int = ImageCapture.FLASH_MODE_OFF
        set(value) { field = value; imageCapture?.flashMode = value }

    private val fourThree = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY

    suspend fun bind(owner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider, front: Boolean) {
        val provider = provider ?: ProcessCameraProvider.awaitInstance(appContext).also { provider = it }
        val preview = Preview.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(fourThree).build())
            .build()
            .also { it.setSurfaceProvider(surfaceProvider) }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setJpegQuality(100)
            .setFlashMode(flashMode)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(fourThree)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    // unlocks the slower high-resolution sensor modes (e.g. 50 MP)
                    .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
                    .build(),
            )
            .build()
        val group = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(capture)
            .addEffect(FilmEffect(processor))
            .build()
        val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        provider.unbindAll()
        provider.bindToLifecycle(owner, selector, group)
        imageCapture = capture
    }

    suspend fun hasFrontCamera(): Boolean {
        val provider = provider ?: ProcessCameraProvider.awaitInstance(appContext).also { provider = it }
        return provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
    }

    /** Takes one photo with the current look and saves it. Returns its MediaStore Uri. */
    suspend fun capture(dateStamp: Boolean): Uri {
        val capture = checkNotNull(imageCapture) { "Camera not bound" }
        val look = filter
        val amount = strength
        val (jpeg, rotation) = takeJpeg(capture)
        val max = offscreen.maxSize()
        val bitmap = withContext(Dispatchers.Default) { decode(jpeg, max) }
        val seed = Random.nextFloat() * 64f
        val filmed = offscreen.process(bitmap, rotation, look, amount, seed, Random.nextLong())
        return withContext(Dispatchers.IO) {
            try {
                if (dateStamp) DateStamp.draw(filmed)
                PhotoSaver.save(appContext, filmed, jpeg)
            } finally {
                filmed.recycle()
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

    fun release() {
        provider?.unbindAll()
        processor.release()
        offscreen.close()
    }
}
