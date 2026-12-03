---
trigger: glob
globs: ["**/*.kt"]
---

# Logging

## Use Kermit
Log through the `co.touchlab.kermit.Logger` from the dependency graph: take it as a constructor parameter in classes, or read `LocalAppGraph.current.logger` in a composable.

```kotlin
logger.e(e) { "Failed to load saved game" }
logger.i { "Configuration loaded" }
```

## Don't print
`println`, `System.out.println` and `e.printStackTrace()` bypass the logger's configuration and are not allowed in app code. In tests, build a logger with `Logger(StaticConfig())` (as `MokkeryTestContext` does).
