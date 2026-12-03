---
trigger: glob
globs: ["**/*Test.kt"]
---

# Decompose Component Tests

## 1. Base class
Component tests extend `BaseComponentTest` (`sharedUI/src/commonTest/.../test/`). It provides a `StandardTestDispatcher`, sets `Dispatchers.Main`, and a `MokkeryTestContext` (`context`) with mocked repositories, services and the `*Dependencies` bundles.

## 2. Lifecycle
`BaseComponentTest.runTest { lifecycle -> }` runs the test on the class's dispatcher and hands it a created `LifecycleRegistry` (see `runComponentTest` in `DecomposeTestUtils.kt`). Build the component inside it:

```kotlin
class StatsComponentTest : BaseComponentTest() {
    private fun createComponent(lifecycle: Lifecycle) =
        DefaultStatsComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            leaderboardRepository = context.leaderboardRepository,
            logger = context.logger,
            onBackClicked = {},
        )

    @Test
    fun `initial state is correct`() =
        runTest { lifecycle ->
            val component = createComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()
            // assert on component.state.value
        }
}
```

## 3. Navigation
Build the root with `context.appGraph` and assert against the active child of the `ChildStack`:

```kotlin
runTest { lifecycle ->
    val root = DefaultRootComponent(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        appGraph = context.appGraph,
    )
    val start = root.childStack.value.active.instance as RootComponent.Child.Start
    start.component.onStartGame()
    assertTrue(root.childStack.value.active.instance is RootComponent.Child.Game)
}
```

## 4. State
Components expose `StateFlow`. Use Turbine (see [test-turbine.md](test-turbine.md)) and advance the test dispatcher instead of real delays.
