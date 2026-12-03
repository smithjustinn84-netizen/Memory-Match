---
trigger: glob
globs: ["**/androidMain/**/*.kt", "androidApp/**"]
---

# Android Specifics

## Architecture
- Single activity (`AppActivity` in `:androidApp`) hosting the shared Compose UI; `AndroidAppGraph` is built from the application `Context`.

## Context
- Pass `Context` through the Metro graph only where a platform API needs it (database path, vibrator, ads).
- Prefer common abstractions over direct `Context` use.

## Services
- **Audio**: SoundPool. **Haptics**: `VibratorManager`. **Ads**: Google Mobile Ads, test IDs in `androidApp/src/main/res/values/strings.xml` and `Res.string.ad_unit_id`.
