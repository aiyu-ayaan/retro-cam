<p align="center">
  <img src="development/brand/logo/app-icon.svg" alt="RetroCam logo" width="96" />
</p>

# RetroCam

<p align="center">
  <b>Shoot it like 1996.</b><br>
  A retro film and early-digital camera for Android. Full-resolution capture, procedural looks, no accounts.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.4" />
  <img src="https://img.shields.io/badge/Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white" alt="Material 3 Expressive" />
  <img src="https://img.shields.io/badge/CameraX-1.7-34A853" alt="CameraX 1.7" />
  <img src="https://img.shields.io/badge/data-on--device%20only-0f766e" alt="On-device only" />
</p>

---

RetroCam captures at the sensor's maximum resolution, runs the photo through a film or early-digital look on the GPU, and saves a JPEG at quality 100 with the original EXIF. The viewfinder shows the same look live, so what you see is what you get.

**No ads, no paywall, no account, no network access.** The app works fully offline.

## Highlights

- **Max-quality capture**: CameraX `CAPTURE_MODE_MAXIMIZE_QUALITY` at the highest available resolution. Never downscaled except at the GL texture limit.
- **17 film stocks**: grain, halation, bloom, colour science, vignette and date stamp, all procedural shader parameters (no LUT images), so preview and capture match.
- **Live preview filter**: a CameraX `CameraEffect` on the preview; stills are filtered offline at full resolution in an EGL pbuffer pass.
- **Rotation-aware capture**, watermark and print preview.
- **Gallery and editor**: browse your shots and re-apply a look.
- **Saved to `Pictures/RetroCam`** through MediaStore, so no storage permission is needed.
- **Material 3 Expressive UI**: Jetpack Compose, dynamic colour, 48 dp touch targets, reduced motion respected.
- **Modular looks**: a new look is a new folder under `filters/`; the app and settings pick it up automatically.

## Film stocks

| Look | Feel |
|---|---|
| CCD '03 | Early-2000s pocket digicam, cyan skies, hard clip |
| Sunny 200 | Warm consumer colour negative |
| Soft 400 | Pastel portrait negative, kind to skin |
| Tungsten 800 | Night cinema stock, red halation |
| Daylight Cine | Low-contrast cinema negative, teal and orange |
| Instant | Integral instant film, faded, teal greens |
| Throwaway | 27-shot disposable: plastic lens, flash falloff |
| Expired | Out-of-date film, shifted dyes, leaks |
| Mono 400 | Classic black-and-white, punchy grain |
| Sepia Print | Toned silver print from a family album |
| Slide 64 | Old reversal film, deep reds, inky shadows |
| X-Pro | Slide film in negative chemistry, acid colour |
| Party Flash | On-camera flash at night, bright faces, black corners |
| Phone 2004 | VGA camera phone, mushy and green |
| Natsu '99 | Overexposed summer film, airy pastels, soft glow |
| Showa Print | Faded family-album colour print from the seventies |
| Tokyo '96 | Nineties consumer 400 film, minilab scan, teal shadows |

Effect maths and pass order: [filter recipes](development/docs/03-filter-recipes.md).

## How it works

```mermaid
flowchart LR
    subgraph App["app (screens)"]
        UI["Compose UI<br/>Camera · Gallery · Edit"]
    end
    subgraph Core["core (no UI)"]
        Cam["CameraController<br/>CameraX Preview + ImageCapture"]
        Eff["FilmEffect<br/>live preview pass"]
        Off["OffscreenProcessor<br/>full-res EGL pbuffer pass"]
        Save["MediaStore saver<br/>JPEG 100 + EXIF"]
    end
    subgraph Filters["filters/*"]
        API["filters/api<br/>FilmStock · FilterProvider"]
        Looks["one module per look"]
    end

    UI --> Cam
    Cam --> Eff
    Cam --> Off --> Save
    Looks --> API
    Eff --> API
    Off --> API
```

## Architecture

| Module | Role |
|---|---|
| `app` | Screens, navigation, onboarding. Flavors `dev` (`.dev` suffix) and `prod`. |
| `core` | CameraX, GL film pipeline, editing, gallery, saving. No UI. |
| `ui-shared` | `MaterialExpressiveTheme`, motion, shared components. |
| `filters/api` | `FilmStock`, `FilterProvider`, `Filters`. |
| `filters/<id>` | One module per look. Included automatically by `settings.gradle.kts`. |

More: [architecture](development/docs/05-architecture.md) · [capture quality](development/docs/04-capture-quality.md) · [UI design](development/docs/06-ui-design.md).

## Build

Requires JDK 21+ and the Android SDK (platform 37). Set `sdk.dir` in `local.properties`.

```bash
./gradlew :app:assembleDevDebug      # debug build
./gradlew :core:testDebugUnitTest    # core unit tests
./gradlew :app:testDevDebugUnitTest  # app unit tests
```

Release signing reads a git-ignored `keystore.properties`; see [release signing](development/docs/07-release-signing.md).

## Project layout

```
app/           screens
core/          camera, GL pipeline, saving
ui-shared/     theme, motion, components
filters/       api + one folder per look
development/  docs, TODO, brand assets
tools/         look-lab and helper scripts
```

Start with the [docs index](development/docs/README.md) and the [task list](development/TODO.md).

## Privacy

Everything stays on the device. RetroCam requests only the camera permission and has no network code.
