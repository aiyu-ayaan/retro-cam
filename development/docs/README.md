# RetroCam — design docs

RetroCam is an Android camera app that shoots at the highest quality the phone can give and renders it
through retro film and early-digital "camera" looks. It is our own app. The reference app (ProCCD) was studied
only to learn which effect modules a look like this needs. Its code, shaders, LUTs and configs are not reused.

| Doc | What it covers |
|-----|----------------|
| [01-overview.md](01-overview.md) | Goals, non-goals, scope of v1 |
| [02-reverse-engineering.md](02-reverse-engineering.md) | What the ProCCD 5.3.1 APK contains and how its looks are built |
| [03-filter-recipes.md](03-filter-recipes.md) | The maths of every effect module and the eight v1 film stocks |
| [04-capture-quality.md](04-capture-quality.md) | How to get the maximum image quality out of CameraX |
| [05-architecture.md](05-architecture.md) | Modules, GL pipeline, threading, coordinate maths |
| [06-ui-design.md](06-ui-design.md) | Material 3 Expressive UI spec |
| [07-release-signing.md](07-release-signing.md) | Release keystore alias and `keystore.properties` setup |
| [08-brand.md](08-brand.md) | Instant logo: construction, colours, lockups, launcher icon, animated splash |
| [../TODO.md](../TODO.md) | Phased task list |

## Status (2026-12-20)

- Research and docs: done. The APK is decompiled (jadx 1.5.7); output is stored locally in `reference/proccd/`
  (gitignored, never committed). Findings are in [02 §7](02-reverse-engineering.md#7-decompile-jadx-157).
- Implementation: Phase 1 under way. `apps/android/` builds (`:app:assembleDevDebug`); looks are separate
  modules under `apps/android/filters/` ([05](05-architecture.md#filter-modules)).
