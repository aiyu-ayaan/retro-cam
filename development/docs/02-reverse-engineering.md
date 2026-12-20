# 02 — Reverse engineering of the reference app

Target: `proccd.apkm`, "ProCCD - Digital Film Camera" 5.3.1, package `com.cerdillac.proccd`, versionCode 137.
Method: static inspection only. We unzipped the bundle, listed its assets, read the plain-text configs and shaders,
and grepped the dex for API markers. The app was not run, decrypted or patched.

> Purpose and boundary: we read this app only to learn which effect modules a convincing retro look needs.
> Nothing from it (shaders, LUTs, textures, configs, camera names, UI) goes into RetroCam. Every formula in
> [03-filter-recipes.md](03-filter-recipes.md) is written from public techniques and our own tuning.

## 1. Bundle layout

`.apkm` is a zip of split APKs plus `info.json`:

| File | Size | Notes |
|------|------|-------|
| `base.apk` | 237 MB | 6,865 entries, mostly `assets/` |
| `split_config.arm64_v8a.apk` | 22.8 MB | native libs |
| `split_config.armeabi_v7a.apk` | 18.8 MB | native libs |
| `split_config.*dpi.apk` | 0.2–0.9 MB each | density resources |

Minimum Android 7.0. Supports 26+ UI languages.

## 2. Native libraries (arm64)

| Library | Role (inferred from name) |
|---------|---------------------------|
| `libopencv_java4.so` (17.9 MB) | image processing on the CPU |
| `libMNN.so`, `libmnnkitcore.so`, `libmnnfacedetection.so` | Alibaba MNN inference, face detection for beauty filters |
| `libncnn.so` | Tencent ncnn inference (segmentation and similar) |
| `libgzysegment.so`, `liboutline-lib.so` | subject segmentation and outlines for stickers |
| `libavcodec/avformat/avfilter/swscale...` | FFmpeg for video |
| `libpag.so` | Tencent PAG animations (UI motion) |
| `libVAV.so`, `libffavc.so` | video pipeline |
| `libArmArchNewEncrypt.so`, `libserverSecurity.so` | asset and config decryption, server security |
| `libmmkv.so` | key-value storage |
| AppLovin libs | ads |

Takeaway: none of this is needed for photo looks. A film look is pure GPU shader work.

## 3. Capture stack

> Correction: an earlier dex string grep found no `androidx/camera/core/ImageCapture` and concluded "no CameraX".
> That was wrong. R8 renamed the CameraX classes (`p0.*`). The decompile (§7) shows the app is built on **CameraX**.

Model: CameraX `Preview` shown in a `PreviewView`, with a CameraX `CameraEffect` that runs the GL filter chain on
preview and video frames. Stills are taken as JPEG bytes in memory and re-rendered offline through an offscreen
EGL pass with the same filter modules. Details and evidence are in §7.

## 4. Asset inventory (effect-relevant)

`assets/shader/` holds about 400 plain-text GLSL files, many ported from iOS Metal code (Chinese comments say so).
Folders by effect module:

| Module | Files (examples) | What it does |
|--------|------------------|--------------|
| `camera/lut_fs.glsl` | 1 | 512×512 8×8-tile 64³ lookup with exposure pre-gain and intensity mix (the standard GPUImage layout) |
| `halation/` | `halation_linearize`, `halation_blur_h/v`, `halation_compose` | edge-strength highlight mask, tinted, separable blur, then added back |
| `sep_bloom/` | `bloom_highlight`, `bloom_compose`, `bloom_lut`, `SEP_Bloom_LUT.png` | highlight extraction, blur, LUT-shaped bloom |
| `blooming/` | `bayer`, `demosaic`, `extract_channel`, `gaussianblur`, `noise` | **CCD sensor simulation**: re-mosaic to a Bayer pattern, add noise and blooming per channel, demosaic again |
| `ccd_noise/` | `ccd_dynamic_noise`, `ccd_noise_blend` | animated sensor noise overlay, normal blend |
| `digital_noise/`, `camera/sep_noise`, `camera/dynamic_noise` | | per-pixel RGB noise seeded per frame |
| `noise/` | `grain_mix`, `grain_offset_tex` | texture-based film grain with random offsets per frame |
| `jpeg_sim/` | `rgb2yuv`, `dct_y`, `dct_uv`, `yuv2rgb` | **JPEG artefact simulation**: real 8×8 DCT quantisation on the GPU |
| `camera/dispersion/` | `dispersion_prism*` | prism-style chromatic dispersion |
| `camera/glow/`, `camera/huiguang/` | `highlight_area`, `edge_glow`, `bloom_glow_*` | glow and "huiguang" (backlight) bloom |
| `camera/film_flare_*` | 15 files | flare: bright threshold, blur, subtract, mix |
| `camera/white_balance/` | `wb_temperature`, ... | temperature and tint |
| `camera/vignette*`, `new_vignette_fs` | | vignette, also LUT-driven |
| `camera/structure/`, `details/` | `structure_diff`, `detail_blur_*` | local-contrast "structure" (clarity) |
| `camera/usm_sharpen.fsh`, `filter_unsharp_mask` | | unsharp-mask sharpening |
| `camera/dv_temporal_stripe_fs`, `prequel_vhs_*`, `glitch_fs` | | camcorder and VHS line, emboss and RGB-shift effects |
| `camera/smear/`, `shake_blur/`, `spin_blur/`, `motion_blur.glsl` | | motion and smear |
| `curve/` | `lut.fsh`, `tone2_lut.fsh` | tone curves through 1-D LUTs |
| `texture/` | `grain_tex.png`, `tex_vignette.png`, `filmsmear_lut.jpg`, ... | grain and vignette textures |

Other asset groups (not needed for v1): printing-paper frames (SX-70, wide instant, booth), collage and splice
templates, stickers, double exposure, beauty and face shaders, the vlog template system, and a date-stamp
`time_stamp` folder.

## 5. How a "camera" is defined

- `assets/camera_config/*.json` and `cameras_describe_config.json` are **encrypted**: they start with `a6 d9 c0 8c` and are not UTF-8.
  `libArmArchNewEncrypt.so` decrypts them. We did not decrypt them, and RetroCam does not need them.
- Plain configs show the catalogue: 56 camera IDs in `special_camera_sort.json` (e.g. `GRF`, `Z30`, `2000S`,
  `SX70`, `Y2K`, `DISPO`, `INST`, `CX733`, `IXUS95`, `T90`, ...). They are named after real compact and film cameras.
  `render_res_version.json` versions each camera's resource pack.
- Each camera = a **512×512 colour LUT** (`*_filter.jpg/png`, several encrypted) plus a **chain of the shader modules
  above** with per-camera parameters. Examples: `render_res.zip` has `ixus95is_filter.jpg`, `kodakm532_filter.jpg`,
  `olympusu300_filter.jpg`, `fujiz30_filter.jpg`.
- Extra LUTs drive the manual controls. `lut/white_balance/*`, `lut/iso/iso_positive|negtive.jpg` and
  `lut/exposure_time/*` mean ISO and shutter "feel" are faked by blending LUTs, not by changing the sensor.
- Paywall: `camera_free_trial_config.json` sets trial shots per camera and VIP-only flags.

## 6. Conclusions that shape RetroCam

1. A look = **colour transform + a fixed order of optical and sensor effects**. The order seen in the shaders and
   confirmed by public film-emulation write-ups is: WB/exposure (linear) → colour transform → halation/bloom
   (linear, from highlights) → tone curve → grain/noise → vignette → overlays (date, leak).
2. Their LUTs bake each camera's colour. **We use procedural colour (WB, channel crosstalk, curve, split tone,
   saturation) instead of LUT images.** This needs no assets, is resolution-free and is fully tunable. LUT import
   (`.cube`) is a later feature for user-made looks.
3. Their CCD realism comes from Bayer re-mosaic + per-channel noise + sharpen halos + JPEG DCT simulation. We keep
   sharpen and chroma noise in v1. Bayer and JPEG simulation are backlog items, see TODO.
4. They fake small-sensor cameras on a modern phone. We keep full resolution by default, because quality is the
   goal. An optional "native digicam resolution" mode is backlog.
5. Camera2 + GL is enough. CameraX gives the same control with less code and adds `CAPTURE_MODE_MAXIMIZE_QUALITY`.

## 7. Decompile (jadx 1.5.7)

`base.apk` was decompiled to 24,215 Java files (304 decompile errors). The code is heavily obfuscated. The output
is stored locally in `reference/proccd/` (gitignored, never committed; class index in its README).
App code lives in `com/lightcone/ccdcamera`; most logic sits in R8-renamed packages (`fk`, `ot`, `sm`, `zt`, ...).

| Finding | Evidence |
|---------|----------|
| **CameraX** (`PreviewView` in COMPATIBLE mode, obfuscated `p0.*` use cases) + Camera2 interop for manual ISO, shutter, AWB and FPS | `view/camera/CameraXView.java` imports; CaptureRequest keys ~L3035–3064 |
| ImageCapture `setCaptureMode(0)` = **MAXIMIZE_QUALITY**; flash ON, OFF or **SCREEN** (front camera lights the screen) | `CameraXView.K0()` |
| ResolutionSelector sets **only an aspect-ratio strategy** (4:3, or 16:9 for 9:16/3:2). No `HIGHEST_AVAILABLE` strategy, no high-resolution sensor mode | `CameraXView.getResolutionSelector()` |
| Live filter = **`CameraEffect` + GL `SurfaceProcessor`**, built on CameraX's OpenGlRenderer (HLG/BT.2020 colour-space fallback), targets PREVIEW and VIDEO only, **not** IMAGE_CAPTURE | `fk/b.java`, `fk/t.java`, `fk/a.java`; created in `CameraXView` ~L1875–1882 |
| Still: `takePicture` to memory → `CapturePhotoResult` (JPEG bytes, rotation, lens, preview size, focal ratio) → offline GL render | `CameraXView.Q1`, `model/camera/CapturePhotoResult.java`, `ot/w.java` |
| **Output long side capped at `min(4096, GL max texture size)`**, so at most about 12.6 MP at 4:3 even on a 50 MP phone | `ot/w.java` `Y()` |
| Export **JPEG quality 95**. Thumbnails are JPEG 85, decoded at `inSampleSize = longSide/256` | `com/lightcone/ccdcamera/p.java` (`G = 95`), `ot/w.java`, `sm/m.java` |
| Rotation and front mirror are applied with texture matrices in GL (`TEXTURE_ROT_90/180/270_MATRIX`) | `ot/w.java` `Z()`, `sm/m.java` |
| Filter modules are separate classes: LUT (`zt/t`), vignette LUT (`zt/i`, `zt/j`), CCD noise (`zt/c`), SEP bloom (`wt/g`), JPEG simulation (`tv/a`); 135 distinct shader assets are referenced from code | `"shader/..."` string references |

What this means for RetroCam:
- The reference app limits quality on purpose: ≤4096 px, JPEG 95, no high-resolution sensor mode. RetroCam's
  full-resolution, JPEG-100, `PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE` design is a real quality step up
  (see [04](04-capture-quality.md)).
- Their preview architecture (`CameraEffect` on PREVIEW + offline still render) is the cleanest CameraX pattern,
  and RetroCam adopts it (see [05](05-architecture.md)).
- Screen flash for the front camera is a cheap win, so it is added to the UI spec.

## Reproduce

```bash
mkdir -p <scratch>/apkm && cd <scratch>/apkm && unzip -q proccd.apkm
unzip -l base.apk | awk -F/ '{print $1"/"$2"/"$3}' | sort | uniq -c | sort -rn   # asset groups
unzip -q base.apk 'assets/shader/*' 'assets/camera_res/*' 'assets/*config*' -d ex
mkdir dex && unzip -q base.apk 'classes*.dex' -d dex && cat dex/*.dex | grep -a -c 'EGL14'
JAVA_OPTS="-Xmx6g" jadx --no-res --show-bad-code -j 8 -d decompiled base.apk          # jadx 1.5.7
```

The APK stays out of git (`*.apkm` in `.gitignore`).
