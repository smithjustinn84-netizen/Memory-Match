---
trigger: glob
globs: ["**/*.kt"]
---

# Kotlin Multiplatform Practices

## 1. Source sets
- **Default to `commonMain`.** Drop to `androidMain`, `iosMain` or `jvmMain` only for platform APIs.
- Before writing logic in a platform source set, ask whether a library or a common interface would do.

## 2. Abstractions
- **Interfaces + DI over `expect/actual`**: define an `interface` in `commonMain` and provide each platform's implementation through its UI module (`AndroidUiModule`, `IosUiModule`, `JvmUiModule`). `AudioService`, `HapticsService` and `AdService` work this way.
- Use `expect/actual` only for thin bridges, such as the Room database constructor.

## 3. Components and resources
- **Components** (Decompose) live in `sharedUI/src/commonMain`. There are no ViewModels and no platform-specific components.
- **Resources**: use Compose resources (`Res.string.key`, `Res.drawable.icon`, `Res.font.name`). No `R.*` or `UIImage` in shared code.
- **Desktop** (`jvmMain`) implementations are dev-harness stand-ins; Android and iOS are what ships.
