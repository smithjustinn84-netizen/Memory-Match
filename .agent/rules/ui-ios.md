---
trigger: glob
globs: ["**/iosMain/**/*.kt", "iosApp/**"]
---

# iOS Specifics

## Project
- `iosApp/iosApp.xcodeproj` is a plain Xcode project (no CocoaPods). Open it with `./mm.py open ios`; build the simulator app with `./mm.py build ios`.
- The Compose entry point and `IosAppGraph` live in `sharedUI/src/iosMain`.

## Interop
- `@OptIn(ExperimentalForeignApi::class)` only in `iosMain`.

## Services
- **Audio**: `IosAudioServiceImpl` uses `platform.AVFAudio.AVAudioPlayer` pools with an ambient `AVAudioSession`.
- **Haptics**: `IosHapticsServiceImpl` uses UIKit feedback generators.
- **Ads**: `IosAdService` is a stub (no ads SDK is linked); keep calls behind `AdService`.
