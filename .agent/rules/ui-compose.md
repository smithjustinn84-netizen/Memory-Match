---
trigger: glob
globs: ["**/*Content.kt", "**/*Component.kt", "**/ui/**/*.kt", "**/theme/**/*.kt"]
---

# Compose UI

## Layout & architecture
- **Theme**: read colours, fonts and shapes from `PokerTheme` (see AGENTS.md §4). Reuse `PokerButton`, `AppCard`, `PillSegmentedControl` and `PokerChip` before writing a new control.
- **Sizes**: layouts adapt with `BoxWithConstraints` and the available width; check phone widths around 390dp.
- **Modifiers**: the first optional parameter is `modifier: Modifier = Modifier`.
- **Slots**: use `@Composable` lambdas for flexible content.
- **State**: immutable collections in UI state so strong skipping works. Read fast-changing animated values in `graphicsLayer` / `drawBehind`, not in composition.
- **Data flow**: content renders state and calls the component; no game logic in composables.

## Audio, haptics, navigation
- **Immediate feedback** (button click, selection): play it from the composable via `LocalAppGraph.current.audioService` / `hapticsService`. Shared components already do this.
- **Game results** (match, mismatch, heat): the game component turns `GameEffect`s into `GameUiEvent`s on a `SharedFlow`; the screen collects them in a `LaunchedEffect`.
- **Navigation**: call the component; `RootComponent` owns the stack.

## Accessibility
- Icon-only buttons need a `contentDescription` from `Res.string`.
- Use `Modifier.selectable` with a `Role` for custom radio and segmented controls.
