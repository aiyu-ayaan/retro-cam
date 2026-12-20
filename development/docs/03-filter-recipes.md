# 03 — Filter recipes

Every look is one set of parameters fed to one shader pipeline. There are no LUT images, so the preview and a
50 MP capture render the same look. Parameter definitions are in
`apps/android/filters/api/src/main/kotlin/com/aiyu/retrocam/filter/FilmStock.kt`; each stock below is its own
module in `apps/android/filters/<id>/`.

## Order of operations

The order follows the reference app's shader chain and public film-emulation pipelines (halation before the
colour response, grain after; see sources):

```
input (sRGB)
 ├─ chromatic aberration (sample R and B radially offset)
 ├─ softness (4-tap box, 1–4 texels × reach)
 ├─ sharpen (unsharp, 4-tap)                       display space
 ├─ to linear (pow 2.2)
 ├─ exposure (× 2^stops), white balance (R/B temperature, G tint)
 ├─ channel crosstalk (3×3 mix)                      linear light
 ├─ + bloom (blurred highlights) + halation (bloom luma × red-orange)
 ├─ highlight roll-off (hard clip ↔ soft shoulder)
 ├─ to display (pow 1/2.2)
 ├─ contrast curve, fade (black lift)
 ├─ split tone (shadow / highlight tints), saturation or mono    display space
 ├─ vignette, light leak (screen), scan dust
 ├─ grain (luma-weighted), chroma noise
 └─ strength mix with the original, clamp
 (capture only) date stamp drawn on the bitmap
```

## Modules

### White balance
`lin *= vec3(1 + 0.2·temp, 1 − 0.15·tint, 1 − 0.2·temp)`. Temperature −1…+1 (cool to warm), tint −1…+1
(green to magenta). The reference app does the same job with `wb_temperature.fsh` and LUT blends.

### Channel crosstalk
Film dye layers are not pure. Each channel borrows `k` from the other two:
`M = [[1−2k, k, k], [k, 1−2k, k], [k, k, 1−2k]]`, applied in linear light. `k` = 0.03–0.08 gives a "filmic"
desaturation of pure primaries without dulling neutrals (rows sum to 1).

### Bloom and halation (two-pass, resolution-independent)
1. **Bright pass** into a small buffer (long side 384–512 px, aspect of the output):
   `h = max(lin − threshold, 0) / (1 − threshold)`.
2. **Separable Gaussian** (9 taps, H then V, two iterations with growing spacing). The buffer size is fixed, so
   the glow radius is a fixed fraction of the frame on both preview and capture.
3. **Compose** in linear light: `lin += b·bloom + fringe·halationColor·halation`, with
   `fringe = luma(b)·(1 − smoothstep(0.35, 0.85, luma(lin)))`: the red shows around a light, not on it (adding it on
   the light itself tinted whole skies pink).
   `halationColor ≈ (1.0, 0.25, 0.08)`. Real halation is red because the red-sensitive layer is deepest and
   gets most of the light reflected off the film base. CineStill-style stocks use about `(1.2, 0.03, 0.03)`.
   An alternative mask (ComfyUI halation node): `0.75·max(r,g,b) + 0.25·luma`, so saturated neon glows too. Try this when tuning.
   The reference app builds its mask from **edge strength** (`|c − neighbours|`, smoothstep from threshold to 0.98),
   which glows only at high-contrast edges. Keep this as an option for the CCD look.

### Highlight roll-off
`rolled = knee + (1−knee)·y/(1+y)` with `y = (x − knee)/(1 − knee)` for `x > knee` (knee 0.6).
`out = mix(min(x,1), rolled, rolloff)`. CCD stocks use 0 (harsh digital clip, a defining 2000s look).
Film uses 0.6–1.

### Contrast and fade
- Positive contrast: `mix(c, smoothstep(0,1,c), contrast)` (S-curve around mid-grey).
- Negative contrast: `mix(c, 0.5 + (c−0.5)·0.6, −contrast)`.
- Fade: `c = fade + c·(1 − fade)` (lifted, milky blacks for instant and expired film).

### Split tone, saturation, mono
`l = dot(c, (0.2126, 0.7152, 0.0722))`
`c += shadowTint·(1−l)² + highlightTint·l²` (tints are small RGB offsets, ±0.05).
`c = mix(vec3(l), c, saturation)`. For mono, `c = vec3(l)` before contrast, which gives a punchy B&W.

### Softness
`c = mix(c, box4(t, uTexel·(1 + 3·softness)), softness)`: the detail loss of a 2–3 MP sensor or a plastic lens. Runs
before sharpen, so CCD stocks get soft detail with a hard halo on top, as early in-camera JPEGs did.

### Sharpen (CCD halo)
`c += (c − avg4neighbours)·sharpen`, with the neighbour offset ≈ `shortSide / 1500` px. On a 12 MP frame this
gives the 2–3 px halo of early in-camera JPEG sharpening.

### Chromatic aberration
`R = sample(t + (t−0.5)·a)`, `B = sample(t − (t−0.5)·a)`, `a` = 0.001–0.003 (plastic lens high, glass lens low).

### Vignette
Aspect-correct radius `d` from the centre. `c *= mix(1, smoothstep(0.8, 0.2, d), vignette)`.

### Grain (film)
- Cells of `grainPx = max(1, grainSize · shortSide / 1080)` output pixels, so grain has the same size relative to
  the frame on the preview and the capture. Each cell holds a triangular-distributed value (sum of two hashes) and
  cells are interpolated linearly, 2 octaves: crisp like a film scan. Smoothstep value noise read as soft blotches.
- Hash: Dave Hoskins "hash without sine" (`fract(p3·.1031)` form). `sin()` hashes break at large coordinates on
  mobile GPUs.
- Amplitude peaks in the mid-tones and fades out in clipped whites:
  `c += n · grain · 0.2 · mix(0.6, 1, 4l(1−l)) · (1 − smoothstep(0.9, 1, l))`.
- Seed changes per preview frame (live grain) and is random per capture.

### Chroma noise (CCD)
Independent per-channel hash at 1–2 px scale, weighted by `(1 − l)`, so it shows in the shadows like a small hot
sensor. A fuller version (backlog) re-mosaics to Bayer RGGB, adds per-site noise and demosaics again, as the
reference app's `blooming/` module does.

### Light leak
Light through the camera back's seal: a band from a random point on one film edge, screen-blended.
`k = exp(−along²/0.05) · exp(−depth/0.22) · streak`, where `depth` is the distance into the frame, `along` the
distance along the edge and `streak` value noise stretched along the edge. Colour runs from red (0.95, 0.12, 0.04)
where the leak is faint to hot yellow (1, 0.72, 0.28) at its core.

### Scan dust
`dust` (0–1): white specks (0.6–3 px) on a grid of 1/28 of the short side, plus a few short wavy hairs on a
4× coarser grid, as dust on a scanned negative prints. Seeded by the leak position, so the dust stays put while
previewing and changes with each capture.

### Date stamp
Classic orange 7-segment text, `'YY MM DD`, at the bottom right, height ≈ 3.5 % of the short side, with a slight
glow (shadow layer). On capture it is drawn on the bitmap with Canvas. On the preview it is a Compose overlay.

## v1 film stocks

The exact values live in each `filters/<id>` module (the source of truth); the table lists the defining traits.
On 2026-12-20 every stock was pushed bolder after device feedback that the looks read as too clean: about
double the grain, stronger tints and halation, and the new softness module. The names are our own and do not refer to brands.

| Stock | Inspiration | Key parameters |
|-------|-------------|----------------|
| **CCD '03** | 2000s pocket digicam | temp −0.25, tint −0.1, hard clip (roll-off 0), bloom 0.35 @0.7, contrast +0.25, sat 1.12, sharpen 0.8, CA 0.0015, chroma noise 0.35, date stamp |
| **Sunny 200** | warm consumer colour negative | temp +0.35, crosstalk 0.04, roll-off 0.7, halation 0.15, contrast +0.2, fade 0.04, warm highlights, grain 0.35 |
| **Soft 400** | pastel portrait negative | +0.25 EV, roll-off 0.9, contrast −0.2, fade 0.07, sat 0.85, cyan shadows, grain 0.25 |
| **Tungsten 800** | night cinema stock | temp −0.45, bloom 0.25 @0.65, **halation 0.85**, blue shadows, grain 0.45 (size 1.4) |
| **Instant** | integral instant film | temp +0.3, roll-off 1, contrast −0.35, **fade 0.12**, sat 0.75, vignette 0.45 |
| **Throwaway** | disposable plastic lens | contrast +0.3, sat 1.15, **CA 0.003, vignette 0.55, grain 0.6 (size 1.6)**, date stamp |
| **Expired** | out-of-date film | +0.3 EV, **tint +0.25 (magenta)**, crosstalk 0.08, fade 0.1, **light leak 0.6**, grain 0.5 |
| **Mono 400** | classic B&W | mono, contrast +0.4, vignette 0.3, grain 0.55 |

A global **strength** slider (0–100 %) mixes each look with the clean image.

## Tuning method (v1 task)

1. Shoot a reference set (daylight, backlit, night with point lights, skin tones, a grey card) with the stock camera.
2. Render it through each stock offline. A desktop harness that runs the same GLSL is a TODO.
3. Compare with sample photos of the real camera or film type. Adjust one module at a time in the order above.

## Sources

- Latent, browser film engine: per-channel halation multipliers; halation before the colour response; grain after,
  density-scaled. https://tympanus.net/codrops/discover/latent/
- Halation and the red layer: https://www.vsco.co/features/halation , https://borisfx.com/documentation/sapphire/ofx/halation/
- Highlight mask from max-RGB/luma mix: https://comfy.icu/node/AfterDarkFilmHalation
- Grain strongest in shadows, absent in whites: https://community.adobe.com/t5/idea-lightroom-classic/p:-polychromatic-film-grain-and-halation/idi-p/12433537
- Halation in grading: https://mixinglight.com/color-tutorial/emulating-film-halation-in-davinci-resolve
- CCD smear and blooming physics: https://image-ppubs.uspto.gov/dirsearch-public/print/downloadPdf/7808534 ,
  https://www.mpb.com/en-us/content/kit-guides/learn-differences-between-ccd-and-cmos-sensors

## Camera character (2026-12-20)

Device feedback: the looks read as "a photo with a filter". What makes a picture read as *taken by* an old camera is
the camera's own artefacts, so the shared shader gained them (all in `FilmStock`, all procedural):

| Parameter | What it emulates | Shader |
|-----------|------------------|--------|
| `slope` / `offset` / `power` | per-channel film curve (ASC CDL): colour crossovers, warm shadows with cool highlights | display space, after tone |
| `hueShift` / `hueSat` | six hue bands (R Y G C B M): film's own hue renderings (teal greens, orange skin) | HSV, smooth band weights, greys untouched |
| `grainColor` | separate grain clumps per dye layer (colour speckle in negative film shadows) | three offset value noises |
| `jpeg` | early in-camera JPEG at ~2 MP: luma smoothed toward its 8x8 block where flat, 4:2:0 blotchy chroma | block sized to a 1200 px short side |
| `smear` | interline-CCD vertical smear: a clipped light streaks its whole column | column average of the bloom buffer, gated on luminance; only sources narrower than 8 % of the short side (brighter than both neighbours at that gap), so skies and walls do not streak |
| `distortion` | barrel distortion of a cheap wide lens, corners kept | radial remap; bloom follows it |
| `hotspot` | on-camera flash: bright centre, dark falloff | linear light, before crosstalk |

Fourteen cameras now: CCD '03, Party Flash, Phone 2004, Sunny 200, Soft 400, Tungsten 800, Daylight Cine, Slide 64,
Instant, Throwaway, Expired, X-Pro, Mono 400, Sepia Print.

Tune with `tools/look-lab` (renders the real shaders on a desktop GPU). It caught three bugs the phone driver had
let through: a reserved word (`flat`), reversed `smoothstep` edges (undefined in GLSL; made skin turn blue), and an
implicit float-to-vec2 cast.

## Retro film pass (2026-12-20)

Device feedback: the looks still read as a phone photo with a grade. On real photos in the look lab the causes were:
smear turned any bright sky into full-height bars (CCD '03, Party Flash, Phone 2004); grain was too faint and too
smooth to read as film; halation tinted bright skies pink; the leak was a round blob; and every look kept the phone's
crisp HDR detail. The fixes are in the modules above (smear gate, scan grain, halation fringe, edge leak, `dust`),
and every look got more softness (0.3–0.6 for film) so detail sits like a 35 mm scan.

The lineup leans on Japanese snapshots of the nineties and the Heisei digicam era. New looks:

| Look | Inspiration | Defining traits |
|------|-------------|-----------------|
| **Tokyo '96** (default, first) | consumer 400 colour negative, minilab scan | +0.25 EV, teal-green lifted shadows (offset G/B), magenta-leaning highlights and reds (red hue −6°), emerald greens (green hue +14°), cyan sky (blue −8°), soft shoulder, halation 0.3, grain 0.6, dust 0.3 |
| **Natsu '99** | overexposed summer film, airy pastels | +0.55 EV, roll-off 1, contrast −0.2, fade 0.07, cyan-green shadows, glow (bloom 0.3 at 0.6), halation 0.4, softness 0.5 |
| **Showa Print** | faded 1970s family-album colour print | cyan dye lost (magenta-red cast), yellowed whites (B slope 0.86), dull olive greens, sat 0.75, fade 0.1, dust 0.5 |

Throwaway became a 27-shot disposable with Tokyo '96 colour, a plastic lens (distortion, CA, softness) and a weak
flash falloff (`hotspot` 0.25). CCD '03 is now a bright, cool digicam with a cyan sky, hard clip and sharpening halo,
not a blown-out frame. Seventeen looks in all.

