---
trigger: glob
globs: "**/*Content.kt, **/*Component.kt, **/ui/**/*.kt, **/theme/**/*.kt"
---

# Compose UI

## Layout & architecture
- **Theme**: read colours, fonts and shapes from `PokerTheme` (see [Design system](#design-system-card-room) below). Reuse `PokerButton`, `AppCard`, `PillSegmentedControl` and `PokerChip` before writing a new control.
- **Sizes**: layouts adapt with `BoxWithConstraints` and the available width; check phone widths around 390dp.
- **Modifiers**: the first optional parameter is `modifier: Modifier = Modifier`.
- **Slots**: use `@Composable` lambdas for flexible content.
- **State**: immutable collections in UI state so strong skipping works. Read fast-changing animated values in `graphicsLayer` / `drawBehind`, not in composition.
- **Card art**: the table redraws every frame, so detailed paths must not be drawn live there. Card backs draw their art through `SealCache` (one shared bitmap); on Android, `CardFace` keeps a texture on the table (`flipTexture`).
- **Data flow**: content renders state and calls the component; no game logic in composables.

## Audio, haptics, navigation
- **Immediate feedback** (button click, selection): play it from the composable via `LocalAppGraph.current.audioService` / `hapticsService`. Shared components already do this.
- **Game results** (match, mismatch, heat): the game component turns `GameEffect`s into `GameUiEvent`s on a `SharedFlow`; the screen collects them in a `LaunchedEffect`.
- **Navigation**: call the component; `RootComponent` owns the stack.

## Accessibility & resources
- Every user-facing string goes in `shared/core/src/commonMain/composeResources/values/strings.xml` and is read via `Res.string` (write `%` and `'` literally—Compose resources do not unescape `%%`).
- Icon-only buttons and images need a `contentDescription` from `Res.string`.
- Use `Modifier.selectable` with a `Role` for custom radio and segmented controls.
- **One element per thing**: a tappable card with a button inside is read twice. Label the card's click, put its state in `stateDescription`, and clear the button's semantics (see `ShopItemCard`).
- **Playing cards**: `cardSemantics` is the only source of a card's label ("Card 7, face down"). It follows the game state, never what is drawn, so a card shown by the peek or still turning over is not named. Keep names out of anything else a hidden card draws.
- **Announcements**: the game screen has one live region, `GameAnnouncer`. Add a new event to `GameAnnouncement.next` rather than a second region (iOS reads only the last one that changed). The walkthrough's text is the one exception, while it covers the table. Never announce the clock.
- **Large text**: the lobby and game cap the font scale at 1.15 (`AdaptiveDensity`); Settings, High Scores and Shop do not, so check those at 2x.

## Reduced motion
- `PokerTheme.isMotionReduced` follows the system setting on Android and iOS, and changes while the app runs. Desktop and tests count as normal motion; pass `ComposeUiTestConfig(effectContext = NoMotion)` to test it.
- Compose already makes finite animations jump to their end. An endless one would freeze on its *target* value, so use `animateFloatOrStill` and pick the frame to rest on. `withFrameNanos` loops and `delay` are not affected at all: check the flag yourself.
- Skip large movement (shakes, flights, confetti), but keep what tells the player something, and never change game timing. Add new loops to `ReducedMotionTest`.

## Design system ("Card Room")

The look is defined in `sharedUI/src/commonMain/kotlin/io/github/smithjustinn/theme/`. Read tokens from `PokerTheme`; do not hardcode them.

-   **Colours**: `PokerTheme.colors`: felt greens, `goldenYellow` (brass gold), `champagneGold` (highlights and foil), `bronzeShadow` (primary button lip), `mahoganySurface`/`mahoganyDark` (the start screen's setup tray), `chipBlue`/`chipGreen` (difficulty chips), `ivory`, `sage`, `ink`, `cardStock`, `raisedSurface`, `tacticalRed` (red ink on card stock and the receipt), `alertRed` (warning text and icons on mahogany or felt; `tacticalRed` is under 3:1 there), `bonusGreen` (time gained; aqua in Heat so it is not mistaken for the rose loss). Heat mode swaps the palette, so tokens give the ember look for free; a hardcoded hex will not.
-   **Type**: `PokerTheme.fonts.display` (Fraunces, titles), `.body` (Inter), `.mono` (JetBrains Mono, numerals and scores). Never use `FontFamily.Serif` or `FontFamily.Monospace`.
-   **Shapes**: `PokerTheme.shapes.small/medium/large` = 6/14/20dp.
-   **Components**: reuse `PokerButton` (primary = gold foil with a bronze lip, otherwise outlined), `AppCard` (raised panel), `PillSegmentedControl`, `PokerChip`.
-   **Copy**: sentence case for buttons and labels; uppercase only for small section labels and HUD captions.
-   **Fonts**: bundled under `sharedUI/src/commonMain/composeResources/font/`; their OFL licence texts live in `composeResources/files/licenses/` and must ship with them.
-   **Sound**: effects and music are generated with fal.ai ([tools/audio/README.md](../../tools/audio/README.md)).
