---
trigger: glob
globs: ["**/*.kt"]
---

# Kotlin Idioms

## Imports
- **No wildcard imports.** Detekt's `WildcardImport` rule fails the build on them.
- **No fully qualified names in code.** Import the type; on a name clash use an alias (`import package.Type as TypeAlias`).

## Preferred idioms
- **Exhaustive `when`** for sealed classes and interfaces; no `else` branch that hides a new subtype.
- **Guarding**: `takeIf` / `takeUnless`, `require` / `check` for invariants.
- **Immutability**: `PersistentList`, `PersistentMap` and `PersistentSet` in state models.

## Context parameters
```kotlin
// ✅ DO
context(logger: Logger)
fun logError(msg: String) { logger.e { msg } }

// ❌ DON'T (old context receivers)
context(Logger) fun logError(...)
```

## Guard conditions
```kotlin
when (val result = load()) {
    is Success if result.data.isEmpty() -> showEmptyState()
    is Success -> showContent(result.data)
    is Failure -> showError(result.error)
}
```

## Multi-dollar strings
Use `$$` for JSON or regex strings so braces and `$` need no escaping. Interpolate with `$$name`.
```kotlin
val json = $$"""
{
  "key": "$$value",
  "price": "$5"
}
"""
```

## Time
- Use `kotlin.time.Clock` and `kotlin.time.Instant` for wall-clock time and `TimeSource.Monotonic` for measuring. `kotlinx-datetime` is still used for calendar dates (Daily Challenge).
- **Inject** the `Clock` or `TimeSource` so tests are deterministic.
- Use `kotlin.time.Duration` for intervals, not raw `Long` milliseconds.

```kotlin
// ✅ DO
class SessionManager(private val clock: Clock) {
    fun isExpired(startTime: Instant, timeout: Duration): Boolean =
        clock.now() - startTime > timeout
}

// ❌ DON'T
fun isExpired(startMillis: Long): Boolean =
    System.currentTimeMillis() - startMillis > 3600000
```
