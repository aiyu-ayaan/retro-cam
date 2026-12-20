# 05 — Architecture

## Gradle layout (same as `domus/apps/android`)

```
apps/android/
  settings.gradle.kts      rootProject "RetroCam"; include :app, :core, :ui-shared
  gradle/libs.versions.toml  agp 9.4.0, kotlin 2.4.10, compose BOM 2026.08.00,
                             material3 1.5.0-alpha26, graphics-shapes 1.0.1, CameraX 1.7.0, exifinterface 1.4.1
  gradle/wrapper/          Gradle 9.7.1
  app/        com.aiyu.retrocam       screens; flavors dev (.dev suffix) and prod; keystore.properties signing
  core/       com.aiyu.retrocam.core  CameraX, GL film pipeline, film recipes, saving. No UI.
  ui-shared/  com.aiyu.retrocam.ui    MaterialExpressiveTheme, motion, shared components
```

minSdk 29 (scoped storage), targetSdk 36, compileSdk 37, Java 17. Expressive opt-ins are set in the `kotlin {}`
blocks, as in domus. A baseline-profile module, like domus has, is backlog.

## Filter modules

```
filters/api/        com.aiyu.retrocam.filter   FilmStock (parameters), FilterProvider, Filter, Filters
filters/<id>/       com.aiyu.retrocam.filter.<id>   one look: a FilterProvider + its META-INF/services entry
```

- Plain Kotlin/JVM modules (`kotlin.jvm` plugin): no Android, unit-testable, cheap to build.
- `settings.gradle.kts` includes every `filters/*` folder that has a `build.gradle.kts`, and `app` depends on all of
  them except `api`. `Filters.all` loads the providers with `ServiceLoader`, sorted by `order` (built-ins use steps
  of 10), and fails fast on a duplicate id. `FiltersTest` (app) pins the built-in list.
- **New look** from existing parameters: copy a folder under `filters/`, change the id, class and values. No other edit.
- **New effect for one look**: the provider's optional `extraPass` (GLSL ES 1.00 fragment source) runs after the
  shared final pass on preview and capture. Uniforms: `sampler2D uTex`, `vec2 uRes`, `float uStrength`,
  `float uSeed`; varying `vec2 vUV`. The pipeline compiles it once per look (Phase 2).
- **New effect for every look**: add a parameter to `FilmStock` (default = off) and to the shared shader.

## core packages

| Package | Classes | Job |
|---------|---------|-----|
| `gl` | `Shaders`, `GlUtil`, `EglCore`, `FilmPipeline`, `FilmEffect`, `FilmSurfaceProcessor`, `OffscreenProcessor`, `TexMatrix` | GLSL sources, program/FBO helpers, the pass chain, CameraX `CameraEffect` + `SurfaceProcessor` for the live preview, EGL pbuffer processor for captures |
| `camera` | `CameraController`, `PhotoSaver`, `DateStamp` | binding Preview + ImageCapture, capture → process → save, EXIF copy |

## GL pipeline (shared by preview and capture)

Passes and buffers:

1. **Bright pass**: input (OES or 2D) → `bloomA` (long side 384–512) through `uTexMatrix`.
2. **Blur H** `bloomA → bloomB`, **blur V** `bloomB → bloomA`, ×2 iterations.
3. **Final**: input + `bloomA` → screen (preview) or full-size FBO (capture).

Only the input sampler differs: `samplerExternalOES` for the camera stream, `sampler2D` for a decoded bitmap.
The bright and final programs are compiled in two variants by text substitution. No copy pass is needed.

GLSL ES 1.00 shaders run in an ES 3.0 context, with `highp` in fragment shaders (needed for large `gl_FragCoord`
in noise hashes).

## Coordinate maths

`aUV` is the output position in "visual, y-down" terms. The input coordinate is `uTexMatrix · (aUV, 0, 1)`.

Rotation and mirror matrix `R(deg, mirror)` (affine, `u' = a·u + b·v + c`, `v' = d·u + e·v + f`):

| deg | u' | v' |
|-----|----|----|
| 0 | u | v |
| 90 | v | 1 − u |
| 180 | 1 − u | 1 − v |
| 270 | 1 − v | u |

Mirror (front-camera preview) substitutes `u → 1 − u` first.

- **Capture** (2D texture from bitmap, read back with `glReadPixels`): the GL bottom-up conventions cancel out,
  so `uTexMatrix = R(rotationDegrees)` and the output size is swapped for 90/270.
- **Preview**: no rotation maths of our own. The preview runs as a CameraX `CameraEffect` (target `PREVIEW`)
  whose `SurfaceProcessor` gets an input `SurfaceRequest` and an output `SurfaceOutput`. We draw with
  `uTexMatrix = SurfaceOutput.updateTransformMatrix(...)`, and `PreviewView` applies the display
  rotation, crop and front-camera mirror. This is the pattern the reference app uses (`fk/t.java`, based on
  CameraX's OpenGlRenderer). It removes the unverified preview-orientation maths from the earlier design.

`R` is pure Kotlin and gets a JVM unit test.

## Threading

| Thread | Work |
|--------|------|
| Main | Compose UI, CameraX binding |
| `FilmSurfaceProcessor` GL thread (its own executor, passed to `CameraEffect`) | `updateTexImage`, preview passes, render per `onFrameAvailable` into the `SurfaceOutput` |
| Single-thread executor "film-processor" | owns an EGL pbuffer context (created once, reused). Decode → upload → passes → readback → date stamp → JPEG encode → EXIF → MediaStore |
| CameraX executor | capture callback; hands the JPEG bytes to film-processor |

The UI shows a `LoadingIndicator` on the shutter while a capture is processing. Each capture is queued.
Backlog: allow a second shot while the first is still processing.

## Capture flow

```
shutter → ImageCapture.takePicture (MAXIMIZE_QUALITY, JPEG 100)
  → JPEG bytes + rotationDegrees
  → BitmapFactory.decode (ARGB_8888, scaled to the GL limit only if needed)
  → OffscreenProcessor.process(bitmap, stock, strength, seed, rotation)
  → DateStamp.draw (if enabled)
  → compress JPEG q100 to a cache temp file → ExifInterface copy tags → MediaStore insert (IS_PENDING) → copy → publish
  → thumbnail (scaled) to UI; tap opens ACTION_VIEW on the saved Uri
```

## Testing

- JVM: `TexMatrix` rotation and mirror cases, size clamping (`fitWithin(w, h, max)`), date stamp formatting.
- Device: capture orientation matrix (see 04); preview orientation is CameraX's job but still checked, preview-to-capture look parity (screenshot vs saved file at the same strength),
  capture time and memory at 12 MP and 50 MP.
