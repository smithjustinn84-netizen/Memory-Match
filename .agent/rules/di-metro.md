---
trigger: model_decision
description: Metro DI bindings, AppScope, AppGraph, providers, and wiring dependencies into components or UI
---

# 💉 Metro DI & AppGraph Pattern

The project uses **Metro**, a compile-time dependency injection framework, with an **AppGraph** interface as the UI layer's view of the graph. There is no Koin in the build; do not add it.

## Guidelines
1. **Scope**: Everything lives in the single application scope, `AppScope` (`shared/core/.../di/AppScope.kt`).
2. **Classes you own** (repositories, use cases, services): annotate the class with `@Inject` and take dependencies through the constructor.
   - To bind an implementation to its interface, add `@ContributesBinding(AppScope::class)`.
   - Add `@SingleIn(AppScope::class)` when one shared instance is required.
3. **Things you cannot annotate** (DAOs, `Json`, the logger, platform objects): add an `@Provides` function to a binding container: an `object` marked `@BindingContainer` and `@ContributesTo(AppScope::class)`.
   - Shared: `CoreProviders` (`shared/core`) and `DataProviders` (`shared/data`).
   - Per platform: `AndroidUiModule`, `IosUiModule`, `JvmUiModule` in `sharedUI/src/<platform>Main/.../di/`.
4. **Graphs**: Each platform has one `@DependencyGraph(AppScope::class)` interface (`AndroidAppGraph`, `IosAppGraph`, `JvmAppGraph`) that extends `AppGraph`; Metro merges in every binding container contributed to `AppScope`, so graphs do not list them. Runtime inputs such as the Android `Context` enter through its `@DependencyGraph.Factory`.
5. **AppGraph**: A plain interface in `sharedUI/src/commonMain/.../di/AppGraph.kt` listing what the UI layer may use.
   - `RootComponent` is the only component that takes it. Other components get just what they use: plain constructor parameters, or an `@Inject` `XDependencies` class exposed on `AppGraph` when the list is long (see `GameDependencies`).
   - In Composables, read it from `LocalAppGraph`.
6. **Errors are compile errors**: a missing binding fails the build of the platform graph, not the app at runtime. Compile a platform target (`./mm.py build desktop`) after changing the graph; the metadata-only build does not validate it.

## Example (injectable class)
```kotlin
@ContributesBinding(AppScope::class)
@Inject
class LeaderboardRepositoryImpl(
    private val dao: LeaderboardDao,
    private val logger: Logger,
) : LeaderboardRepository
```

## Example (component dependencies)
```kotlin
class DefaultStatsComponent(
    componentContext: ComponentContext,
    private val leaderboardRepository: LeaderboardRepository,
    private val logger: Logger,
    private val onBackClicked: () -> Unit,
) : StatsComponent, ComponentContext by componentContext
```

## Adding a dependency the UI needs
1. Make it injectable (`@Inject`, plus `@ContributesBinding` or an `@Provides` function).
2. Add it to the component's `XDependencies` class; Metro fills it in. For a component with plain parameters, add a parameter and pass it in `RootComponent`, with a property on `AppGraph` if there isn't one.
3. In tests, add it to the matching dependencies in `MokkeryTestContext`, or to the component's constructor call.
