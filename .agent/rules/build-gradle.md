---
trigger: glob
globs: ["**/gradle.properties", "**/*.gradle.kts", "**/*.toml"]
---

# Gradle

The root `gradle.properties` is the reference; keep these properties as they are unless a measured build problem says otherwise.

## Keep on
- `org.gradle.caching`, `org.gradle.configuration-cache`, `org.gradle.parallel`: required for fast incremental builds.
- `android.nonTransitiveRClass=true`.
- `compose.resources.generateResClass=always`: library modules (`:shared:core`) generate their `Res` class.

## Not yet
- `org.gradle.unsafe.isolated-projects` stays commented out until Mokkery and Compose Hot Reload support it.

## Avoid
- `org.gradle.configureondemand=true` (breaks configuration cache).
- `kotlin.mpp.enableCompatibilityMetadataVariant`.
- `android.defaults.buildfeatures.buildconfig` (removed in AGP 9); set `buildConfig` per module in `build.gradle.kts` if needed.

## Dependencies
- Add versions and libraries to `gradle/libs.versions.toml` and reference them as `libs.*`; no hardcoded coordinates in build scripts.
- Bump dependencies in a commit of their own (`chore(deps): ...`) and run `./mm.py build android` and `./mm.py build ios` afterwards.
