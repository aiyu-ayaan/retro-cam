# RetroCam

Android camera app: full-resolution capture rendered through retro film and early-digital looks, with a
Material 3 Expressive UI. Our own app. ProCCD was studied for techniques only.

## Read first

| Need | Doc |
|------|-----|
| Index and status | `development/docs/README.md` |
| Goals and v1 scope | `development/docs/01-overview.md` |
| Reference-app findings (APK + jadx decompile) | `development/docs/02-reverse-engineering.md` |
| Effect maths, pass order, the 8 film stocks | `development/docs/03-filter-recipes.md` |
| Max-quality CameraX capture, EXIF, output | `development/docs/04-capture-quality.md` |
| Modules, GL pipeline, threading, coordinate maths | `development/docs/05-architecture.md` |
| M3 Expressive UI spec | `development/docs/06-ui-design.md` |
| Phased task list | `development/TODO.md` |

Update the matching doc and tick `development/TODO.md` whenever a change lands.

## Layout

- `apps/android/`: Gradle project with the same layout and versions as `domus/apps/android`. Modules: `app`
  (screens), `core` (CameraX, GL pipeline, saving; no UI), `ui-shared` (theme, motion, components),
  `filters/api` (`FilmStock`, `FilterProvider`, `Filters`) and one module per look in `filters/<id>/`.
  A new look is a new folder only: settings and the app include every `filters/*` module automatically
  (see docs/05 "Filter modules").
- `development/`: docs and TODO.
- `reference/proccd/`: decompiled ProCCD sources and extracted assets. **Gitignored. Never commit it, and never
  copy code, shaders, LUTs or names from it.** Read it for techniques only.
- `proccd.apkm`: the reference APK bundle (gitignored).
- `.claude/skills/`: vendored skills (ui-ux-pro-max and others).

## Rules

- Quality first: capture at the sensor's maximum resolution with `CAPTURE_MODE_MAXIMIZE_QUALITY`, filter at full
  resolution, save JPEG 100 with EXIF. Never downscale except at the GL texture limit.
- Looks are procedural shader parameters (`FilmStock`), not LUT images, so the preview and the capture match.
- The preview filter is a CameraX `CameraEffect` on PREVIEW; stills are filtered offline in an EGL pbuffer pass.
- UI: Compose + `MaterialExpressiveTheme`, colours from `MaterialTheme.colorScheme` only, except content colours: film swatches and the
  camera-body materials in `ui-shared/retro/Digicam.kt` (`DigicamColors`),
  48 dp touch targets, reduced motion respected.
- Do not decrypt the reference app's encrypted configs or LUTs.
- Commits: no attribution trailers.

## Build (once Phase 1 lands)

```bash
cd apps/android && ./gradlew :app:assembleDevDebug
./gradlew :core:testDebugUnitTest
```
