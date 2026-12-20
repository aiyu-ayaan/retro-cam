# 01 — Overview

## Goal

A camera app with a retro feel whose output is never worse than the phone's own camera:

1. Capture at the sensor's highest available resolution and the best processing mode.
2. Apply a film or early-digital look (grain, halation, bloom, colour science, vignette, date stamp)
   at full resolution, on the GPU.
3. Show the same look live in the viewfinder, so what you see is what you get.
4. Save a high-quality JPEG (quality 100) with the original EXIF kept.

## Non-goals for v1

- Video recording.
- Editing photos already in the gallery (import and re-film comes later, see TODO).
- Copying the reference app's cameras, names, LUTs or shaders. Our looks are procedural and our own.
- Ads, paywalls, accounts or network access. The app works fully offline.

## v1 scope

- One screen: viewfinder, film picker, shutter, flip camera, flash, look strength, date stamp toggle.
- Eight film stocks: CCD '03, Sunny 200, Soft 400, Tungsten 800, Instant, Throwaway, Expired, Mono 400.
- Back and front cameras, portrait-locked UI.
- Saving to `Pictures/RetroCam` through MediaStore (no storage permission, minSdk 29).

## Platform

- Kotlin, Jetpack Compose, Material 3 Expressive (`material3` 1.5.0-alpha26).
- CameraX 1.7.0 (Preview + ImageCapture).
- OpenGL ES 3.0 context with GLSL ES 1.00 shaders for the film pipeline.
- Same Gradle layout and versions as the `domus` Android app, at the repo root, with `app`, `core`, `ui-shared`.
