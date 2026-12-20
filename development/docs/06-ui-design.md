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

Implemented (2026-12-20, after device feedback that the Material layout did not feel retro): the camera screen is
the **back of a 2000s CCD pocket camera** (`app/camera/CameraScreen.kt`, parts in `ui-shared/retro/`).

- Body: brushed aluminium (`Modifier.brushedMetal()`: 6-stop sheen + seeded horizontal streaks), dark status-bar icons.
- Top plate: status LED (green ready, blinking orange while saving; solid under reduced motion), engraved
  RETROCAM, the current camera's model plate (tap = choose camera).
- Rear LCD (`LcdBezel`): black bezel, glass reflection, live filtered 3:4 preview with an OSD: `P` mode, camera
  name, `[0123]` shots left (free space / 8 MB), battery glyph, AF brackets, flash state, orange date stamp.
- Rubber keys with engraved labels: FLASH (off/auto/on), DATE, MENU (camera picker sheet).
- **Choosing the camera**: each look is a camera. A knurled `ModeDial` snaps camera by camera under an index
  notch (haptic tick per detent); MENU and the model plate open `CameraPicker`, a grid of camera cards.
- Bottom: PLAY (last-photo thumbnail), chrome `ChromeShutter` (domed cap sinks on press, LoadingIndicator while
  saving), SWAP (front/back, icon spins).
- Face detection: the sensor's own detector (Camera2 `STATISTICS_FACE_DETECT_MODE`, no extra stream, no ML
  library), with face-priority 3A where the camera offers it, so focus and exposure follow faces. Faces show as thin
  white frames on the LCD, green while the shutter fires. Mapping in `core/camera/FaceMap` (unit tested).
- ZOOM key (shown when the camera has more than one stop): cycles ultra-wide (below 1x, when present), 1x, 2x and
  5x within range. The logical camera switches physical lenses itself; the OSD shows the ratio when not 1x.
- Tap the LCD to focus and meter there; green brackets mark the spot for 1.5 s.
- Body colours are material colours (`DigicamColors`), content like the film swatches; text pairs checked
  (engraved 5.6:1, rubber labels 9:1).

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
