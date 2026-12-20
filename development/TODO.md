# RetroCam — TODO

Docs: [docs/README.md](docs/README.md). Implementation is on hold until the docs are reviewed.

## Phase 0 — Research and docs
- [x] Unpack and inventory the ProCCD 5.3.1 APKM (splits, native libs, assets) — [02](docs/02-reverse-engineering.md)
- [x] Map its shader modules to effect techniques — [02 §4](docs/02-reverse-engineering.md)
- [x] Web research: halation, grain, CCD smear and blooming, CameraX quality, M3 Expressive — [03](docs/03-filter-recipes.md), [04](docs/04-capture-quality.md)
- [x] Define the effect maths and eight v1 stocks — [03](docs/03-filter-recipes.md)
- [x] Architecture and module layout (domus style) — [05](docs/05-architecture.md)
- [x] UI spec — [06](docs/06-ui-design.md)
- [x] Decompile `base.apk` with jadx 1.5.7 and document the capture and render classes — [02 §7](docs/02-reverse-engineering.md#7-decompile-jadx-157); output in `reference/proccd/` (gitignored)
- [ ] Review the docs (owner)

## Phase 1 — Project setup (`apps/android`)
- [x] Wrapper (Gradle 9.7.1), launcher icon, `FilmStock`
- [x] Brand: Instant logo kit, new launcher icon, element-by-element animated splash (`docs/08-brand.md`, #9)
- [x] Filter modules: `filters/api` + one module per look, auto-included, found by `ServiceLoader`
- [x] `settings.gradle.kts`, root and module `build.gradle.kts`, `libs.versions.toml` (versions in [05](docs/05-architecture.md))
- [x] `app` manifest (CAMERA, `largeHeap`, GLES 3), dev/prod flavors
- [x] `./gradlew :app:assembleDevDebug` builds

## Phase 2 — Film pipeline (`core/gl`)
- [x] `Shaders`: bright, blur, final (OES + 2D variants)
- [x] `GlUtil`: program compile/link with logs, FBO + texture helpers, GL limit query
- [x] `TexMatrix` + JVM unit tests (0/90/180/270 × mirror)
- [x] `FilmPipeline`: passes, uniforms from `FilmStock`, strength, seed
- [x] `OffscreenProcessor`: EGL pbuffer on a single thread, upload, render, readback

## Phase 3 — Camera (`core/camera`)
- [x] `CameraController`: Preview into a `SurfaceTexture`, ImageCapture at max quality ([04](docs/04-capture-quality.md)), flash, flip
- [x] `FilmEffect` + `FilmSurfaceProcessor` (CameraX `CameraEffect` on PREVIEW, shown in `PreviewView`)
- [ ] Front-camera screen flash (`FLASH_MODE_SCREEN` + `ScreenFlash`)
- [x] `PhotoSaver`: JPEG q100, EXIF copy, MediaStore `Pictures/RetroCam`
- [x] `DateStamp` drawing + format tests

## Phase 4 — UI (`ui-shared`, `app`)
- [x] `RetroCamTheme` (MaterialExpressiveTheme, warm dark scheme, contrast checked)
- [x] Shared-transition plumbing (`ui-shared/motion`), `FilmLens` hero, landing screen (first launch)
- [x] Permission screen (rationale, "Open settings" after a permanent refusal, resume re-check)
- [x] Camera screen v0 (camera-app layout): top flash/date, 3:4 live viewfinder, film strip, last photo · shutter (LoadingIndicator) · flip, capture flash, haptics
- [ ] Camera screen: viewfinder, floating toolbar, morphing film picker, shutter + LoadingIndicator, thumbnail, flip
- [ ] Strength sheet, flash modes, date toggle, volume-key shutter, haptics, reduced motion
- [ ] Accessibility pass ([06](docs/06-ui-design.md) checklist)

- [ ] First capture verified on device (file saved, EXIF, orientation)

## Phase 5 — Device verification
- [ ] Orientation: back/front × 4 device orientations, preview and saved file upright
- [ ] Preview and capture look parity per stock
- [ ] Full-resolution capture: 12 MP and 50 MP, timing and memory, no OOM
- [ ] Tune all eight stocks against reference shots ([03 tuning](docs/03-filter-recipes.md#tuning-method-v1-task))

## Backlog
- [ ] Keep-original toggle; HEIF 10-bit / PNG output; Ultra HDR gain-map passthrough
- [ ] RGBA16F pipeline (no banding); tiled rendering above the GL texture limit
- [ ] Bayer re-mosaic CCD noise; GPU JPEG DCT artefact simulation; CCD vertical smear on blown highlights
- [ ] Edge-based halation mask option; flare; structure/clarity
- [ ] Optional native digicam resolution (e.g. 3 MP) with matching sharpening
- [ ] Aspect crops (1:1 instant, 3:2, 16:9) and instant-film frame
- [ ] `.cube` LUT import for user looks; import from gallery and re-film
- [ ] Manual ISO / shutter / white balance via Camera2Interop (as the reference app does)
- [x] Tap to focus and expose, zoom stops (ultra-wide / 1x / 2x / 5x), face detection with face-priority 3A
- [ ] Timer, grid, CameraX Extensions (Night/HDR), ZSL mode
- [ ] Settings persistence (DataStore); last stock remembered
- [ ] Landscape and large-screen layout; baseline-profile module
- [ ] Video
