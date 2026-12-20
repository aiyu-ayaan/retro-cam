# 04 — Capture quality

Rule: the retro look is added on top of the best image the phone can make. It never replaces it.

## RetroCam vs the reference app

From the decompile ([02 §7](02-reverse-engineering.md#7-decompile-jadx-157)):

| | ProCCD 5.3.1 | RetroCam |
|---|---|---|
| Capture mode | MAXIMIZE_QUALITY | MAXIMIZE_QUALITY |
| Resolution strategy | aspect ratio only (CameraX default size) | `HIGHEST_AVAILABLE` + `PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE` |
| Output size | long side ≤ 4096 px (≈12.6 MP) | full sensor (clamped only by GL limit, typically 16384) |
| JPEG quality | 95 | 100 |
| EXIF | written via ExifInterface | source tags copied, orientation normalised |

## CameraX ImageCapture configuration

```kotlin
ImageCapture.Builder()
    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY) // default is MINIMIZE_LATENCY
    .setJpegQuality(100)
    .setResolutionSelector(
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY) // full sensor area
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            // unlocks the high-resolution sensor modes (e.g. 50 MP) that are slower to capture
            .setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
            .build()
    )
    .setFlashMode(flashMode)
    .build()
```

- **4:3** is the sensor's native shape. 16:9 and 1:1 crop it, so they are done later as a crop at save time.
- `takePicture(executor, OnImageCapturedCallback)` returns the JPEG in memory. We decode it once and never
  re-encode the original before filtering.
- `imageInfo.rotationDegrees` is applied in the GL pass (texture matrix), not with a second rotated bitmap,
  which saves one full-size copy.

## Processing at full resolution

- Decode as `ARGB_8888`. A 12 MP frame is 48 MB and a 50 MP frame is 200 MB, so the manifest sets `largeHeap="true"`.
- Upload as a GL texture and render to an FBO of the same size, then `glReadPixels` back.
- Clamp to `min(GL_MAX_TEXTURE_SIZE, GL_MAX_VIEWPORT_DIMS)`. Most current GPUs allow 16384. If a frame is larger
  (rare: 200 MP sensors), scale it down to the limit. Tiled rendering with a blur overlap is backlog.
- Effects that depend on size (grain size, sharpen radius) scale with the short side. Bloom renders into a
  fixed-size buffer. So the look matches the preview at any resolution.
- 8-bit RGBA through the pipeline. A 16-bit float pipeline (`RGBA16F`) to avoid banding in fades and gradients
  is backlog.

## Output

| Item | v1 | Backlog |
|------|----|---------|
| Format | JPEG, quality 100 | HEIF/AVIF 10-bit; PNG option; Ultra HDR (JPEG_R) passthrough of the gain map |
| Original | not kept | "Keep original" toggle saves the clean JPEG next to the filtered one |
| EXIF | copied from source: Make, Model, DateTimeOriginal, ExposureTime, FNumber, ISO, FocalLength; Orientation set to normal; Software = RetroCam | GPS (needs a location permission) |
| Location | `Pictures/RetroCam` via MediaStore, `IS_PENDING` while writing | user-chosen folder |

## Advanced paths (backlog)

- **Ultra HDR**: Android 14 can capture `JPEG_R` (SDR JPEG + gain map). The filter would apply to the SDR base
  and the gain map could be kept. Needs device support for 10-bit output.
  https://source.android.com/docs/core/camera/ultra-hdr
- **RAW/DNG**: Camera2 `RAW_SENSOR` gives the most dynamic range. Our own demosaic would also allow a real
  Bayer-level CCD simulation. Much larger effort.
- **CameraX Extensions** (Night, HDR): better base images in low light, where available.
- **Zero-shutter-lag**: `CAPTURE_MODE_ZERO_SHUTTER_LAG` as an opt-in "fast" mode.

## Verification checklist

- [ ] The saved file's resolution equals the largest JPEG size the device reports for the selected camera.
- [ ] EXIF fields above are present and Orientation = 1.
- [ ] With strength 0, the output looks the same as the source (no colour shift, no banding, same sharpness).
- [ ] 50 MP capture completes without OOM on a device with largeHeap.
- [ ] Front and back cameras: the saved image is upright in every device orientation.
