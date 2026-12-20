# 08 — Brand mark

The **Instant** mark: an instant print whose image window holds a lens disc. The print and the camera are
one shape, which matches the print reveal after every shot. It replaced the lens ring + dot (2026-12-20),
which looked like every camera app. It keeps that icon's round lens and its gold and film-red colours.
Designed with `/logo-design:logo-design`. Tracked in issue #9.

![Final board](../brand/slides/slide-03.png)

## Construction (256 grid)

| Element | Geometry |
|---------|----------|
| Card | 176×200, radius 20, x 40–216, y 28–228 |
| Window (a real hole) | 136×124, radius 10, inset 20 on top and sides; the bottom border (the "chin") is 56 |
| Disc | radius 42, centred in the window at (128, 110) |
| Small cut (≤ 24 px) | window 128×112 radius 8, disc radius 34: wider gaps so the window stays open at 16 px |

The chin height (56) is the brand unit: clear space around the mark and the gap between mark and word.
`development/brand/build.py` holds these numbers and writes every SVG. Change the geometry there, never in
one exported file.

## Colour

| Name | HEX | RGB | CMYK (approx.) | Use |
|------|-----|-----|----------------|-----|
| Gold | `#F2B84B` | 242 184 75 | 0 24 69 5 | card on dark; app primary |
| Film red | `#E8553A` | 232 85 58 | 0 63 75 9 | disc; app tertiary |
| Darkroom | `#2B1A12` | 43 26 18 | 0 40 58 83 | launcher tile; card on light |
| Paper | `#F6EBDD` | 246 235 221 | 0 4 10 4 | word on dark; light backgrounds; the undeveloped disc in the splash |

- On dark: gold card, red disc, paper word (`*-color.svg`).
- On light: darkroom card, red disc, darkroom word (`*-color-light.svg`). Gold on white is only ~1.7:1, so
  never use a gold card on a light background.
- One colour: `export/instant-black|white|mono-f2b84b.svg`. The window is a hole, so a one-colour mark shows
  whatever is behind it.
- Pantone: not matched; check against a swatch book before any print run.

## Wordmark and lockups

"RetroCam" in Montserrat Bold (SIL OFL 1.1, which allows logo use), outlined to paths with slight tracking
and hand kerning (Re, tr, ro, oC, Ca). Cap height = window height, and the baseline sits on the window's
bottom edge. In-app UI text stays Roboto Flex; Montserrat is only for the logo.

- Horizontal: `logo/lockup-horizontal*.svg`. Gap = chin (56).
- Stacked: `logo/lockup-stacked*.svg`. Word at 0.6×, centred under the card.

## Minimum size and misuse

- Mark: 16 px with `instant-small*.svg`, 32 px and up with the master. Horizontal lockup: 24 px tall.
- Don't: recolour the disc (it is always red, or the one colour), add a gradient or shadow, put a gold card on
  a light background, round the window into a circle, or set the word in another font.

## Animation (element by element)

The splash plays the mark in three beats, like Domus's splash. It runs 1000 ms; the first 200 ms wait out the
launch transition.

| Element | Time (ms) | Motion |
|---------|-----------|--------|
| Card | 200–600 | ejects: slides up 28 units, scales 0.8 → 1, fades in (fast-out-slow-in) |
| Window | 340–700 | opens from its centre, scale 0 → 1 |
| Disc | 500–920 | pops in, scale 0.3 → 1 (overshoot); develops paper → film red at 640–1000 |

- Android: `app/src/main/res/drawable/splash_mark.xml` (animated vector), wired in `values-v31/themes.xml`.
  `MainActivity.holdSplash` holds the first frame on a cold start (`SPLASH_MS` = 800). Keep the three numbers
  in step. The window is painted in `@color/canvas` (a hole can't grow), so it must match
  `windowSplashScreenBackground`.
- Web: `logo/instant-animated.svg`, the same timeline in CSS, on a darkroom tile. It shows the static mark
  under `prefers-reduced-motion`.

Verified on a phone: the beats play in order, then the splash fades into the camera screen.

## Files

```
development/brand/
  build.py            geometry + colours -> every SVG below
  logo/               masters: instant*, wordmark, lockup-*, app-icon, instant-animated
  logo/export/        one-colour SVG/PNG, square avatar, play-store-icon-512.png
  logo/web/           favicon.ico/.svg, 16/32/48 px, apple-touch, 192/512, maskable, webmanifest, head snippet
  presentation.html   final board (slides/ = PNG per slide)
  concepts/           rejected directions (Stamp R, Cookie Lens) and earlier drafts of Instant
apps/android/app/src/main/res/
  drawable/ic_launcher_foreground.xml   launcher + themed (monochrome) icon, same paths at scale 0.25
  drawable/splash_mark.xml              animated splash
  values/colors.xml                     brand_gold, brand_red, brand_paper
```

Rebuild: `python3 development/brand/build.py`, then re-run the exports (commands in the logo-design skill's
`export_variants.py`). The Android XML is written by hand from the same paths.

Not done: trademark search, Pantone match.
