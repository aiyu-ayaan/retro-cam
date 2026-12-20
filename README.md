<p align="center">
  <img src="development/brand/logo/app-icon.svg" alt="RetroCam logo" width="96" />
</p>

# RetroCam

<p align="center">
  <b>Shoot it like 1996.</b><br>
  A retro film and early-digital camera for Android. Full-resolution capture, procedural looks, no accounts.
</p>

<p align="center">
  <a href="https://github.com/aiyu-ayaan/retro-cam/releases/download/v0.1.1-alpha.1/RetroCam.apk"><img src="https://img.shields.io/badge/Download%20APK-v0.1.1--alpha.1-F2B84B?style=for-the-badge&logo=android&logoColor=2B1A12&labelColor=2B1A12" alt="Download RetroCam APK" /></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.4" />
  <img src="https://img.shields.io/badge/Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white" alt="Material 3 Expressive" />
  <img src="https://img.shields.io/badge/CameraX-1.7-34A853" alt="CameraX 1.7" />
  <img src="https://img.shields.io/badge/data-on--device%20only-0f766e" alt="On-device only" />
</p>

<p align="center">
  <img src="screenshots/launch.gif" width="320" alt="RetroCam launch video" /><br>
  <a href="intro.mp4">Watch the full 2K intro video</a>
</p>

---

> [!WARNING]
> RetroCam is in an early phase of development. Expect bugs and UI glitches, and some things may change or break between versions. Bug reports are welcome.

RetroCam captures at the sensor's maximum resolution, runs the photo through a film or early-digital look on the GPU, and saves a JPEG at quality 100 with the original EXIF. The viewfinder shows the same look live, so what you see is what you get.

**No ads, no paywall, no account.** Photos never leave the phone. The app works fully offline; the only network use is the optional update check against this repository's GitHub releases.

## Highlights

- **Max-quality capture**: CameraX `CAPTURE_MODE_MAXIMIZE_QUALITY` at the highest available resolution. Never downscaled except at the GL texture limit.
- **17 film stocks**: grain, halation, bloom, colour science, vignette and date stamp, all procedural shader parameters (no LUT images), so preview and capture match.
- **Live preview filter**: a CameraX `CameraEffect` on the preview; stills are filtered offline at full resolution in an EGL pbuffer pass.
- **Rotation-aware capture**, watermark and print preview.
- **Gallery and editor**: browse your shots and re-apply a look.
- **Saved to `Pictures/RetroCam`** through MediaStore, so no storage permission is needed.
- **Settings, Updates and About screens**: location tagging (off by default), haptics, permissions, an in-app updater with Stable, Beta and Alpha channels, and a developer card.
- **Material 3 Expressive UI**: Jetpack Compose, dynamic colour, 48 dp touch targets, reduced motion respected.
- **Modular looks**: a new look is a new folder under `filters/`; the app and settings pick it up automatically.

## Screenshots

<table>
<tr>
<td align="center" valign="top" width="25%"><img src="screenshots/camera.jpg" width="220" alt="Camera screen" /><br><b>Camera</b><br><sub>Viewfinder, look picker, shutter</sub></td>
<td align="center" valign="top" width="25%"><img src="screenshots/settings.jpg" width="220" alt="Settings screen" /><br><b>Settings</b><br><sub>Location, haptics, tips, permissions</sub></td>
<td align="center" valign="top" width="25%"><img src="screenshots/updates.jpg" width="220" alt="Updates screen" /><br><b>Updates</b><br><sub>Check, download, install</sub></td>
<td align="center" valign="top" width="25%"><img src="screenshots/about.jpg" width="220" alt="About screen" /><br><b>About</b><br><sub>Version, privacy, developer</sub></td>
</tr>
</table>

The camera shot is a real screenshot with the viewfinder and last-photo thumbnail replaced by the Tokyo '96 test-scene render, so no personal surroundings are published.

## Film stocks

Every look rendered from the same synthetic test scene (skin tones, colour patches, grey ramp, grass, night lights) by the [look lab](tools/look-lab/README.md), which runs the app's own shaders. Real photos will differ, but the character of each stock shows.

<p align="center"><img src="screenshots/filters-contact.jpg" alt="All 17 film stocks side by side" /></p>

| | | |
|:---:|:---:|:---:|
| <img src="screenshots/filters/original.jpg" width="260" alt="Original" /><br><b>Original</b><br>Untouched scene | <img src="screenshots/filters/ccd03.jpg" width="260" alt="CCD '03" /><br><b>CCD '03</b><br>Early-2000s pocket digicam, cyan skies, hard clip | <img src="screenshots/filters/gold200.jpg" width="260" alt="Sunny 200" /><br><b>Sunny 200</b><br>Warm consumer colour negative |
| <img src="screenshots/filters/soft400.jpg" width="260" alt="Soft 400" /><br><b>Soft 400</b><br>Pastel portrait negative, kind to skin | <img src="screenshots/filters/tung800.jpg" width="260" alt="Tungsten 800" /><br><b>Tungsten 800</b><br>Night cinema stock, red halation | <img src="screenshots/filters/cine50.jpg" width="260" alt="Daylight Cine" /><br><b>Daylight Cine</b><br>Low-contrast cinema negative, teal and orange |
| <img src="screenshots/filters/instant.jpg" width="260" alt="Instant" /><br><b>Instant</b><br>Integral instant film, faded, teal greens | <img src="screenshots/filters/dispo.jpg" width="260" alt="Throwaway" /><br><b>Throwaway</b><br>27-shot disposable: plastic lens, flash falloff | <img src="screenshots/filters/expired.jpg" width="260" alt="Expired" /><br><b>Expired</b><br>Out-of-date film, shifted dyes, leaks |
| <img src="screenshots/filters/mono400.jpg" width="260" alt="Mono 400" /><br><b>Mono 400</b><br>Classic black-and-white, punchy grain | <img src="screenshots/filters/sepia.jpg" width="260" alt="Sepia Print" /><br><b>Sepia Print</b><br>Toned silver print from a family album | <img src="screenshots/filters/slide64.jpg" width="260" alt="Slide 64" /><br><b>Slide 64</b><br>Old reversal film, deep reds, inky shadows |
| <img src="screenshots/filters/xpro.jpg" width="260" alt="X-Pro" /><br><b>X-Pro</b><br>Slide film in negative chemistry, acid colour | <img src="screenshots/filters/flash.jpg" width="260" alt="Party Flash" /><br><b>Party Flash</b><br>On-camera flash at night, bright faces, black corners | <img src="screenshots/filters/vga.jpg" width="260" alt="Phone 2004" /><br><b>Phone 2004</b><br>VGA camera phone, mushy and green |
| <img src="screenshots/filters/natsu.jpg" width="260" alt="Natsu '99" /><br><b>Natsu '99</b><br>Overexposed summer film, airy pastels, soft glow | <img src="screenshots/filters/showa.jpg" width="260" alt="Showa Print" /><br><b>Showa Print</b><br>Faded family-album colour print from the seventies | <img src="screenshots/filters/tokyo96.jpg" width="260" alt="Tokyo '96" /><br><b>Tokyo '96</b><br>Nineties consumer 400 film, minilab scan, teal shadows |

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
| `app` | Screens (camera, gallery, editor, settings, updates, about), navigation, onboarding. Flavors `dev` (`.dev` suffix) and `prod`. |
| `core` | CameraX, GL film pipeline, editing, gallery, saving, release updater. No UI. |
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

Photos and settings stay on the device. RetroCam asks for the camera permission, and for location only if you turn on *Add location to photos*. The only network calls are the update check (one GET of the public release list, on start if enabled, at most hourly) and the developer card on the About screen. Updates are installed by the system installer, which always asks first.
