package com.aiyu.retrocam.core.gl

import android.graphics.SurfaceTexture
import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import androidx.camera.core.SurfaceOutput
import androidx.camera.core.SurfaceProcessor
import androidx.camera.core.SurfaceRequest
import com.aiyu.retrocam.filter.Filter
import java.util.concurrent.Executor

/**
 * Live preview: CameraX hands us the camera stream as a SurfaceTexture (input) and PreviewView's surface (output).
 * Every frame runs the film pipeline on this processor's own GL thread. PreviewView applies rotation, crop and the
 * front-camera mirror; we only use the transform CameraX gives (pattern of CameraX's OpenGlRenderer, docs/05).
 */
class FilmSurfaceProcessor(initial: Filter) : SurfaceProcessor {
    private val thread = HandlerThread("film-gl").apply { start() }
    private val handler = Handler(thread.looper)
    val executor: Executor = Executor { handler.post(it) }

    @Volatile var filter: Filter = initial
    @Volatile var strength: Float = 1f

    private lateinit var egl: EglCore
    private lateinit var idle: EGLSurface
    private lateinit var pipeline: FilmPipeline
    private var oesTexture = 0
    private var inputW = 1
    private var inputH = 1
    private val outputs = LinkedHashMap<SurfaceOutput, EGLSurface>()
    private val stMatrix = FloatArray(16)
    private val texMatrix = FloatArray(16)
    private var frame = 0
    private var released = false

    init {
        handler.post {
            egl = EglCore()
            idle = egl.pbuffer()
            egl.makeCurrent(idle)
            pipeline = FilmPipeline()
            oesTexture = GlUtil.oesTexture()
        }
    }

    override fun onInputSurface(request: SurfaceRequest) {
        if (released) { request.willNotProvideSurface(); return }
        val texture = SurfaceTexture(oesTexture)
        texture.setDefaultBufferSize(request.resolution.width, request.resolution.height)
        inputW = request.resolution.width
        inputH = request.resolution.height
        val surface = Surface(texture)
        texture.setOnFrameAvailableListener({ draw(it) }, handler)
        request.provideSurface(surface, executor) {
            texture.setOnFrameAvailableListener(null)
            texture.release()
            surface.release()
        }
    }

    override fun onOutputSurface(output: SurfaceOutput) {
        if (released) { output.close(); return }
        val surface = output.getSurface(executor) { event ->
            if (event.eventCode == SurfaceOutput.Event.EVENT_REQUEST_CLOSE) {
                outputs.remove(output)?.let(egl::release)
                output.close()
            }
        }
        outputs[output] = egl.windowSurface(surface)
    }

    private fun draw(texture: SurfaceTexture) {
        if (released) return
        try {
            egl.makeCurrent(outputs.values.firstOrNull() ?: idle)
            texture.updateTexImage() // must run even with no output, or the camera stalls
            texture.getTransformMatrix(stMatrix)
            val seed = (frame++ % 997) * 0.618f // live grain: a new pattern every frame
            for ((output, surface) in outputs) {
                egl.makeCurrent(surface)
                output.updateTransformMatrix(texMatrix, stMatrix)
                pipeline.render(
                    oesTexture, true, texMatrix, inputW, inputH, 0, output.size.width, output.size.height,
                    filter, strength, seed, filter.stock.id.hashCode().toLong(), // leak stays put while previewing
                )
                egl.presentationTime(surface, texture.timestamp)
                egl.swap(surface)
            }
        } catch (e: Exception) {
            Log.e("FilmSurfaceProcessor", "Preview frame failed", e)
        }
    }

    fun release() = handler.post {
        released = true
        outputs.forEach { (output, surface) -> egl.release(surface); output.close() }
        outputs.clear()
        pipeline.release()
        GlUtil.deleteTexture(oesTexture)
        egl.release(idle)
        egl.release()
        thread.quitSafely()
    }
}
