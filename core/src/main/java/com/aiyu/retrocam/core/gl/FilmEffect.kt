package com.aiyu.retrocam.core.gl

import android.util.Log
import androidx.camera.core.CameraEffect

/** Puts [FilmSurfaceProcessor] between the camera and the preview. Captures are filtered offline instead (docs/05). */
class FilmEffect(processor: FilmSurfaceProcessor) : CameraEffect(
    PREVIEW,
    processor.executor,
    processor,
    { Log.e("FilmEffect", "Preview effect failed", it) },
)
