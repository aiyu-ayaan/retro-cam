# 06 — UI design (Material 3 Expressive)

Stack: Jetpack Compose, `MaterialExpressiveTheme` with `MotionScheme.expressive()`, material3 1.5.0-alpha26.

## Theme

- **Dark only** for the camera screen: a viewfinder needs a dark surround so the eye judges the image, not the chrome.
- Fixed warm brand scheme (not dynamic colour), so the retro identity holds on every phone:
  primary = craft gold (~`#F2B84B`), tertiary = film red-orange (~`#E8553A`), surfaces = deep brown-black
  (`#1A120E` → `surfaceContainerHighest` `#3A2C24`). Generate the full tonal scheme with Material Theme Builder
  from seed `#A16207`, then check every on-pair for 4.5:1 contrast.
- Typography: Roboto Flex (M3 default) for UI. Monospace digits for the date stamp and counters. Pixel and arcade
  fonts were rejected: they read as gaming, not photography.
- Shapes: viewfinder `extraLargeIncreased` (32 dp) corners; film chips use `MaterialShapes` (see below).
- Colour tokens only come from `MaterialTheme.colorScheme`. The only raw colours are the film swatches (content).

## Onboarding and navigation

Routes (`app/RetroCamNavHost.kt`, typed): `Landing` (first launch only, flag in `Prefs`) → `Permission`
(skipped when CAMERA is already granted) → `Camera`, which clears the back stack so Back leaves the app.

- **Hero**: `FilmLens` (`ui-shared/components`), a ring filled with every installed look's swatches, turning and
  morphing `Cookie9Sided → Sunny → Cookie12Sided → Flower`. Static under reduced motion.
- **Shared transitions**: one `SharedTransitionLayout` around the `NavHost`. The lens is a `sharedBounds`
  container transform (key `lens`): large on Landing, 132 dp on Permission, and on Camera it grows into the
  3:4 viewfinder. The wordmark is a `sharedElement` (key `brand`). Pages move on a shared X axis
  (forward from the end, back from the start); the camera page only fades so the viewfinder carries the motion.
  Helpers: `sharedBoundsOrSelf` / `sharedElementOrSelf` / `NavScreen` in `ui-shared/motion/Motion.kt`; they are
  no-ops in previews and jump instead of spring under reduced motion.
- **Permission**: rationale + two reassurance points, filled "Allow camera". A refusal without rationale means
  "don't ask again": the button becomes "Open settings" and a polite live-region note explains. On resume with
  access granted it goes straight to the camera.
- `OnboardingPage` scrolls the content and pins the action at the bottom (thumb reach, large text).

## Screen layout (portrait, compact width)

```
┌──────────────────────────────┐
│  [⚡ flash] [📅 date] [◐ strength]   ← HorizontalFloatingToolbar (top, over status-bar inset)
│ ┌──────────────────────────┐ │
│ │                          │ │
│ │   live filtered preview  │ │  ← 3:4 PreviewView (CameraEffect), 32 dp corners, date stamp overlay bottom-right
│ │                          │ │
│ └──────────────────────────┘ │
│   CCD '03 · Early-2000s…     │  ← stock name (titleMedium) + tagline (bodySmall, onSurfaceVariant)
│  ○ ○ ✿ ○ ○ ○ ○ ○             │  ← film picker: LazyRow of swatch chips, selected one morphs
│  [thumb]    ( ◉ )    [⟲]     │  ← last photo · shutter · flip camera
└──────────────────────────────┘
```

(The icons above are a sketch. The app uses Material Symbols vectors, never emoji.)

Implemented (2026-12-20, second pass on user request): a **phone-camera layout** (`app/camera/CameraScreen.kt`).
The earlier digicam skin (brushed metal, rubber keys) is gone.

- Near-black canvas (`surfaceContainerLowest`), light status-bar icons.
- Top bar: flash (off/auto/on, amber when on), DATE pill (amber when the stamp is on), camera picker button.
- Edge-to-edge 3:4 viewfinder (shared bounds with the landing lens): live filtered preview, orange date stamp,
  face frames, tap-to-focus square (amber), white capture flash.
- **Zoom** sits on the picture: a dark capsule of stops (ultra-wide when present, 1x, 2x, 5x within range); the
  active stop shows the exact ratio. Pinch zooms smoothly across the full range. The logical camera picks the lens.
- `ModeStrip` under the viewfinder: swipe the camera names (each look is a camera); snaps with a haptic tick, the
  centred name is amber. The picker button opens `CameraPicker` (grid of camera cards).
- Bottom row: last-photo thumbnail, `Shutter` (white ring + disc that shrinks on press, indicator while saving),
  **lens flip** as its own tonal button (front/back, icon spins).
- Top bar (reworked from device feedback): left pill with flash and date stamp, camera picker, and a six-dot button
  that opens `MorePanel` (round toggles, amber when on): aspect 3:4 / 1:1 / 9:16, instant frame, timer 3 s / 10 s
  (countdown on the picture), rule-of-thirds grid, date, cameras, tips.
- The viewfinder morphs to the chosen aspect. The frame is not drawn on the preview: after each shot the photo
  rises as a print (`PrintReveal`), develops out of white and grey into colour, rests, then shrinks into the gallery
  thumbnail (skipped under reduced motion; tap to file it at once). Capture crops the 4:3 sensor image centrally
  (`core/camera/PhotoShape`), stamps the date on the picture, then adds the border (`InstantFrame`).
- One camera picker only, as on the user's phone: the stack button right of the zoom stops swaps the zoom stops for a
  row of round camera chips (swatch as lens glass, amber ring on the current one). No name strip, no sheet. Swiping
  sideways on the picture changes camera (one gesture handler: tap focuses, pinch zooms, swipe switches); each
  change shows the camera's name, a one-line badge and page dots over the picture (`CameraName`).
- The more panel and tips animate in and out.
- Rotation: the activity stays portrait; an OrientationEventListener turns the icons (short way round) and sets
  ImageCapture.targetRotation, so a landscape shot is saved landscape and its crop, frame and stamps follow (3:4
  becomes 4:3). The chosen zoom is reapplied whenever the camera reopens (pause/resume used to reset it to 1x).
- Watermark (`Watermark`, `Finish`): the RetroCam mark always, plus optional date and up to 24 characters of the
  user's text. With the frame it is dark ink on the bottom border; without it, small white type bottom-left.
- Print screen (more panel, Watermark): a drawn sample scene run through the same `Finish.apply` as a capture, with
  portrait/landscape, aspect, frame, date stamp and watermark controls. Settings save as they change.
- Settings persist (`Prefs.settings`): camera, flash, date stamp, aspect, frame, timer, grid. The date stamp is off
  by default and no longer switches on with a camera; `FilmStock.dateStamp` is unused by the UI.
- First-run tips (`Tips`): four cards (swipe cameras, zoom, tap to focus, the six dots), reopened from the panel.
- Landing lists what the app does: cameras, frames and shapes, the camera underneath.
- Face detection: the sensor's own detector with face-priority 3A where offered (`core/camera/FaceMap`, tested).

## Components

| Element | Component | Expressive detail |
|---------|-----------|-------------------|
| Top controls | `HorizontalFloatingToolbar` | icon toggles; flash cycles off/auto/on with an animated icon. Front camera: **screen flash** (`ImageCapture.FLASH_MODE_SCREEN` + `ScreenFlash` overlay at full brightness, warm white) |
| Strength | `Slider` in a `ModalBottomSheet` (or expanding toolbar) | 0–100 %, live preview while dragging, haptic tick at 0/50/100 |
| Film picker | `LazyRow` of 56 dp swatch chips | selected chip morphs `MaterialShapes.Circle → Cookie9Sided` (`Morph(...).toPath(progress)`) with the spatial spring; scales 1.0 → 1.15 |
| Shutter | `FilledIconButton`, large size, `IconButtonDefaults.shapes()` | press morphs round → squircle; becomes a `LoadingIndicator` while processing |
| Flip camera | `FilledTonalIconButton` | icon rotates 180° with the spring |
| Thumbnail | 48 dp, `large` shape | pops in with a scale spring after a save |
| Capture feedback | full-viewfinder flash overlay (alpha 0.8 → 0, ~150 ms) + `HapticFeedbackType.Confirm` | turned off under reduced motion; haptic kept |
| Errors | `Snackbar` | e.g. "Couldn't save photo — storage full", with Retry |
| Permission | full-screen empty state: illustration, `titleLarge` reason, filled "Allow camera" button, "Open settings" if permanently denied | |

## Motion

- Component state changes (chip select, shutter press, toggles) use `MaterialTheme.motionScheme` spatial and effects springs.
- Stock change: a 120 ms crossfade of the stock name. The preview switches instantly, since the shader just swaps uniforms.
- Respect reduced motion: no flash overlay or morph scale; state still changes.

## Accessibility

- Every icon button has a `contentDescription` and announces its state (flash mode, date stamp on/off).
- Touch targets ≥ 48 dp, ≥ 8 dp apart. The swatch row has 56 dp chips.
- Film chips: `Role.RadioButton` + `selected` semantics, with stock name and tagline as the label.
- Volume keys trigger the shutter (standard camera behaviour).
- Font scale: the name and tagline wrap instead of truncating. Test at 200 %.

## Large screens and landscape (backlog)

The UI is portrait-locked in v1; Android 16+ ignores this on sw600dp+. Plan: on medium and expanded widths, place the
controls in a vertical rail beside a centred viewfinder (canonical supporting-pane layout). Icons counter-rotate
with device orientation, like the system camera.

## One system, gallery, editor, focus lock (2026-12-20)

Feedback: the landing page and the camera screen did not look like one app. Every screen now shares
`app/.../ui/Chrome.kt`:

- **Backdrop** `retroBackground()`: the landing page's amber glow (primaryContainer 38 %) fading into
  surfaceContainerLowest by 38 % of the height. Used by onboarding (through `OnboardingPage`), camera, gallery,
  viewer and editor.
- **Wordmark** `WordmarkSmall`: the spaced amber RETROCAM of the landing page, in the camera's top bar and above
  every screen title (`RetroTopBar`).
- **Controls** `RoundIcon`: 48 dp tonal discs (amber when active), as on the camera's top bar.
- **Shapes**: cards and panels 20 dp, the viewfinder and large photos 20 dp (was 4 dp), tiles 8 dp.
  `Panel` sets `onSurface` as the content colour (a bare Box left slider labels black).

**Focus and exposure.** Tap: focus and meter at the point; a bracket box, a lock and a sun on a vertical line
appear beside it (left of the box near the right edge) and hide after 3 s. Drag up or down anywhere on the picture
while it shows, or on the line, to set brightness (exposure compensation across the camera's full range, 0 = metered).
Long press, or the lock: AE/AF lock (`FocusMeteringAction.disableAutoCancel`), with an "AE/AF LOCK" label at the top;
a new tap or a camera switch unlocks. The line exposes progress semantics for TalkBack.

**Gallery** (`gallery/GalleryScreen.kt`). The camera's last-photo button opens the newest photo; the grid button in the
viewer shows the film roll: RetroCam's photos from MediaStore (`core/gallery/PhotoStore`, Pictures/RetroCam, no
permission: an app reads what it created), grouped by day. The viewer swipes between photos, pinch or double-tap zooms,
a tap hides the controls; Share, Edit, Details (date, resolution, size, file) and Delete (confirmed; photos from an
earlier install go through `MediaStore.createDeleteRequest`).

**Editor** (`edit/EditScreen.kt`, engine `core/edit/PhotoEditor`). Four tabs: Looks (any of the 17 looks plus
strength), Adjust (exposure, contrast, saturation, warmth, tint, fade, glow, sharpness, grain, vignette, light leak,
dust), Crop (rotate 90° both ways, mirror, Original / 1:1 / 4:5 / 3:4 / 9:16 / 3:2 / 16:9) and Print (date stamp,
instant frame). Adjustments are a second pass of the same film shader with a `FilmStock` built from the sliders, so
there is no second image pipeline. Preview renders on the GPU at 1600 px; hold the photo to see the original.
Save renders the full-size photo and stores it as a new photo with the original's EXIF; the original is never
changed. Leaving with changes asks first.

**Zoom dial.** The stops row (0.6 · 1 · 2 · 5) is the resting state. Hold a stop, or slide sideways on the row, and
an arc dial rises over the bottom of the viewfinder: log-scale ticks across the camera's range, the stops labelled,
the exact ratio in amber under a fixed mark. Sliding left zooms in, right zooms out (the whole range in about 90 %
of the screen width), with a haptic tick at each stop; lifting the finger closes it. A plain tap still jumps to a stop.
